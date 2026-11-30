package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineBlockEntity;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticSnapshot;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Solid-fuel -> Forge Energy generator, server-authoritative and transactional.
 * Only one solid fuel slot, one output-only FE buffer. Adjacent FE receivers
 * are pushed to directly; pipes may also pull via Capabilities.Energy.BLOCK.
 *
 * Each fuel tick produces 4 FE. Burning pauses when the buffer is too full;
 * no fuel is consumed in advance if there is nowhere to store its energy.
 */
public final class FuelGeneratorBlockEntity extends PortableMachineBlockEntity
        implements WorldlyContainer, MenuProvider {
    public static final int BUFFER_CAPACITY = 32_000;
    public static final int FE_PER_BURN_TICK = 4;
    public static final int MAX_EXTRACT_PER_TRANSFER = 128;
    private static final int FUEL_SLOT = 0;
    private static final int[] SIDED_INPUTS = {FUEL_SLOT};
    private static final int[] NO_SLOTS = {};

    private final NonNullList<ItemStack> inventory = NonNullList.withSize(1, ItemStack.EMPTY);
    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(
            BUFFER_CAPACITY, 0, MAX_EXTRACT_PER_TRANSFER) {
        @Override protected void onEnergyChanged(int previous) {
            if (level != null && !level.isClientSide()) { setChanged(); }
        }
    };
    private int burnRemaining;
    private int burnTotal;
    private MachineDiagnosticStatus status = MachineDiagnosticStatus.INACTIVE;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> storedFE();
                case 1 -> BUFFER_CAPACITY;
                case 2 -> burnRemaining;
                case 3 -> burnTotal;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 4; }
    };

    public FuelGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(EnergyRegistrationAdapter.GENERATOR_ENTITY.get(), pos, state);
    }

    public EnergyHandler energyHandler() { return energy; }
    public int storedFE() { return energy.getAmountAsInt(); }
    public int burnRemaining() { return burnRemaining; }
    public int burnTotal() { return burnTotal; }
    @Override public boolean supportsRedstoneControl() { return false; }

    @Override public void processTick() {
        status = MachineDiagnosticStatus.INACTIVE;
        if (level == null || level.isClientSide()) { return; }

        // One bounded scan of the 6 adjacent blocks, nothing when empty.
        if (storedFE() > 0) { pushAdjacentEnergy(); }

        if (BUFFER_CAPACITY - storedFE() < FE_PER_BURN_TICK) {
            // Paused burn duration remains in the save; no wasted fuel.
            status = MachineDiagnosticStatus.PAUSED;
            return;
        }
        if (burnRemaining <= 0 && !startBurn()) {
            return;
        }
        burnRemaining--;
        energy.set(storedFE() + FE_PER_BURN_TICK);
        status = MachineDiagnosticStatus.RUNNING;
        if (burnRemaining == 0 || burnRemaining % 20 == 0) {
            // Save every tick while active via EnergyHandler, but only send
            // BE update packets once per second or at a burn transition.
            markChangedAndSync();
        }
    }

    /** Starts a fuel cycle only after the caller has checked buffer space. */
    private boolean startBurn() {
        ItemStack fuel = inventory.get(FUEL_SLOT);
        int ticks = FuelGeneratorFuels.burnTicks(fuel);
        if (ticks == 0) {
            return false;
        }
        fuel.shrink(1);
        burnRemaining = ticks;
        burnTotal = ticks;
        markChangedAndSync();
        return true;
    }

    private void pushAdjacentEnergy() {
        if (!(level instanceof net.minecraft.server.level.ServerLevel world)) { return; }
        int remainingBudget = Math.min(storedFE(), MAX_EXTRACT_PER_TRANSFER);
        for (Direction direction : Direction.values()) {
            if (remainingBudget <= 0) { break; }
            var receiver = world.getCapability(Capabilities.Energy.BLOCK,
                    worldPosition.relative(direction), direction.getOpposite());
            if (receiver == null || receiver == energy) { continue; }
            try (var transaction = Transaction.openRoot()) {
                int accepted = receiver.insert(remainingBudget, transaction);
                if (accepted > 0 && energy.extract(accepted, transaction) == accepted) {
                    transaction.commit();
                    remainingBudget -= accepted;
                }
                // An unsuccessful or partial transaction is rolled back.
            }
        }
    }

    @Override public MachineDiagnosticSnapshot machineDiagnosticSnapshot() {
        return new MachineDiagnosticSnapshot(status,
                status == MachineDiagnosticStatus.INACTIVE ? "input_required" : MachineDiagnosticSnapshot.NONE,
                burnTotal - burnRemaining, Math.max(1, burnTotal),
                storedFE(), storedFE(), BUFFER_CAPACITY);
    }

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return inventory.getFirst().isEmpty(); }
    @Override public ItemStack getItem(int slot) { return inventory.get(slot); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public int getMaxStackSize(ItemStack item) { return item.getMaxStackSize(); }
    @Override public boolean canPlaceItem(int slot, ItemStack item) {
        return slot == FUEL_SLOT && FuelGeneratorFuels.burnTicks(item) > 0;
    }
    @Override public ItemStack removeItem(int slot, int count) {
        var removed = ContainerHelper.removeItem(inventory, slot, count);
        if (!removed.isEmpty()) { markChangedAndSync(); }
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(inventory, slot);
    }
    @Override public void setItem(int slot, ItemStack item) {
        if (!item.isEmpty() && !canPlaceItem(slot, item)) { return; }
        inventory.set(slot, item);
        markChangedAndSync();
    }
    @Override public int[] getSlotsForFace(Direction side) {
        return (side == Direction.DOWN ? NO_SLOTS : SIDED_INPUTS).clone();
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack item, Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, item);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack item, Direction side) {
        return false;
    }
    @Override public void clearContent() { inventory.clear(); markChangedAndSync(); }

    @Override protected void clearContentsForBlockDrop() {
        inventory.clear();
        energy.set(0);
        burnRemaining = burnTotal = 0;
        setChanged();
    }
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!inventory.getFirst().isEmpty()) {
            out.store("Fuel", ItemStack.CODEC, inventory.getFirst());
        }
        out.putInt("StoredFE", storedFE());
        out.putInt("BurnRemaining", burnRemaining);
        out.putInt("BurnTotal", burnTotal);
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        inventory.set(0, in.read("Fuel", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        energy.set(Math.clamp(in.getIntOr("StoredFE", 0), 0, BUFFER_CAPACITY));
        burnRemaining = Math.max(0, in.getIntOr("BurnRemaining", 0));
        burnTotal = Math.max(burnRemaining, Math.max(0, in.getIntOr("BurnTotal", 0)));
    }
    @Override public Component getDisplayName() {
        return Component.translatable("block.trading_cells.fuel_generator");
    }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FuelGeneratorMenu(id, inventory, this, data);
    }
}
