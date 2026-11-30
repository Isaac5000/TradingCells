package com.cosmocraft.trading_cells.feature.trader.adapters.input;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Plans a complete return of payment buffers without mutating the player or source stacks. */
final class TradeInventoryReturn {
    private static final int PLAYER_SLOTS = 36;

    private TradeInventoryReturn() {
    }

    static Optional<List<ItemStack>> plan(Player player, List<ItemStack> stacks) {
        List<ItemStack> simulated = new ArrayList<>(PLAYER_SLOTS);
        for (int index = 0; index < PLAYER_SLOTS; index++) {
            simulated.add(player.getInventory().getItem(index).copy());
        }
        for (ItemStack source : stacks) {
            ItemStack remaining = source.copy();
            if (remaining.isEmpty()) {
                continue;
            }
            mergeIntoExistingStacks(simulated, remaining);
            fillEmptySlots(simulated, remaining);
            if (!remaining.isEmpty()) {
                return Optional.empty();
            }
        }
        return Optional.of(simulated);
    }

    private static void mergeIntoExistingStacks(List<ItemStack> simulated, ItemStack remaining) {
        for (ItemStack target : simulated) {
            if (remaining.isEmpty()) {
                return;
            }
            if (target.isEmpty() || !ItemStack.isSameItemSameComponents(target, remaining)) {
                continue;
            }
            int move = Math.min(remaining.getCount(), target.getMaxStackSize() - target.getCount());
            if (move > 0) {
                target.grow(move);
                remaining.shrink(move);
            }
        }
    }

    private static void fillEmptySlots(List<ItemStack> simulated, ItemStack remaining) {
        for (int index = 0; index < simulated.size() && !remaining.isEmpty(); index++) {
            if (!simulated.get(index).isEmpty()) {
                continue;
            }
            int move = Math.min(remaining.getCount(), remaining.getMaxStackSize());
            simulated.set(index, remaining.copyWithCount(move));
            remaining.shrink(move);
        }
    }

    static void commit(Player player, List<ItemStack> simulated) {
        for (int index = 0; index < PLAYER_SLOTS; index++) {
            player.getInventory().setItem(index, simulated.get(index));
        }
        player.getInventory().setChanged();
    }

}
