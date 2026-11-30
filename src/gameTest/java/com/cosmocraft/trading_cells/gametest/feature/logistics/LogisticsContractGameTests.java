package com.cosmocraft.trading_cells.gametest.feature.logistics;

import com.cosmocraft.trading_cells.feature.logistics.adapters.input.*;
import com.cosmocraft.trading_cells.feature.logistics.adapters.neoforge.*;
import com.cosmocraft.trading_cells.feature.logistics.adapters.output.LogisticsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.*;
import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import static com.cosmocraft.trading_cells.gametest.feature.logistics.LogisticsTestFixtures.*;

public final class LogisticsContractGameTests {
    private LogisticsContractGameTests() {
    }

    public static List<GameTestCase> tests() {
        return List.of(
                new GameTestCase("logistics_profiles_persistence_and_upgrades", 20, LogisticsContractGameTests::profiles),
                new GameTestCase("logistics_pipe_save_profile_equivalence", 20, LogisticsContractGameTests::saveProfileEquivalence),
                new GameTestCase("logistics_reject_invalid_configuration", 20, LogisticsContractGameTests::invalidConfiguration),
                new GameTestCase("logistics_structured_component_filters", 20, LogisticsContractGameTests::components),
                new GameTestCase("logistics_external_failure_rollback", 20, LogisticsContractGameTests::rollback),
                new GameTestCase("logistics_fluid_gas_separation", 20, LogisticsContractGameTests::gases),
                new GameTestCase("logistics_contents_cardinality", 20, LogisticsContractGameTests::contentsCardinality),
                new GameTestCase("logistics_energy_long_bounds", 20, LogisticsContractGameTests::energy),
                new GameTestCase("logistics_crafting_atomic_batch", 60, LogisticsContractGameTests::crafting),
                new GameTestCase("logistics_crafting_remainders_atomic", 60, LogisticsContractGameTests::remainders));
    }

    private static void profiles(GameTestHelper helper) {
        var pipe = pipe(helper, ORIGIN, PipeKind.UNIVERSAL);
        var bare = pipe.face(Direction.NORTH).copy();
        bare.setPriority(Integer.MIN_VALUE);
        bare.setProfile(LogisticsResourceType.ITEM, new PipeResourceProfile(true, "base", List.of()));
        pipe.applyFaceConfiguration(Direction.NORTH, bare);
        pipe.replaceUpgrade(Direction.NORTH, PipeUpgradeTier.BASIC,
                LogisticsRegistrationAdapter.upgradeItem(PipeUpgradeTier.BASIC).get().getDefaultInstance());
        var upgraded = pipe.face(Direction.NORTH).copy();
        upgraded.setProfile(LogisticsResourceType.ITEM, new PipeResourceProfile(true, "upgrade", List.of()));
        pipe.applyFaceConfiguration(Direction.NORTH, upgraded);
        var saved = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
        var loaded = (LogisticsPipeBlockEntity) BlockEntity.loadStatic(pipe.getBlockPos(), pipe.getBlockState(),
                saved, helper.getLevel().registryAccess());
        helper.assertTrue(loaded != null, "Pipe reload");
        helper.assertValueEqual(loaded.face(Direction.NORTH).save(), pipe.face(Direction.NORTH).save(), "Exact persisted face");
        ItemStack returned = pipe.replaceUpgrade(Direction.NORTH, PipeUpgradeTier.BARE, ItemStack.EMPTY);
        helper.assertValueEqual(pipe.face(Direction.NORTH).profile(LogisticsResourceType.ITEM).channel(), "base", "Bare profile restored");
        pipe.replaceUpgrade(Direction.NORTH, PipeUpgradeTier.BASIC, returned);
        helper.assertValueEqual(pipe.face(Direction.NORTH).profile(LogisticsResourceType.ITEM).channel(), "upgrade", "Upgrade retains own profile");
        helper.succeed();
    }

