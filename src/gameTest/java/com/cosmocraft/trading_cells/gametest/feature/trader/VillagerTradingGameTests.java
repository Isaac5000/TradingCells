package com.cosmocraft.trading_cells.gametest.feature.trader;

import com.cosmocraft.trading_cells.feature.captures.adapters.api.CapturedMobStackAdapter;
import com.cosmocraft.trading_cells.feature.captures.domain.model.CapturedMobKind;
import com.cosmocraft.trading_cells.feature.trader.adapters.input.VillagerTradingCellBlockEntity;
import com.cosmocraft.trading_cells.feature.trader.adapters.input.VillagerTradingCellMenu;
import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import com.cosmocraft.trading_cells.gametest.shared.GameTestFixtures;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.cosmocraft.trading_cells.platform.neoforge.network.TradingCellMenuSyncPayload;
import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.jspecify.annotations.Nullable;

/** Exercises the open menu, including the snapshot sent after a career promotion. */
public final class VillagerTradingGameTests {
    private VillagerTradingGameTests() { }

    public static List<GameTestCase> tests() {
        return List.of(new GameTestCase("villager_level_up_open_menu", 40, VillagerTradingGameTests::levelUp),
                new GameTestCase("trade_payment_return_atomic", 40, TradeInventoryReturnGameTests::verify),
                new GameTestCase("autotrader_payment_buffers", 40, AutotraderPaymentGameTests::verify),
                new GameTestCase("trader_profession_transitions", 40, VillagerProfessionGameTests::verify),
                new GameTestCase("villager_bulk_trade_2304", 40, VillagerTradingGameTests::bulkTrade),
                new GameTestCase("autotrader_bulk_trade_256", 40, AutotraderPaymentGameTests::bulkAutomaticTrade),
                new GameTestCase("temporary_discount_persistence", 40, TemporaryDiscountGameTests::verify));
    }

