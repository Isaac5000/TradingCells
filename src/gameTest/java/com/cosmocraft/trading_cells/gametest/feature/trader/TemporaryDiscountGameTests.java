package com.cosmocraft.trading_cells.gametest.feature.trader;

import com.cosmocraft.trading_cells.feature.trader.adapters.minecraft.TemporaryTradeDiscountStore;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Exercises discount normalization and ownership at the public persistence boundary. */
final class TemporaryDiscountGameTests {
    private static final String DISCOUNTS = "TradingCellsTemporaryDiscounts";

    private TemporaryDiscountGameTests() {
    }

    static void verify(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var data = new CompoundTag();
        var first = new MerchantOffer(new ItemCost(Items.EMERALD, 8), new ItemStack(Items.BREAD), 16, 2, 0.05F);
        var second = new MerchantOffer(new ItemCost(Items.EMERALD, 8), new ItemStack(Items.APPLE), 16, 2, 0.05F);
        var offers = new MerchantOffers();
        offers.add(first);
        offers.add(second);
        var empty = TemporaryTradeDiscountStore.activeDiscounts(data, offers, 100, registries);
        helper.assertTrue(!empty.appliesTo(first) && empty.entries().isEmpty(), "Empty discounts never apply");
        TemporaryTradeDiscountStore.markOffer(data, offers, first, 100, registries);
        var initial = TemporaryTradeDiscountStore.activeDiscounts(data, offers, 100, registries);
        helper.assertTrue(initial.appliesTo(first) && !initial.appliesTo(second), "Offer identity is independent");
        helper.assertValueEqual(initial.nextExpiry(), 12100L, "Expiry is 12000 ticks");
        var saved = data.copy();
        TemporaryTradeDiscountStore.markOffer(data, offers, first, 100, registries);
        helper.assertValueEqual(data, saved, "Same-tick renewal is idempotent");
        TemporaryTradeDiscountStore.markOffer(data, offers, first, 200, registries);
        helper.assertValueEqual(initial.nextExpiry(), 12100L, "Snapshot is detached from later writes");
        TemporaryTradeDiscountStore.markOffer(data, offers, second, 300, registries);
        var both = TemporaryTradeDiscountStore.activeDiscounts(data, offers, 300, registries);
        helper.assertValueEqual(both.entries().size(), 2, "Independent discounts preserved");
        helper.assertValueEqual(both.nextExpiry(), 12200L, "Earliest expiry preserved");

        // An older duplicate must not shorten the existing discount.
        ListTag entries = data.getListOrEmpty(DISCOUNTS);
        CompoundTag duplicate = entries.getCompoundOrEmpty(0).copy();
        duplicate.putLong("ExpiresAt", 1000L);
        entries.add(duplicate);
        data.put(DISCOUNTS, entries);
        var normalized = TemporaryTradeDiscountStore.activeDiscounts(data, offers, 300, registries);
        helper.assertValueEqual(normalized.entries().size(), 2, "Duplicate identity normalized");
        helper.assertValueEqual(normalized.nextExpiry(), 12200L, "Latest expiry wins");
        var remaining = TemporaryTradeDiscountStore.activeDiscounts(data, offers, 12200, registries);
        helper.assertTrue(!remaining.appliesTo(first) && remaining.appliesTo(second), "Expiry boundary is exact");
        remaining.entries().getFirst().offerIdentity().putInt("tampered", 1);
        helper.assertTrue(remaining.appliesTo(second), "Returned identity is defensive");
        data.remove(DISCOUNTS);
        helper.assertTrue(remaining.appliesTo(second), "Snapshot survives removal of persisted state");

        data.putLong("TradingCellsTemporaryDiscountMask", 1L);
        data.putLong("TradingCellsTemporaryDiscountExpires", 15000L);
        var migrated = TemporaryTradeDiscountStore.activeDiscounts(data, offers, 14000, registries);
        helper.assertTrue(migrated.appliesTo(first) && !migrated.appliesTo(second), "Legacy index migration preserved");
        helper.assertTrue(!data.contains("TradingCellsTemporaryDiscountMask")
                && !data.contains("TradingCellsTemporaryDiscountExpires"), "Legacy keys removed");
        var expired = TemporaryTradeDiscountStore.activeDiscounts(data, offers, 15000, registries);
        helper.assertTrue(expired.entries().isEmpty() && !expired.appliesTo(first), "Singleton expires exactly");
        helper.assertTrue(!data.contains(DISCOUNTS), "Expired persisted entry removed");
        helper.succeed();
    }
}