    private static void saveProfileEquivalence(GameTestHelper helper) {
        var pipe = pipe(helper, ORIGIN, PipeKind.UNIVERSAL);
        var registries = helper.getLevel().registryAccess();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        for (Direction direction : Direction.values()) {
            var bare = pipe.face(direction);
            bare.setPriority(direction.ordinal() - 3);
            bare.setProfile(LogisticsResourceType.ITEM, new PipeResourceProfile(true,
                    "bare_" + direction.getSerializedName(), List.of()));
            pipe.applyFaceConfiguration(direction, bare);
        }
        pipe.setUpgradeTier(Direction.NORTH, PipeUpgradeTier.ULTIMATE);
        var upgraded = pipe.face(Direction.NORTH);
        var filter = new PipeFilterRule(PipeFilterRule.Action.ALLOW, PipeFilterRule.MatchKind.ID,
                "minecraft:diamond", PipeFilterRule.ComponentMatch.EXACT, "{test:1}", "route");
        upgraded.setProfile(LogisticsResourceType.ITEM, new PipeResourceProfile(true, "owned",
                List.of(filter), PipeResourceProfile.FilterMode.WHITELIST, PipeRoutingMode.FARTHEST));
        pipe.applyFaceConfiguration(Direction.NORTH, upgraded);
        var saved = pipe.saveWithFullMetadata(registries);
        for (Direction direction : Direction.values()) {
            String face = direction.getSerializedName();
            helper.assertValueEqual(saved.get("LogisticsFace" + face), pipe.face(direction).save(),
                    "Both profile banks persist on " + face);
            var stack = ItemStack.OPTIONAL_CODEC.parse(ops, saved.get("Upgrade" + face + "0")).getOrThrow();
            if (direction == Direction.NORTH) {
                helper.assertValueEqual(PipeUpgradeItem.storedProfiles(stack), upgraded.saveActiveProfiles(),
                        "Installed upgrade contains its active filters and routing");
                helper.assertTrue(stack.is(LogisticsRegistrationAdapter.upgradeItem(PipeUpgradeTier.ULTIMATE).get()),
                        "Installed upgrade item preserved");
            } else {
                helper.assertTrue(stack.isEmpty(), "Bare face retains empty upgrade slot on " + face);
            }
        }
        // Legacy surplus uses a separate persisted slot and must not be lost.
        var legacy = saved.copy();
        var legacyStack = ItemStack.OPTIONAL_CODEC.encodeStart(ops,
                LogisticsRegistrationAdapter.upgradeItem(PipeUpgradeTier.BASIC).get().getDefaultInstance()).getOrThrow();
        legacy.put("LegacyUpgradenorth0", legacyStack);
        var restored = (LogisticsPipeBlockEntity) BlockEntity.loadStatic(
                pipe.getBlockPos(), pipe.getBlockState(), legacy, registries);
        helper.assertTrue(restored != null, "Detached pipe loads with legacy surplus");
        var roundTrip = restored.saveWithFullMetadata(registries);
        helper.assertValueEqual(roundTrip, legacy, "Exact full persisted NBT after detached reload");
        roundTrip.getCompound("LogisticsFacenorth").orElseThrow().putInt("Priority", 999);
        roundTrip.remove("LegacyUpgradenorth0");
        helper.assertValueEqual(restored.saveWithFullMetadata(registries), legacy,
                "Returned NBT is independent from live faces and legacy inventory");
        helper.assertValueEqual(pipe.saveWithFullMetadata(registries), saved,
                "Detached migration does not mutate original pipe");
        helper.succeed();
    }

    private static void invalidConfiguration(GameTestHelper helper) {
        var configuration = new PipeFaceConfiguration();
        configuration.setPriority(Integer.MAX_VALUE);
        var valid = configuration.save();
        helper.assertTrue(PipeFaceConfiguration.isValidNetworkConfiguration(valid), "Maximum signed priority accepted");
        for (String key : List.of("SchemaVersion", "UpgradeTier", "Priority")) {
            var invalid = valid.copy();
            invalid.putLong(key, Long.MAX_VALUE);
            helper.assertFalse(PipeFaceConfiguration.isValidNetworkConfiguration(invalid), "Reject overflow: " + key);
        }
        var invalid = valid.copy();
        invalid.putString("Mode", "unknown");
        helper.assertFalse(PipeFaceConfiguration.isValidNetworkConfiguration(invalid), "Unknown mode rejected");
        var rule = valid.copy();
        var profiles = rule.getCompound("BareProfiles").orElseThrow();
        profiles.getCompound("Profileitem").orElseThrow().putInt("FilterCount", 17);
        helper.assertFalse(PipeFaceConfiguration.isValidNetworkConfiguration(rule), "Excessive filters rejected");
        helper.succeed();
    }

