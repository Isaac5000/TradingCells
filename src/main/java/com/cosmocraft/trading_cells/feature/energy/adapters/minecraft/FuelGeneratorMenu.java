package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One fuel slot, GUI-only four-field FE/burn status, vanilla player inventory. */
public final class FuelGeneratorMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public FuelGeneratorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1), new SimpleContainerData(4));
    }

    public FuelGeneratorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(EnergyRegistrationAdapter.GENERATOR_MENU.get(), id);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, 100, 45) {
            @Override public boolean mayPlace(ItemStack stack) {
                return FuelGeneratorFuels.burnTicks(stack) > 0;
            }
        });
        addStandardInventorySlots(inventory, 28, 96);
        addDataSlots(data);
    }

    public int energyStored() { return data.get(0); }
    public int energyCapacity() { return data.get(1); }
    public int burnRemaining() { return data.get(2); }
    public int burnTotal() { return data.get(3); }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).hasItem()) {
            return ItemStack.EMPTY;
        }
        var slot = slots.get(index);
        ItemStack current = slot.getItem();
        ItemStack original = current.copy();
        boolean moved = index == 0
                ? moveItemStackTo(current, 1, slots.size(), true)
                : FuelGeneratorFuels.burnTicks(current) > 0
                    && moveItemStackTo(current, 0, 1, false);
        if (!moved) { return ItemStack.EMPTY; }
        if (current.isEmpty()) { slot.setByPlayer(ItemStack.EMPTY); }
        else { slot.setChanged(); }
        slot.onTake(player, current);
        return original;
    }
}
