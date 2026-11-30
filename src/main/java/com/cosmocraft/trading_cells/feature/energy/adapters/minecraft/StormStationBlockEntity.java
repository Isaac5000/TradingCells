package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.api.StormChargeData;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineBlockEntity;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticSnapshot;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * One-slot FE battery charger, preserving legacy storm_station identity and
 * saved slots. No storm shards, recipes or particles are consumed by charging.
 *
 * Slot 1 is the existing capacitor; old slots 0, 2, 3 are withdrawal-only
 * recovery for saves created by the old storm-shard station. Energy comes in
 * from the NeoForge Energy.BLOCK capability on any side (input only).
 */
public final class StormStationBlockEntity extends PortableMachineBlockEntity
        implements WorldlyContainer, MenuProvider {
    public static final int BUFFER_CAPACITY = 4096;
    public static final int MAX_FE_INPUT_PER_TRANSFER = 1024;
    public static final int FE_PER_OPERATION = 64;
    public static final int CHARGE_INTERVAL_TICKS = 5;
    private static final int BATTERY_SLOT = 1;
    private static final int[] INPUTS = {BATTERY_SLOT};
    private static final int[] OUTPUTS = {0, 1, 2, 3};

    private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    // maxExtract=0: external cables cannot drain the charger's FE buffer.
    private final SimpleEnergyHandler energy = new SimpleEnergyHandler(
            BUFFER_CAPACITY, MAX_FE_INPUT_PER_TRANSFER, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            if (level != null && !level.isClientSide()) {
                setChanged(); // commit-sensitive notification, no redundant client packets
            }
        }
    };
    private int progress;
    private MachineDiagnosticStatus status = MachineDiagnosticStatus.INACTIVE;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> storedFE();
                case 1 -> BUFFER_CAPACITY;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 2; }
    };

    public StormStationBlockEntity(BlockPos pos, BlockState state) {
        super(EnergyRegistrationAdapter.STATION_ENTITY.get(), pos, state);
    }

    public EnergyHandler energyHandler() { return energy; }
    public int storedFE() { return energy.getAmountAsInt(); }
    @Override public boolean supportsRedstoneControl() { return false; }

    /** Only the actual existing capacitor may be placed into the working slot. */
    public static boolean accepts(int slot, ItemStack stack) {
        return slot == BATTERY_SLOT && StormChargeData.capacity(stack) > 0;
    }

    @Override public void processTick() {
        status = MachineDiagnosticStatus.INACTIVE;
        if (level == null || level.isClientSide()) { return; }
        ItemStack battery = items.get(BATTERY_SLOT);
        int capacity = StormChargeData.capacity(battery);
        int missing = capacity - StormChargeData.charge(battery);
        int usable = Math.min(FE_PER_OPERATION, Math.min(storedFE(), missing));
        if (usable <= 0) {
            progress = 0;
            return;  // No periodic chunk writes, packets, or items if idle.
        }
        status = MachineDiagnosticStatus.RUNNING;
        if (++progress < CHARGE_INTERVAL_TICKS) { return; }
        progress = 0;
        // Charge the actual Energy.ITEM capability transactionally.
        // The station's private FE buffer is debited only after item commit;
        // aborts never leave free charge in the battery.
        var access = ItemAccess.forStack(battery);
        var receiver = access.getCapability(Capabilities.Energy.ITEM);
        if (receiver == null) { return; }
        try (var transaction = Transaction.openRoot()) {
            if (receiver.insert(usable, transaction) != usable) { return; }
            transaction.commit();
        }
        // The forStack access owns a one-slot wrapper; propagate the
        // committed resource to the BE's real, metadata-preserving ItemStack.
        StormChargeData.setCharge(battery, StormChargeData.charge(access.getResource().toStack()));
        energy.set(storedFE() - usable);
        markChangedAndSync(); // One item+buffer synchronization per 5 ticks.
    }

    @Override public MachineDiagnosticSnapshot machineDiagnosticSnapshot() {
        ItemStack battery = items.get(BATTERY_SLOT);
        return new MachineDiagnosticSnapshot(status,
                status == MachineDiagnosticStatus.INACTIVE ? "input_required" : MachineDiagnosticSnapshot.NONE,
                progress, CHARGE_INTERVAL_TICKS, storedFE(),
                StormChargeData.charge(battery), StormChargeData.capacity(battery));
    }

    @Override public int getContainerSize() { return 4; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public int getMaxStackSize(ItemStack stack) { return stack.getMaxStackSize(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return accepts(slot, stack); }
    @Override public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) { progress = 0; markChangedAndSync(); }
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { progress = 0; return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { setItem(slot, stack, false); }
    @Override public void setItem(int slot, ItemStack stack, boolean transaction) {
        if (!transaction && !stack.isEmpty() && !accepts(slot, stack)) { return; }
        items.set(slot, stack);
        if (!transaction) { progress = 0; }
        markChangedAndSync();
    }
    @Override public int[] getSlotsForFace(Direction side) { return (side == Direction.DOWN ? OUTPUTS : INPUTS).clone(); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && accepts(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot != BATTERY_SLOT || StormChargeData.capacity(stack) > 0
                && StormChargeData.charge(stack) == StormChargeData.capacity(stack);
    }
    @Override public void clearContent() { items.clear(); progress = 0; markChangedAndSync(); }
    @Override protected void clearContentsForBlockDrop() {
        items.clear();
        energy.set(0);
        progress = 0;
        setChanged();
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < 4; slot++) {
            if (!items.get(slot).isEmpty()) {
                output.store("Slot" + slot, ItemStack.CODEC, items.get(slot));
            }
        }
        output.putInt("StoredFE", storedFE());
    }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < 4; slot++) {
            items.set(slot, input.read("Slot" + slot, ItemStack.CODEC).orElse(ItemStack.EMPTY));
        }
        // Older saves placed capacitor in recovery slot 2.
        if (items.get(BATTERY_SLOT).isEmpty() && accepts(BATTERY_SLOT, items.get(2))) {
            items.set(BATTERY_SLOT, items.get(2));
            items.set(2, ItemStack.EMPTY);
        }
        // Do not turn old ChargeProgress or storm shards into free FE.
        energy.set(Math.clamp(input.getIntOr("StoredFE", 0), 0, BUFFER_CAPACITY));
        progress = 0;
    }
    @Override public Component getDisplayName() {
        return Component.translatable("block.trading_cells.storm_station");
    }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new StormStationMenu(id, inventory, this, data);
    }
}
