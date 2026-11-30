package com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMotion;
import com.cosmocraft.trading_cells.platform.neoforge.fluid.ExperienceFluidHandler;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineBlockEntity;
import com.cosmocraft.trading_cells.platform.neoforge.registration.ExperienceFluidRegistration;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticSnapshot;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

/** One server-owned processing lifecycle for all five industrial machine kinds. */
public final class IndustrialMachineBlockEntity extends PortableMachineBlockEntity
        implements WorldlyContainer, MenuProvider {
    public static final int FE_CAPACITY = 16000;
    public static final int XP_CAPACITY = 16000;
    public static final int OUTPUT = 3;
    private static final int[] INPUTS = {0, 1, 2};
    private static final int[] OUTPUTS = {OUTPUT};
    private final IndustrialMachineKind kind;
    private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(FE_CAPACITY, 1024, 0) {
        @Override
        protected void onEnergyChanged(int previous) { setChanged(); }
    };
    private final @Nullable ExperienceFluidHandler experienceHandler;
    private int experience;
    private int progress;
    private String activeRecipe = "";
    private MachineDiagnosticStatus status = MachineDiagnosticStatus.INACTIVE;
    private String reason = "input_required";
    // Transient visual state, never written to world saves or portable items.
    private IndustrialMotion motion = IndustrialMotion.REST;
    private static final String MOTION_ONLY = "PressMotionOnly";
    private static final String MOTION_RUNNING = "PressMotionRunning";
    private static final String MOTION_START = "PressMotionStart";
    private static final String MOTION_MODE = "IndustrialMotionMode";
    private static final String MOTION_PROGRESS = "IndustrialMotionProgress";

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> storedFE();
                case 1 -> progress;
                case 2 -> kind.durationTicks();
                case 3 -> experience;
                case 4 -> kind.ordinal();
                default -> 0;
            };
        }
        @Override
        public void set(int index, int value) {}
        @Override
        public int getCount() { return 5; }
    };

    public IndustrialMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ElectronicsRegistrationAdapter.ENTITY.get(), pos, state);
        kind = ((IndustrialMachineBlock) state.getBlock()).kind();
        experienceHandler = kind == IndustrialMachineKind.SYNTHESIZER
                ? new ExperienceFluidHandler(() -> FluidResource.of(ExperienceFluidRegistration.SOURCE.get()),
                        () -> experience, value -> experience = value, () -> XP_CAPACITY,
                        true, false, this::setChanged)
                : null;
    }

    public EnergyHandler energyHandler() { return energy; }
    public @Nullable ExperienceFluidHandler experienceHandler() { return experienceHandler; }
    public int storedFE() { return energy.getAmountAsInt(); }
    public int progress() { return progress; }
    public int storedExperience() { return experience; }

    /** Server processing remains authoritative; only visual transitions are sent. */
    public void tickAnimated() {
        processServerTick();
        if (!(level instanceof ServerLevel server) || !kind.animated()) {
            return;
        }
        IndustrialMotion.Mode mode;
        if (isPausedByRedstone()) {
            mode = IndustrialMotion.Mode.PAUSED;
        } else {
            mode = switch (status) {
                case RUNNING -> IndustrialMotion.Mode.RUNNING;
                case BLOCKED -> reason.equals("energy_required")
                        ? IndustrialMotion.Mode.UNPOWERED : IndustrialMotion.Mode.BLOCKED;
                case PAUSED -> IndustrialMotion.Mode.PAUSED;
                default -> IndustrialMotion.Mode.IDLE;
            };
        }
        IndustrialMotion next = motion.reconcile(mode, server.getGameTime(), progress, kind.durationTicks());
        if (next == motion) {
            return;
        }
        motion = next;
        // Vanilla block-entity packet; no chunk rebuild and no inventory reload.
        var viewers = server.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(worldPosition), false);
        if (!viewers.isEmpty()) {
            var packet = ClientboundBlockEntityDataPacket.create(this, (entity, registries) -> {
                var tag = new CompoundTag();
                tag.putBoolean(MOTION_ONLY, true);
                writeMotion(tag);
                return tag;
            });
            for (var player : viewers) {
                player.connection.send(packet);
            }
        }
    }

    public IndustrialMotion motion() {
        return motion;
    }

    private void writeMotion(CompoundTag tag) {
        tag.putBoolean(MOTION_RUNNING, motion.running());
        tag.putLong(MOTION_START, motion.startTick());
        tag.putString(MOTION_MODE, motion.mode().name());
        tag.putInt(MOTION_PROGRESS, motion.stoppedProgress());
    }

    private void readMotion(ValueInput input) {
        if (kind.animated()) {
            var mode = IndustrialMotion.Mode.decode(input.getStringOr(MOTION_MODE,
                    input.getBooleanOr(MOTION_RUNNING, false) ? "RUNNING" : "IDLE"));
            motion = new IndustrialMotion(mode, input.getLongOr(MOTION_START, 0),
                    Math.clamp(input.getIntOr(MOTION_PROGRESS, 0), 0, kind.durationTicks()));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        if (kind.animated()) {
            writeMotion(tag);
        }
        return tag;
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        super.handleUpdateTag(input);
        readMotion(input);
    }

    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        if (kind.animated() && input.getBooleanOr(MOTION_ONLY, false)) {
            readMotion(input);
            return;
        }
        super.onDataPacket(connection, input);
        readMotion(input);
    }

    @Override
    public void processTick() {
        if (level == null || level.isClientSide()) { return; }
        var recipe = IndustrialRecipes.match(kind, this);
        if (recipe == null) {
            resetProgress();
            status = MachineDiagnosticStatus.INACTIVE;
            reason = "input_required";
            return;
        }
        if (!activeRecipe.equals(recipe.id())) {
            resetProgress();
        }
        if (!fitsOutput(recipe)) {
            status = MachineDiagnosticStatus.BLOCKED;
            reason = "output_full";
            return;
        }
        if (experience < recipe.experience() || storedFE() < kind.fePerTick()) {
            status = MachineDiagnosticStatus.BLOCKED;
            reason = experience < recipe.experience() ? "experience_required" : "energy_required";
            return;
        }

        status = MachineDiagnosticStatus.RUNNING;
        reason = MachineDiagnosticSnapshot.NONE;
        activeRecipe = recipe.id();
        energy.set(storedFE() - kind.fePerTick());
        progress++;
        if (progress < kind.durationTicks()) {
            setChanged();
            return;
        }

        // No external capability is called between validation and this server-thread commit.
        for (int slot = 0; slot < recipe.parts().size(); slot++) {
            items.get(slot).shrink(recipe.parts().get(slot).count());
        }
        experience -= recipe.experience();
        ItemStack output = items.get(OUTPUT);
        if (output.isEmpty()) {
            items.set(OUTPUT, new ItemStack(recipe.output(), recipe.count()));
        } else {
            output.grow(recipe.count());
        }
        resetProgress();
        markChangedAndSync();
    }

    private boolean fitsOutput(IndustrialRecipes.Recipe recipe) {
        ItemStack output = items.get(OUTPUT);
        return output.isEmpty() || output.is(recipe.output())
                && output.getComponentsPatch().isEmpty()
                && output.getCount() <= output.getMaxStackSize() - recipe.count();
    }

    private void resetProgress() {
        if (progress != 0 || !activeRecipe.isEmpty()) {
            progress = 0;
            activeRecipe = "";
            setChanged();
        }
    }

    @Override
    public MachineDiagnosticSnapshot machineDiagnosticSnapshot() {
        ItemStack output = items.get(OUTPUT);
        return applyRedstonePause(new MachineDiagnosticSnapshot(status, reason, progress,
                kind.durationTicks(), experience, output.getCount(), output.isEmpty() ? 64 : output.getMaxStackSize()));
    }

    @Override
    public int getContainerSize() { return items.size(); }
    @Override
    public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override
    public ItemStack getItem(int slot) { return items.get(slot); }
    @Override
    public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) { return IndustrialRecipes.accepts(kind, slot, stack); }
    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) { markChangedAndSync(); }
        return removed;
    }
    @Override
    public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override
    public void setItem(int slot, ItemStack stack) { setItem(slot, stack, false); }
    @Override
    public void setItem(int slot, ItemStack stack, boolean transaction) {
        if (!transaction && !stack.isEmpty() && !canPlaceItem(slot, stack)) { return; }
        items.set(slot, stack);
        if (transaction) {
            setChanged();
        } else {
            markChangedAndSync();
        }
    }
    @Override
    public int[] getSlotsForFace(Direction side) { return (side == Direction.DOWN ? OUTPUTS : INPUTS).clone(); }
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == OUTPUT; }
    @Override
    public void clearContent() {
        items.clear();
        resetProgress();
        markChangedAndSync();
    }
    @Override
    protected void clearContentsForBlockDrop() {
        items.clear();
        resetProgress();
        energy.set(0);
        experience = 0;
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < items.size(); slot++) {
            if (!items.get(slot).isEmpty()) {
                output.store("Slot" + slot, ItemStack.CODEC, items.get(slot));
            }
        }
        output.putInt("StoredFE", storedFE());
        output.putInt("IndustrialProgress", progress);
        output.putString("IndustrialRecipe", activeRecipe);
        if (kind == IndustrialMachineKind.SYNTHESIZER) {
            output.putInt("StoredExperience", experience);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < items.size(); slot++) {
            items.set(slot, input.read("Slot" + slot, ItemStack.CODEC).orElse(ItemStack.EMPTY));
        }
        energy.set(Math.clamp(input.getIntOr("StoredFE", 0), 0, FE_CAPACITY));
        progress = Math.clamp(input.getIntOr("IndustrialProgress", 0), 0, kind.durationTicks() - 1);
        activeRecipe = input.getStringOr("IndustrialRecipe", "");
        experience = kind == IndustrialMachineKind.SYNTHESIZER
                ? Math.clamp(input.getIntOr("StoredExperience", 0), 0, XP_CAPACITY) : 0;
    }

    @Override
    public Component getDisplayName() { return Component.translatable("block.trading_cells." + kind.id()); }
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new IndustrialMachineMenu(id, inventory, this, data, IndustrialRecipes.inputSlotCount(kind));
    }
}