    private static void components(GameTestHelper helper) {
        var stack = new ItemStack(Items.DIAMOND_SWORD);
        stack.setDamageValue(10);
        CompoundTag custom = new CompoundTag();
        custom.putString("name", "alpha-beta");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        var resource = ItemResource.of(stack);
        String fingerprint = LogisticsComponentData.fingerprint(resource.getComponentsPatch());
        var adapter = new ItemLogisticsAdapter();
        var subset = new PipeFilterRule(PipeFilterRule.Action.ALLOW, PipeFilterRule.MatchKind.ID,
                "minecraft:diamond_sword", PipeFilterRule.ComponentMatch.SUBSET, "{\"minecraft:damage\":10}", "");
        helper.assertTrue(adapter.matches(resource, fingerprint, subset), "Subset matches a complete component value");
        var wrong = new PipeFilterRule(PipeFilterRule.Action.ALLOW, PipeFilterRule.MatchKind.ID,
                "minecraft:diamond_sword", PipeFilterRule.ComponentMatch.SUBSET, "{\"minecraft:damage\":1}", "");
        helper.assertFalse(adapter.matches(resource, fingerprint, wrong), "Substring is not component equality");
        for (var patch : List.of(DataComponentPatch.EMPTY, DataComponentPatch.builder().build(),
                DataComponentPatch.builder().remove(DataComponents.CUSTOM_NAME).build(), resource.getComponentsPatch())) {
            String expected = DataComponentPatch.CODEC.encodeStart(NbtOps.INSTANCE, patch).getOrThrow().toString();
            helper.assertValueEqual(LogisticsComponentData.serialized(patch), expected, "Serialization preserves vanilla encoding");
            helper.assertValueEqual(LogisticsComponentData.fingerprint(patch), expected, "Empty and edited identities remain unchanged");
        }
        helper.succeed();
    }

