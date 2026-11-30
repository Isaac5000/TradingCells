package com.cosmocraft.trading_cells.gametest.feature.mobfarm;

import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureDisplayPedestalBlock;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureDisplayPedestalBlockEntity;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EntityEssenceData;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.CreatureDisplayOrientation;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.MobFarmRegistrationAdapter;
import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;

/** Ownership, legacy migration and two-high placement must never lose a creature model. */
public final class CreatureDisplayPedestalGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private CreatureDisplayPedestalGameTests() { }

    public static List<GameTestCase> tests() {
        return List.of(
                new GameTestCase("creature_display_pedestal_model_persistence", 40,
                        CreatureDisplayPedestalGameTests::modelPersistence),
                new GameTestCase("creature_display_pedestal_rejects_other_items", 40,
                        CreatureDisplayPedestalGameTests::rejectsOtherItems),
                new GameTestCase("creature_display_pedestal_cardinal_orientation", 40,
                        CreatureDisplayPedestalGameTests::cardinalOrientation),
                new GameTestCase("creature_display_pedestal_creative_break_drop", 40,
                        CreatureDisplayPedestalGameTests::creativeBreakDrop),
                new GameTestCase("creature_display_pedestal_survival_loot", 40,
                        CreatureDisplayPedestalGameTests::survivalLoot),
                new GameTestCase("creature_display_pedestal_two_high_placement", 40,
                        CreatureDisplayPedestalGameTests::twoHighPlacement),
                new GameTestCase("creature_display_pedestal_blocked_above", 40,
                        CreatureDisplayPedestalGameTests::blockedAbove),
                new GameTestCase("creature_display_pedestal_upper_survival_break", 40,
                        CreatureDisplayPedestalGameTests::upperSurvivalBreak),
                new GameTestCase("creature_display_pedestal_upper_creative_break", 40,
                        CreatureDisplayPedestalGameTests::upperCreativeBreak),
                new GameTestCase("creature_display_pedestal_lower_survival_break", 40,
                        CreatureDisplayPedestalGameTests::lowerSurvivalBreak),
                new GameTestCase("creature_display_pedestal_legacy_under_roof", 40,
                        CreatureDisplayPedestalGameTests::legacyUnderRoof),
                new GameTestCase("creature_display_pedestal_occupies_upper_space", 40,
                        CreatureDisplayPedestalGameTests::occupiesUpperSpace),
                new GameTestCase("creature_display_pedestal_legacy_migrates_when_free", 40,
                        CreatureDisplayPedestalGameTests::legacyMigratesWhenFree));
    }

    private static CreatureDisplayPedestalBlockEntity pedestal(GameTestHelper helper) {
        helper.setBlock(POS, MobFarmRegistrationAdapter.DISPLAY_PEDESTAL.get());
        return helper.getBlockEntity(POS, CreatureDisplayPedestalBlockEntity.class);
    }

    /** Place through the actual item path, not via helper.setBlock's bypass of placement checks. */
    private static void placeTwoHigh(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.STONE);
        helper.setBlock(POS, Blocks.AIR);
        helper.setBlock(POS.above(), Blocks.AIR);
        var player = MobSimulationGameTests.connectedPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL_ITEM.get(), 2));
        BlockPos support = helper.absolutePos(POS.below());
        var hit = new BlockHitResult(Vec3.atCenterOf(support).add(0, 0.5, 0),
                Direction.UP, support, false);
        var action = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(player.getMainHandItem().useOn(action).consumesAction(),
                "Placement must succeed when both vertical spaces are free");
        var lower = helper.getBlockState(POS);
        var upper = helper.getBlockState(POS.above());
        helper.assertTrue(lower.is(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL.get())
                        && upper.is(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL.get()),
                "One item occupies a lower pedestal and its upper space");
        helper.assertValueEqual(lower.getValue(CreatureDisplayPedestalBlock.HALF),
                DoubleBlockHalf.LOWER, "Lower part owns the base");
        helper.assertValueEqual(upper.getValue(CreatureDisplayPedestalBlock.HALF),
                DoubleBlockHalf.UPPER, "Upper part reserves the second block");
        helper.assertValueEqual(upper.getRenderShape(), net.minecraft.world.level.block.RenderShape.INVISIBLE,
                "Upper part reserves space without drawing the removed enclosure");
        helper.assertTrue(lower.getValue(CreatureDisplayPedestalBlock.TALL)
                        && upper.getValue(CreatureDisplayPedestalBlock.TALL),
                "New placements are two blocks high");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1,
                "Placement consumes exactly one pedestal");
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(POS.above())) == null,
                "Upper half must not own a duplicate block entity");
    }

    private static void legacyMigratesWhenFree(GameTestHelper helper) {
        helper.setBlock(POS.above(), Blocks.AIR);
        var stand = pedestal(helper);
        helper.assertFalse(helper.getBlockState(POS).getValue(CreatureDisplayPedestalBlock.TALL),
                "A preexisting pedestal starts as a legacy lower block");
        ItemStack model = EntityEssenceData.moduleFor(helper.getLevel(),
                Identifier.withDefaultNamespace("cow"));
        helper.assertTrue(stand.insert(model), "Legacy model survives migration");
        // Simulate reloading a preexisting block entity on a newly updated server.
        stand.onLoad();
        helper.runAfterDelay(5, () -> {
            var lower = helper.getBlockState(POS);
            var upper = helper.getBlockState(POS.above());
            helper.assertTrue(lower.getValue(CreatureDisplayPedestalBlock.TALL)
                            && upper.is(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL.get()),
                    "A legacy pedestal reserves the second block after a safe load");
            helper.assertValueEqual(upper.getValue(CreatureDisplayPedestalBlock.HALF),
                    DoubleBlockHalf.UPPER, "Migration creates the invisible upper half");
            helper.assertTrue(upper.getCollisionShape(helper.getLevel(),
                    helper.absolutePos(POS.above())).isEmpty(),
                    "Migrated upper part must not obstruct players");
            helper.assertTrue(upper.getShape(helper.getLevel(),
                    helper.absolutePos(POS.above())).isEmpty(),
                    "Migrated upper part must not intercept selection");
            helper.assertFalse(upper.canBeReplaced(),
                    "Migrated upper half still prohibits block placement");
            var retained = helper.getBlockEntity(POS, CreatureDisplayPedestalBlockEntity.class);
            helper.assertTrue(ItemStack.isSameItemSameComponents(model, retained.model()),
                    "Migrated pedestal preserves its saved model");
            helper.succeed();
        });
    }

    private static void occupiesUpperSpace(GameTestHelper helper) {
        placeTwoHigh(helper);
        BlockPos base = helper.absolutePos(POS);
        BlockPos upperPos = base.above();
        var upper = helper.getLevel().getBlockState(upperPos);
        helper.assertFalse(upper.canBeReplaced(), "Upper half must not be replaceable");
        helper.assertTrue(upper.getCollisionShape(helper.getLevel(), upperPos).isEmpty(),
                "Upper half must not collide with players or entities");
        helper.assertTrue(upper.getShape(helper.getLevel(), upperPos).isEmpty(),
                "Upper half must not act as an invisible selectable barrier");
        helper.assertTrue(upper.getRenderShape() == net.minecraft.world.level.block.RenderShape.INVISIBLE,
                "Upper half must remain invisible");

        var player = MobSimulationGameTests.connectedPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.STONE, 2));
        BlockHitResult hit = new BlockHitResult(
                new Vec3(base.getX() + 0.5, base.getY() + 0.9375, base.getZ() + 0.5),
                Direction.UP, base, false);
        var result = player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertFalse(result.consumesAction(),
                "A block cannot be placed in the non-solid but reserved upper half");
        helper.assertTrue(helper.getLevel().getBlockState(upperPos).is(
                MobFarmRegistrationAdapter.DISPLAY_PEDESTAL.get()),
                "Upper half stays reserved after a placement attempt");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 2,
                "Failed placement cannot consume stone");
        helper.succeed();
    }

    private static void twoHighPlacement(GameTestHelper helper) {
        placeTwoHigh(helper);
        helper.succeed();
    }

    private static void blockedAbove(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.STONE);
        helper.setBlock(POS, Blocks.AIR);
        helper.setBlock(POS.above(), Blocks.STONE);
        var player = MobSimulationGameTests.connectedPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL_ITEM.get(), 2));
        BlockPos support = helper.absolutePos(POS.below());
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(support).add(0, 0.5, 0),
                        Direction.UP, support, false));
        var placement = new BlockPlaceContext(context);
        helper.assertTrue(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL.get()
                        .getStateForPlacement(placement) == null,
                "A blocked upper space prevents new placement");
        helper.assertFalse(player.getMainHandItem().useOn(context).consumesAction(),
                "Blocked placement does not succeed");
        helper.assertTrue(helper.getBlockState(POS).isAir()
                        && helper.getBlockState(POS.above()).is(Blocks.STONE),
                "Neither slot nor the obstruction is replaced");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 2,
                "Failed placement does not consume a pedestal");
        helper.succeed();
    }

    private static void upperSurvivalBreak(GameTestHelper helper) {
        placeTwoHigh(helper);
        var stand = helper.getBlockEntity(POS, CreatureDisplayPedestalBlockEntity.class);
        ItemStack model = EntityEssenceData.moduleFor(helper.getLevel(),
                Identifier.withDefaultNamespace("cow"));
        helper.assertTrue(stand.insert(model), "Lower part owns the creature model");
        var player = MobSimulationGameTests.connectedPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos upper = helper.absolutePos(POS.above());
        helper.assertTrue(player.gameMode.destroyBlock(upper), "Breaking the upper half succeeds");
        helper.assertTrue(helper.getBlockState(POS).isAir() && helper.getBlockState(POS.above()).isAir(),
                "Both halves disappear on upper-half break");
        var dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(POS)).inflate(2));
        helper.assertValueEqual(dropped.stream().filter(entity -> entity.getItem()
                .is(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL_ITEM.get())).count(), 1L,
                "Survival breaking the upper half drops exactly one pedestal");
        helper.assertValueEqual(dropped.stream().filter(entity -> entity.getItem()
                .is(MobFarmRegistrationAdapter.ENTITY_MODULE.get())).count(), 1L,
                "Survival breaking the upper half returns exactly one model");
        helper.succeed();
    }

    private static void upperCreativeBreak(GameTestHelper helper) {
        placeTwoHigh(helper);
        var stand = helper.getBlockEntity(POS, CreatureDisplayPedestalBlockEntity.class);
        ItemStack model = EntityEssenceData.moduleFor(helper.getLevel(),
                Identifier.withDefaultNamespace("cow"));
        helper.assertTrue(stand.insert(model), "Lower part owns the creature model");
        var player = MobSimulationGameTests.connectedPlayer(helper);
        player.setGameMode(GameType.CREATIVE);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(POS.above())),
                "Creative breaking the upper half succeeds");
        helper.assertTrue(helper.getBlockState(POS).isAir() && helper.getBlockState(POS.above()).isAir(),
                "Creative breaking removes both halves");
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(POS)).inflate(2));
        helper.assertValueEqual(drops.stream().filter(entity -> entity.getItem()
                .is(MobFarmRegistrationAdapter.ENTITY_MODULE.get())).count(), 1L,
                "Creative upper-half destruction drops exactly one model");
        helper.assertValueEqual(drops.stream().filter(entity -> entity.getItem()
                .is(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL_ITEM.get())).count(), 0L,
                "Creative upper-half destruction never drops the block item");
        helper.succeed();
    }

    private static void lowerSurvivalBreak(GameTestHelper helper) {
        placeTwoHigh(helper);
        var stand = helper.getBlockEntity(POS, CreatureDisplayPedestalBlockEntity.class);
        ItemStack model = EntityEssenceData.moduleFor(helper.getLevel(),
                Identifier.withDefaultNamespace("cow"));
        helper.assertTrue(stand.insert(model), "Pedestal owns one module");
        var player = MobSimulationGameTests.connectedPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(POS)),
                "Survival breaking the lower half succeeds");
        helper.assertTrue(helper.getBlockState(POS).isAir() && helper.getBlockState(POS.above()).isAir(),
                "Breaking the lower half clears the upper reserved space");
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(POS)).inflate(2));
        helper.assertValueEqual(drops.stream().filter(entity -> entity.getItem()
                .is(MobFarmRegistrationAdapter.ENTITY_MODULE.get())).count(), 1L,
                "Breaking the lower half returns the module once");
        helper.assertValueEqual(drops.stream().filter(entity -> entity.getItem()
                .is(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL_ITEM.get())).count(), 1L,
                "Breaking the lower half returns the pedestal once");
        helper.succeed();
    }

    private static void legacyUnderRoof(GameTestHelper helper) {
        helper.setBlock(POS.above(), Blocks.STONE);
        var stand = pedestal(helper);
        ItemStack model = EntityEssenceData.moduleFor(helper.getLevel(),
                Identifier.withDefaultNamespace("cow"));
        helper.assertTrue(stand.insert(model), "Legacy single-block pedestal accepts modules");
        helper.assertFalse(helper.getBlockState(POS).getValue(CreatureDisplayPedestalBlock.TALL),
                "Existing saved pedestals use the legacy single-block state");
        helper.setBlock(POS.above(), Blocks.GOLD_BLOCK);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(helper.getBlockState(POS).is(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL.get()),
                    "Adding a neighboring roof never destroys a legacy pedestal");
            helper.assertFalse(helper.getBlockState(POS).getValue(CreatureDisplayPedestalBlock.TALL),
                    "A blocked second space must never be claimed by migration");
            helper.assertTrue(helper.getBlockState(POS.above()).is(Blocks.GOLD_BLOCK),
                    "Migration never overwrites an existing roof");
            helper.assertTrue(ItemStack.isSameItemSameComponents(model, stand.model()),
                    "Compatibility preserves existing creature modules under a roof");
            helper.succeed();
        });
    }

    private static void creativeBreakDrop(GameTestHelper helper) {
        var stand = pedestal(helper);
        ItemStack model = EntityEssenceData.moduleFor(helper.getLevel(),
                Identifier.withDefaultNamespace("cow"));
        helper.assertTrue(stand.insert(model), "Pedestal accepts a creature model");
        var player = MobSimulationGameTests.connectedPlayer(helper);
        player.setGameMode(GameType.CREATIVE);
        BlockPos pos = stand.getBlockPos();
        player.setPos(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);

        helper.assertTrue(player.gameMode.destroyBlock(pos), "Creative player breaks the pedestal");
        helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "Pedestal has been removed");
        helper.assertTrue(stand.model().isEmpty(), "Block entity is cleared after returning its model");

        var dropped = helper.getLevel().getEntitiesOfClass(
                ItemEntity.class, new AABB(pos).inflate(2),
                entity -> entity.getItem().is(MobFarmRegistrationAdapter.ENTITY_MODULE.get()));
        helper.assertValueEqual(dropped.size(), 1, "Creative destruction drops exactly one model");
        helper.assertTrue(ItemStack.isSameItemSameComponents(model, dropped.getFirst().getItem()),
                "Dropped model preserves entity data");
        helper.succeed();
    }

    private static void survivalLoot(GameTestHelper helper) {
        var stand = pedestal(helper);
        ItemStack model = EntityEssenceData.moduleFor(helper.getLevel(),
                Identifier.withDefaultNamespace("cow"));
        helper.assertTrue(stand.insert(model), "Pedestal stores a model");
        var drops = Block.getDrops(stand.getBlockState(), helper.getLevel(), stand.getBlockPos(),
                stand, null, ItemStack.EMPTY);
        helper.assertValueEqual(
                drops.stream().filter(item -> item.is(MobFarmRegistrationAdapter.ENTITY_MODULE.get())).count(),
                1L, "Survival loot contains exactly one creature model");
        helper.assertTrue(drops.stream().anyMatch(item -> ItemStack.isSameItemSameComponents(model, item)),
                "Survival drop preserves entity data");
        helper.succeed();
    }

    private static void cardinalOrientation(GameTestHelper helper) {
        // A PoseStack positive-Y rotation must face east at +90 and west at +270.
        Direction[] fronts = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        int[] expected = {180, 90, 0, 270};
        for (int i = 0; i < fronts.length; i++) {
            int regular = Math.floorMod(Math.round(CreatureDisplayOrientation.modelYaw(fronts[i], false)), 360);
            int dragon = Math.floorMod(Math.round(CreatureDisplayOrientation.modelYaw(fronts[i], true)), 360);
            helper.assertValueEqual(regular, expected[i], "Ordinary mob faces " + fronts[i]);
            helper.assertValueEqual(dragon, (expected[i] + 180) % 360,
                    "Dragon uses its reversed model axis facing " + fronts[i]);
        }
        helper.succeed();
    }

    private static void rejectsOtherItems(GameTestHelper helper) {
        var stand = pedestal(helper);
        helper.assertFalse(CreatureDisplayPedestalBlockEntity.accepts(Items.STICK.getDefaultInstance()),
                "Ordinary items cannot be displayed");
        helper.assertFalse(stand.insert(Items.STICK.getDefaultInstance()),
                "An invalid item must not fill the pedestal");
        helper.assertTrue(stand.model().isEmpty(), "Pedestal remains empty");
        helper.succeed();
    }

    private static void modelPersistence(GameTestHelper helper) {
        var stand = pedestal(helper);
        ItemStack model = EntityEssenceData.moduleFor(helper.getLevel(),
                Identifier.withDefaultNamespace("cow"));
        helper.assertTrue(CreatureDisplayPedestalBlockEntity.accepts(model),
                "An existing creature module must be supported");
        helper.assertTrue(stand.insert(model), "Model is inserted");
        stand.model().setCount(0);
        helper.assertTrue(stand.hasModel() && stand.matchesModel(model), "External model mutation is isolated");
        helper.assertFalse(stand.insert(model), "Second insertion must fail");
        helper.assertTrue(stand.model().getCount() == 1, "Only one item stored");
        CompoundTag stored = stand.saveWithFullMetadata(helper.getLevel().registryAccess());
        // Old worlds may contain this preference; it no longer grants animation.
        stored.putBoolean("DisplayRotating", true);
        stand.removeModel();
        stand.loadWithComponents(TagValueInput.create(
                ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), stored));
        helper.assertTrue(ItemStack.isSameItemSameComponents(model, stand.model()),
                "Saved module and its creature data survive reload");
        helper.assertFalse(stand.saveWithFullMetadata(helper.getLevel().registryAccess())
                .contains("DisplayRotating"), "Obsolete rotation state is discarded after loading");
        ItemStack extracted = stand.removeModel();
        helper.assertTrue(ItemStack.isSameItemSameComponents(model, extracted),
                "Extraction returns the same creature module");
        helper.assertTrue(stand.model().isEmpty(), "Extraction empties the pedestal");
        helper.succeed();
    }
}
