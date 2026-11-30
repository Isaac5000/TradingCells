package com.cosmocraft.trading_cells.feature.trader.adapters.input;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jspecify.annotations.Nullable;

/**
 * Operates on the Autotrader's existing payment slots, in ascending slot order.
 * The block entity retains ownership of persistence and change notifications.
 */
final class AutotraderPaymentBuffers {
    private static final int START_A = AutotraderBlockEntity.FIRST_INPUT_A_SLOT;
    private static final int START_B = AutotraderBlockEntity.FIRST_INPUT_B_SLOT;
    private static final int END = AutotraderBlockEntity.FIRST_OUTPUT_SLOT;

    private final List<ItemStack> items;

    AutotraderPaymentBuffers(List<ItemStack> items) {
        this.items = items;
    }

    boolean canPay(MerchantOffer offer) {
        ItemCost costA = offer.getItemCostA();
        @Nullable ItemCost costB = offer.getItemCostB().orElse(null);
        return countMatching(START_A, START_B, costA) >= offer.getCostA().getCount()
                && (costB == null || countMatching(START_B, END, costB) >= offer.getCostB().getCount());
    }

    /** Consumes an already validated payment; callers must check canPay and output capacity first. */
    void consume(MerchantOffer offer) {
        consume(START_A, START_B, offer.getItemCostA(), offer.getCostA().getCount());
        @Nullable ItemCost costB = offer.getItemCostB().orElse(null);
        if (costB != null) {
            consume(START_B, END, costB, offer.getCostB().getCount());
        }
    }

    List<ItemStack> copyAll() {
        List<ItemStack> result = new ArrayList<>();
        for (int slot = START_A; slot < END; slot++) {
            if (!items.get(slot).isEmpty()) {
                result.add(items.get(slot).copy());
            }
        }
        return result;
    }

    void clear() {
        for (int slot = START_A; slot < END; slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
    }

    /** Returns incompatible payments only if every stack fits in the player's inventory. */
    boolean returnIncompatible(Player player, MerchantOffer candidate) {
        List<Integer> incompatibleSlots = new ArrayList<>();
        List<ItemStack> toReturn = new ArrayList<>();
        collectIncompatible(START_A, START_B, candidate.getItemCostA(), incompatibleSlots, toReturn);
        collectIncompatible(START_B, END, candidate.getItemCostB().orElse(null), incompatibleSlots, toReturn);

        List<ItemStack> resultingInventory = TradeInventoryReturn.plan(player, toReturn).orElse(null);
        if (resultingInventory == null) {
            return false;
        }
        TradeInventoryReturn.commit(player, resultingInventory);
        for (int slot : incompatibleSlots) {
            items.set(slot, ItemStack.EMPTY);
        }
        return true;
    }

    private void collectIncompatible(
            int start, int end, @Nullable ItemCost cost, List<Integer> slots, List<ItemStack> stacks
    ) {
        for (int slot = start; slot < end; slot++) {
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty() && (cost == null || !cost.test(stack))) {
                slots.add(slot);
                stacks.add(stack.copy());
            }
        }
    }

    private int countMatching(int start, int end, ItemCost cost) {
        int count = 0;
        for (int slot = start; slot < end; slot++) {
            ItemStack stack = items.get(slot);
            if (cost.test(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private void consume(int start, int end, ItemCost cost, int count) {
        int remaining = count;
        for (int slot = start; slot < end && remaining > 0; slot++) {
            ItemStack stack = items.get(slot);
            if (cost.test(stack)) {
                int consumed = Math.min(remaining, stack.getCount());
                stack.shrink(consumed);
                remaining -= consumed;
                if (stack.isEmpty()) {
                    items.set(slot, ItemStack.EMPTY);
                }
            }
        }
    }
}
