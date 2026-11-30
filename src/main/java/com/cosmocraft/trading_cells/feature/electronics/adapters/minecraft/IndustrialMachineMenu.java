package com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class IndustrialMachineMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    private final int inputSlotCount;

    public IndustrialMachineMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(4), clientData(IndustrialMachineKind.LITHOGRAPHY), 3);
    }

    public static IndustrialMachineMenu compact(int id, Inventory inventory) {
        return new IndustrialMachineMenu(id, inventory, new SimpleContainer(4),
                clientData(IndustrialMachineKind.PRESS), 1);
    }

    private static ContainerData clientData(IndustrialMachineKind initialKind) {
        var data = new SimpleContainerData(5);
        data.set(4, initialKind.ordinal());
        return data;
    }

    public IndustrialMachineMenu(int id, Inventory inventory, Container container, ContainerData data,
                                 int inputSlotCount) {
        super(inputSlotCount == 1 ? ElectronicsRegistrationAdapter.COMPACT_MENU.get()
                : ElectronicsRegistrationAdapter.MENU.get(), id);
        if (inputSlotCount != 1 && inputSlotCount != 3) {
            throw new IllegalArgumentException("Unsupported industrial input count: " + inputSlotCount);
        }
        this.container = container;
        this.data = data;
        this.inputSlotCount = inputSlotCount;
        for (int index = 0; index < inputSlotCount; index++) {
            final int slot = index;
            int x = inputSlotCount == 1 ? 54 : 28 + 26 * index;
            addSlot(new Slot(container, index, x, 44) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return IndustrialRecipes.accepts(kind(), slot, stack);
                }
            });
        }
        addSlot(new Slot(container, IndustrialMachineBlockEntity.OUTPUT, 156, 44) {
            @Override
            public boolean mayPlace(ItemStack stack) { return false; }
        });
        addStandardInventorySlots(inventory, 28, 106);
        addDataSlots(data);
    }

    public int inputSlotCount() { return inputSlotCount; }

    public int energy() { return data.get(0); }
    public int progress() { return data.get(1); }
    public int duration() { return data.get(2); }
    public int experience() { return data.get(3); }
    public IndustrialMachineKind kind() {
        var kinds = IndustrialMachineKind.values();
        return kinds[Math.clamp(data.get(4), 0, kinds.length - 1)];
    }
    public boolean usesExperience() { return kind() == IndustrialMachineKind.SYNTHESIZER; }

    @Override
    public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).hasItem()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int machineSlots = inputSlotCount + 1;
        boolean moved = index < machineSlots
                ? moveItemStackTo(stack, machineSlots, slots.size(), true)
                : moveItemStackTo(stack, 0, inputSlotCount, false);
        if (!moved) { return ItemStack.EMPTY; }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }
}