    private static void levelUp(GameTestHelper helper) {
        var villager = EntityTypes.VILLAGER.create(helper.getLevel(), EntitySpawnReason.LOAD);
        helper.assertTrue(villager != null, "Villager created");
        var farmer = helper.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION)
                .getOrThrow(VillagerProfession.FARMER);
        villager.setVillagerData(villager.getVillagerData().withProfession(farmer).withLevel(1));
        villager.setVillagerXp(9);
        var offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.BREAD), 12, 2, 0.05F));
        villager.setOffers(offers);
        var kind = CapturedMobKind.VILLAGER;
        var capture = new ItemStack(CapturedMobStackAdapter.capturerItem(kind));
        CapturedMobStackAdapter.setData(kind, capture, CapturedMobStackAdapter.createVillagerData(villager));
        var block = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("trading_cells", "villager_trading_cell"));
        helper.setBlock(GameTestFixtures.TEST_POS, block);
        var cell = helper.getBlockEntity(GameTestFixtures.TEST_POS, VillagerTradingCellBlockEntity.class);
        cell.insertVillagerFromCapturer(capture);
        var sent = new ArrayList<Packet<?>>();
        var player = connectedPlayer(helper, "trading-test", sent);
        try {
            cell.openTrade(player);
            helper.assertTrue(player.containerMenu instanceof VillagerTradingCellMenu, "Trading menu opened");
            var menu = (VillagerTradingCellMenu) player.containerMenu;
            int previousRevision = menu.offersRevision();
            int previousCount = menu.getOffers().size();
            menu.getSlot(0).set(new ItemStack(Items.EMERALD, 16));
            menu.slotsChanged(menu.getSlot(0).container);
            helper.assertTrue(menu.getSlot(2).hasItem(), "Trade result available");
            menu.clicked(2, 0, ContainerInput.PICKUP, player);
            helper.assertTrue(player.containerMenu == menu, "Same menu remains open");
            helper.assertValueEqual(menu.merchantLevel(), 2, "Level refreshed without reopening");
            helper.assertTrue(menu.getOffers().size() > previousCount, "New offers appended immediately");
            helper.assertTrue(menu.offersRevision() > previousRevision, "Client snapshot revision advanced");
            helper.assertTrue(menu.getCarried().is(Items.BREAD), "Original purchase completed once");
            helper.assertValueEqual(menu.selectedOfferIndex(), 0, "Original selection preserved");
            helper.assertTrue(sent.stream().anyMatch(packet ->
                    packet instanceof ClientboundCustomPayloadPacket custom
                    && custom.payload() instanceof TradingCellMenuSyncPayload state
                    && state.containerId() == menu.containerId && state.villagerLevel() == 2
                    && state.offers().size() > previousCount && state.offersRevision() > previousRevision),
                    "Promoted offers sent to the client while its menu is open");
        } finally {
            player.closeContainer();
            villager.discard();
        }
        helper.succeed();
    }

    private static ServerPlayer connectedPlayer(
            GameTestHelper helper, String name,
            List<Packet<?>> sent) {
        var player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), name),
                ClientInformation.createDefault()) {
            @Override public boolean isClientAuthoritative() { return false; }
        };
        var cookie = new CommonListenerCookie(player.getGameProfile(), 0,
                ClientInformation.createDefault(), false,
                ConnectionType.OTHER);
        new ServerGamePacketListenerImpl(helper.getLevel().getServer(),
                new Connection(PacketFlow.SERVERBOUND), player, cookie) {
            @Override
            public void send(Packet<?> packet,
                    @Nullable ChannelFutureListener listener) {
                sent.add(packet);
            }
        };
        player.setPos(Vec3.atCenterOf(helper.absolutePos(GameTestFixtures.TEST_POS)));
        return player;
    }

    private static void bulkTrade(GameTestHelper helper) {
        BulkTradeProfile.runRounds("manual", () -> bulkTradeOnce(helper));
        helper.succeed();
    }

    private static long bulkTradeOnce(GameTestHelper helper) {
        helper.setBlock(GameTestFixtures.TEST_POS, Blocks.AIR);
        final int operations = 36 * 64;
        final int initialVillagerXp = 250;
        var villager = EntityTypes.VILLAGER.create(helper.getLevel(), EntitySpawnReason.LOAD);
        helper.assertTrue(villager != null, "Villager created");
        var farmer = helper.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION)
                .getOrThrow(VillagerProfession.FARMER);
        villager.setVillagerData(villager.getVillagerData().withProfession(farmer).withLevel(5));
        villager.setVillagerXp(initialVillagerXp);
        var offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.BREAD),
                operations + 1, 2, 0.0F));
        villager.setOffers(offers);
        var kind = CapturedMobKind.VILLAGER;
        var capture = new ItemStack(CapturedMobStackAdapter.capturerItem(kind));
        CapturedMobStackAdapter.setData(kind, capture, CapturedMobStackAdapter.createVillagerData(villager));
        var block = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("trading_cells", "villager_trading_cell"));
        helper.setBlock(GameTestFixtures.TEST_POS, block);
        var cell = helper.getBlockEntity(GameTestFixtures.TEST_POS, VillagerTradingCellBlockEntity.class);
        cell.insertVillagerFromCapturer(capture);
        helper.assertValueEqual(cell.storedExperience(), 0, "Fresh cell starts without XP");
        var sent = new ArrayList<Packet<?>>();
        var player = connectedPlayer(helper, "bulk-trade-test", sent);
        try {
            for (int slot = 0; slot < 36; slot++) {
                player.getInventory().setItem(slot, new ItemStack(Items.EMERALD, 64));
            }
            cell.openTrade(player);
            helper.assertTrue(player.containerMenu instanceof VillagerTradingCellMenu, "Bulk trade menu opened");
            var menu = (VillagerTradingCellMenu) player.containerMenu;
            helper.assertValueEqual(menu.getOffers().size(), 1, "Fixed offer loaded");
            helper.assertValueEqual(menu.merchantLevel(), 5, "Master villager prevents career promotion");
            helper.assertTrue(menu.selectOfferFromPacket(player, 0, menu.offersRevision()), "Offer selected");
            helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 64, "Initial payment loaded");
            helper.assertTrue(menu.getSlot(2).hasItem(), "Result is available");
            sent.clear();
            long elapsed = BulkTradeProfile.measure(() -> menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player));

            int bread = 0;
            int emeralds = 0;
            for (int slot = 0; slot < 36; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(Items.BREAD)) {
                    bread += stack.getCount();
                } else if (stack.is(Items.EMERALD)) {
                    emeralds += stack.getCount();
                } else {
                    helper.assertTrue(stack.isEmpty(), "No unexpected item in the player inventory");
                }
            }
            helper.assertValueEqual(bread, operations, "One bulk click completes every paid trade");
            helper.assertValueEqual(emeralds, 0, "All emeralds consumed exactly once");
            helper.assertTrue(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(2).getItem().isEmpty(),
                    "No residual payment or result");
            helper.assertTrue(menu.getCarried().isEmpty(), "Bulk click does not leave cursor items");
            helper.assertValueEqual(menu.merchantXp(), initialVillagerXp + 2 * operations, "Career XP counts every trade");
            helper.assertTrue(cell.storedExperience() >= 3 * operations && cell.storedExperience() <= 6 * operations,
                    "Reward XP lies within the vanilla per-trade range");
            helper.assertValueEqual(menu.storedExperience(), cell.storedExperience(), "Menu XP synchronized");
            helper.assertValueEqual(menu.selectedOfferIndex(), 0, "Selected offer preserved");
            long snapshots = sent.stream().filter(packet ->
                    packet instanceof ClientboundCustomPayloadPacket custom
                    && custom.payload() instanceof TradingCellMenuSyncPayload state
                    && state.containerId() == menu.containerId).count();
            helper.assertValueEqual(snapshots, 1L, "Batch sends a single consolidated custom offer snapshot");
            TradingCells.LOGGER.info(
                    "BULK_TRADE_PROBE operations={} elapsed_ns={} reward_xp={} offer_snapshots={}",
                    operations, elapsed, cell.storedExperience(), snapshots);
            return elapsed;
        } finally {
            player.closeContainer();
            villager.discard();
            cell.discardContentsAfterBlockDrop();
            helper.setBlock(GameTestFixtures.TEST_POS, Blocks.AIR);
        }
    }
}
