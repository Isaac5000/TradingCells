package com.cosmocraft.trading_cells.gametest.feature.trader;

import com.cosmocraft.trading_cells.feature.trader.adapters.input.VillagerTradingCellMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;

/** Exercises payment return through the public menu selection contract. */
final class TradeInventoryReturnGameTests {
    private TradeInventoryReturnGameTests() {
    }

    static void verify(GameTestHelper helper) {
        var player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        var menu = new VillagerTradingCellMenu(1, inventory);
        var offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.BREAD), 12, 2, 0.05F));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.APPLE), 12, 2, 0.05F));
        menu.setOffers(offers);
        for (int slot = 0; slot < 36; slot++) {
            inventory.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        inventory.setItem(0, new ItemStack(Items.DIAMOND, 60));
        var payment = new ItemStack(Items.DIAMOND, 5);
        menu.getSlot(0).set(payment);
        helper.assertTrue(!menu.selectOfferFromPacket(player, 1, menu.offersRevision()),
                "A partially fitting payment must be rejected atomically");
        helper.assertValueEqual(inventory.getItem(0).getCount(), 60, "Failure leaves the player unchanged");
        helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 5, "Failure leaves the payment unchanged");
        helper.assertValueEqual(menu.selectedOfferIndex(), 0, "Failure leaves the selected offer unchanged");

        inventory.setItem(1, ItemStack.EMPTY);
        var named = new ItemStack(Items.DIAMOND);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Named payment"));
        menu.getSlot(1).set(named);
        helper.assertTrue(!menu.selectOfferFromPacket(player, 1, menu.offersRevision()),
                "Different components cannot share the last free slot");
        helper.assertTrue(inventory.getItem(1).isEmpty(), "Failed return does not consume the empty slot");
        inventory.setItem(2, ItemStack.EMPTY);
        helper.assertTrue(menu.selectOfferFromPacket(player, 1, menu.offersRevision()),
                "Selection succeeds when both complete payments fit");
        helper.assertValueEqual(menu.selectedOfferIndex(), 1, "New offer selected");
        helper.assertValueEqual(inventory.getItem(0).getCount(), 64, "Merge fills the existing stack");
        helper.assertValueEqual(inventory.getItem(1).getCount(), 1, "The remainder goes into the first empty slot");
        helper.assertTrue(ItemStack.isSameItemSameComponents(named, inventory.getItem(2)),
                "The named payment keeps its components");
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(),
                "Both original payment slots are emptied on success");
        helper.succeed();
    }
}