    private static void rollback(GameTestHelper helper) {
        var source = new ItemStacksResourceHandler(1);
        var destination = new ItemStacksResourceHandler(1) {
            @Override
            public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
                super.insert(index, resource, amount, transaction);
                throw new IllegalStateException("Deliberately broken external provider");
            }
        };
        ItemResource diamond = ItemResource.of(Items.DIAMOND);
        try (var transaction = Transaction.openRoot()) {
            source.insert(diamond, 32, transaction);
            transaction.commit();
        }
        var adapter = new ItemLogisticsAdapter();
        for (int attempt = 0; attempt < 3; attempt++) {
            helper.assertValueEqual(adapter.transfer(source, destination, diamond, 12), 0L, "Broken operation rejected");
        }
        helper.assertValueEqual(source.getAmountAsLong(0), 32L, "Source rolled back");
        helper.assertValueEqual(destination.getAmountAsLong(0), 0L, "Destination rolled back");
        var failCommit = new ItemStacksResourceHandler(1) {
            private int calls;
            @Override
            public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
                int inserted = super.insert(index, resource, amount, transaction);
                if (++calls == 2) {
                    throw new IllegalStateException("Deliberately broken committed transfer");
                }
                return inserted;
            }
        };
        helper.assertValueEqual(adapter.transfer(source, failCommit, diamond, 12), 0L, "Commit-stage failure rejected");
        helper.assertValueEqual(source.getAmountAsLong(0), 32L, "Commit-stage source rolled back");
        helper.assertValueEqual(failCommit.getAmountAsLong(0), 0L, "Commit-stage destination rolled back");
        var healthy = new ItemStacksResourceHandler(1);
        helper.assertValueEqual(adapter.transfer(source, healthy, diamond, 12), 12L, "Healthy provider still transfers");
        helper.assertValueEqual(source.getAmountAsLong(0), 20L, "Healthy transfer consumes exact amount");
        helper.assertValueEqual(healthy.getAmountAsLong(0), 12L, "Healthy transfer preserves exact amount");
        helper.succeed();
    }

    private static void gases(GameTestHelper helper) {
        var water = FluidResource.of(Fluids.WATER);
        var taggedGas = FluidResource.of(Fluids.LAVA);
        helper.assertFalse(FluidGasClassifier.isGas(water), "not_gases overrides gases inclusion");
        helper.assertTrue(FluidGasClassifier.isGas(taggedGas), "Datapack explicitly classifies gas");
        var source = new FluidStacksResourceHandler(2, 1000);
        var destination = new FluidStacksResourceHandler(2, 1000);
        try (var transaction = Transaction.openRoot()) {
            source.insert(water, 400, transaction);
            source.insert(taggedGas, 400, transaction);
            transaction.commit();
        }
        var fluid = new FluidLogisticsAdapter(LogisticsResourceType.FLUID);
        var gas = new FluidLogisticsAdapter(LogisticsResourceType.GAS);
        helper.assertValueEqual(fluid.transfer(source, destination, taggedGas, 100), 0L, "Fluid route rejects gases");
        helper.assertValueEqual(gas.transfer(source, destination, water, 100), 0L, "Gas route rejects liquids");
        helper.assertValueEqual(gas.transfer(source, destination, taggedGas, 100), 100L, "Gas transfer");
        helper.assertValueEqual(fluid.transfer(source, destination, water, 100), 100L, "Fluid transfer");
        helper.succeed();
    }

    private static void contentsCardinality(GameTestHelper helper) {
        var adapter = new ItemLogisticsAdapter();
        var single = new ItemStacksResourceHandler(1);
        var multiple = new ItemStacksResourceHandler(3);
        var stack = new ItemStack(Items.DIAMOND);
        var tag = new CompoundTag();
        tag.putString("fixture", "component-sensitive");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        var diamond = ItemResource.of(stack);
        var iron = ItemResource.of(Items.IRON_INGOT);

        helper.assertTrue(adapter.contents(single).isEmpty(), "Empty slot produces no resource");
        try (var transaction = Transaction.openRoot()) {
            single.insert(0, diamond, 7, transaction);
            multiple.insert(0, diamond, 3, transaction);
            multiple.insert(1, iron, 2, transaction);
            multiple.insert(2, diamond, 4, transaction);
            transaction.commit();
        }
        var one = adapter.contents(single);
        var many = adapter.contents(multiple);
        helper.assertValueEqual(one.size(), 1, "Single resource cardinality");
        helper.assertValueEqual(many.size(), 2, "Repeated identities aggregate");
        helper.assertValueEqual(one.getFirst().resource(), diamond, "Exact component-bearing identity");
        helper.assertValueEqual(one.getFirst().amount(), 7L, "Exact single-slot amount");
        helper.assertValueEqual(many.getFirst().resource(), diamond, "First-occurrence order preserved");
        helper.assertValueEqual(many.getFirst().amount(), 7L, "Repeated slot amounts summed");
        helper.assertValueEqual(many.get(1).resource(), iron, "Second identity remains separate");
        helper.assertValueEqual(many.get(1).amount(), 2L, "Second amount retained");
        helper.assertValueEqual(one.getFirst().componentFingerprint(), many.getFirst().componentFingerprint(),
                "Component identity independent of slot count");
        one.getFirst().icon().setCount(0);
        helper.assertTrue(!one.getFirst().icon().isEmpty(), "Presentation icon cannot mutate snapshot");
        try (var transaction = Transaction.openRoot()) {
            single.extract(0, diamond, 7, transaction);
            helper.assertTrue(adapter.contents(single).isEmpty(), "Read observes transaction-local removal");
        }
        helper.assertValueEqual(adapter.contents(single).getFirst().amount(), 7L, "Rollback observed immediately");

        var tank = new FluidStacksResourceHandler(1, 1000);
        var liquid = new FluidLogisticsAdapter(LogisticsResourceType.FLUID);
        var gas = new FluidLogisticsAdapter(LogisticsResourceType.GAS);
        try (var transaction = Transaction.openRoot()) {
            tank.insert(FluidResource.of(Fluids.WATER), 400, transaction);
            transaction.commit();
        }
        helper.assertValueEqual(liquid.contents(tank).getFirst().amount(), 400L, "Single liquid tank amount");
        helper.assertTrue(gas.contents(tank).isEmpty(), "Gas adapter does not enumerate liquid");
        helper.succeed();
    }

    private static void energy(GameTestHelper helper) {
        var source = new SimpleEnergyHandler(Integer.MAX_VALUE);
        var target = new SimpleEnergyHandler(Integer.MAX_VALUE);
        source.set(Integer.MAX_VALUE);
        var adapter = new EnergyLogisticsAdapter();
        var energy = adapter.contents(source).getFirst().resource();
        helper.assertValueEqual(adapter.transfer(source, target, energy, Long.MAX_VALUE), (long) Integer.MAX_VALUE, "Long request bounded by capacity API");
        helper.assertValueEqual(source.getAmountAsLong(), 0L, "No negative source");
        helper.assertValueEqual(target.getAmountAsLong(), (long) Integer.MAX_VALUE, "No overflow");
        helper.succeed();
    }

    private static void crafting(GameTestHelper helper) {
        var source = barrel(helper, SOURCE, Items.OAK_LOG, 1);
        var origin = pipe(helper, ORIGIN, PipeKind.ITEM);
        origin.setMode(Direction.WEST, PipeSideMode.EXTRACT);
        var player = (net.minecraft.server.level.ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        var grid = new java.util.ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        grid.set(0, new ItemStack(Items.OAK_LOG));
        network(helper).topologyReady(origin.getBlockPos(), LogisticsResourceType.ITEM);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(
                network(helper).topologyReady(origin.getBlockPos(), LogisticsResourceType.ITEM), "Crafting routes ready")).thenExecute(() -> {
            helper.assertFalse(NetworkCraftingService.craft(helper.getLevel(), origin.getBlockPos(), player, grid, 2), "Incomplete batch cancelled");
            helper.assertValueEqual(count(source, Items.OAK_LOG), 1, "All ingredients restored");
            helper.assertValueEqual(player.getInventory().countItem(Items.OAK_PLANKS), 0, "No partial batch result");
            helper.assertTrue(NetworkCraftingService.craft(helper.getLevel(), origin.getBlockPos(), player, grid, 1), "Available recipe crafted");
            helper.assertValueEqual(count(source, Items.OAK_LOG), 0, "Ingredient consumed once");
            helper.assertValueEqual(player.getInventory().countItem(Items.OAK_PLANKS), 4, "Exact recipe result");
            helper.succeed();
        });
    }

    private static void remainders(GameTestHelper helper) {
        var source = barrel(helper, SOURCE, Items.MILK_BUCKET, 1);
        source.setItem(1, new ItemStack(Items.MILK_BUCKET));
        source.setItem(2, new ItemStack(Items.MILK_BUCKET));
        source.setItem(3, new ItemStack(Items.SUGAR, 2));
        source.setItem(4, new ItemStack(Items.EGG));
        source.setItem(5, new ItemStack(Items.WHEAT, 3));
        var origin = pipe(helper, ORIGIN, PipeKind.ITEM);
        origin.setMode(Direction.WEST, PipeSideMode.EXTRACT);
        var settings = origin.face(Direction.WEST).copy();
        origin.setUpgradeTier(Direction.WEST, PipeUpgradeTier.IMPROVED);
        settings.setProfile(LogisticsResourceType.ITEM, new PipeResourceProfile(true, "", List.of(
                new PipeFilterRule(PipeFilterRule.Action.DENY, PipeFilterRule.MatchKind.ID,
                        "minecraft:bucket", PipeFilterRule.ComponentMatch.IGNORE, "", ""))));
        origin.applyFaceConfiguration(Direction.WEST, settings);
        var player = (net.minecraft.server.level.ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        var grid = List.of(new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET),
                new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.SUGAR), new ItemStack(Items.EGG),
                new ItemStack(Items.SUGAR), new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT),
                new ItemStack(Items.WHEAT));
        network(helper).topologyReady(origin.getBlockPos(), LogisticsResourceType.ITEM);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(
                network(helper).topologyReady(origin.getBlockPos(), LogisticsResourceType.ITEM), "Remainder routes ready")).thenExecute(() -> {
            helper.assertFalse(NetworkCraftingService.craft(helper.getLevel(), origin.getBlockPos(), player, grid, 1),
                    "Full inventory cancels output and all remainders");
            helper.assertValueEqual(count(source, Items.MILK_BUCKET), 3, "Milk buckets restored on rollback");
            helper.assertValueEqual(count(source, Items.SUGAR), 2, "Other ingredients restored");
            player.getInventory().setItem(0, ItemStack.EMPTY);
            player.getInventory().setItem(1, ItemStack.EMPTY);
            helper.assertTrue(NetworkCraftingService.craft(helper.getLevel(), origin.getBlockPos(), player, grid, 1),
                    "Remainders fall back to player when network filters reject buckets");
            helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 3, "All empty buckets preserved");
            helper.assertValueEqual(player.getInventory().countItem(Items.CAKE), 1, "Recipe output created once");
            helper.assertValueEqual(count(source, Items.MILK_BUCKET), 0, "Inputs consumed exactly once");
            helper.succeed();
        });
    }
}
