package com.cosmocraft.trading_cells.gametest.feature.energy;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilDrillBlockEntity;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilDepositFeature;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigPattern;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigBlueprint;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineRedstoneMode;
import java.util.List;
import java.util.LinkedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.GameType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class OilGameTests {
    private static final BlockPos POS = new BlockPos(2, 2, 2);
    private OilGameTests() {}

    public static List<GameTestCase> tests() {
        return List.of(
                new GameTestCase("oil_fluid_and_worldgen_registry", 40, OilGameTests::fluidAndRegistry),
                new GameTestCase("oil_swimming_and_escape", 40, OilGameTests::swimming),
                new GameTestCase("protected_lava_swimming", 40, OilGameTests::protectedLavaSwimming),
                new GameTestCase("oil_connected_combustion", 140, OilGameTests::combustion),
                new GameTestCase("oil_fire_from_higher_bank", 140, OilGameTests::bankFire),
                new GameTestCase("oil_worldgen_placement", 40, OilGameTests::worldgen),
                new GameTestCase("oil_drill_extraction_and_rollback", 40, OilGameTests::extraction),
                new GameTestCase("oil_drill_capacity_and_persistence", 40, OilGameTests::capacityAndPersistence),
                new GameTestCase("oil_rig_depth_and_ports", 40, OilGameTests::rigDepthAndPorts),
                new GameTestCase("oil_rig_rotated_deep_scan", 40, OilGameTests::deepRig),
                new GameTestCase("oil_rig_blueprint_layers", 40, OilGameTests::blueprint));
    }

    private static void blueprint(GameTestHelper h) {
        var plan = OilRigBlueprint.create();
        h.assertValueEqual(plan.width(), 3, "Plan width");
        h.assertValueEqual(plan.depth(), 3, "Plan depth");
        h.assertValueEqual(plan.height(), 4, "Plan height");
        String[] expected = {"F.FECOF.F", "F.F.-.F.F", "F.F.-.F.F", "FFFFMFFFF"};
        for (int y = 0; y < expected.length; y++) {
            var cells = plan.layer(y);
            h.assertValueEqual(cells.size(), 9, "One complete grid");
            var actual = new StringBuilder();
            for (var cell : cells) {
                var stack = cell.stack();
                char symbol = cell.air() ? '-' : stack.isEmpty() ? '.'
                        : stack.is(OilRegistration.FRAME_ITEM.get()) ? 'F'
                        : stack.is(OilRegistration.DRILL_ITEM.get()) ? 'C'
                        : stack.is(OilRegistration.ENERGY_PORT_ITEM.get()) ? 'E'
                        : stack.is(OilRegistration.OUTPUT_PORT_ITEM.get()) ? 'O'
                        : stack.is(OilRegistration.MOTOR_ITEM.get()) ? 'M' : '?';
                actual.append(symbol);
            }
            h.assertValueEqual(actual.toString(), expected[y], "Correct blueprint layer " + y);
        }
        for (var placement : plan.placements()) {
            if (placement.state().is(OilRegistration.FRAME.get())) {
                double expectedHeight = placement.y() == 3 ? 5.0 / 16 : 1.0;
                h.assertTrue(placement.state().getShape(h.getLevel(), h.absolutePos(POS)).bounds().maxY
                        == expectedHeight, "Roof cap and continuous column match blueprint");
            }
        }
        var materials = plan.materials();
        h.assertValueEqual(materials.size(), 5, "Five material types");
        h.assertValueEqual(materials.stream().mapToInt(stack -> stack.getCount()).sum(), 24, "Total required blocks");
        h.assertValueEqual(materials.stream().filter(stack -> stack.is(OilRegistration.FRAME_ITEM.get()))
                .findFirst().orElseThrow().getCount(), 20, "Exact frame count");
        // Reopening or changing layer cannot mutate authoritative data.
        plan.layer(0).get(6).stack().setCount(0);
        h.assertTrue(plan.layer(0).get(6).stack().is(OilRegistration.FRAME_ITEM.get()), "Fresh icon stacks");
        h.succeed();
    }

    private static OilDrillBlockEntity place(GameTestHelper h, BlockState deposit) {
        h.setBlock(POS.below(), deposit);
        h.setBlock(POS, OilRegistration.DRILL.get());
        var drill = (OilDrillBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(POS));
        var facing = drill.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        for (var cell : OilRigPattern.cells()) {
            h.getLevel().setBlockAndUpdate(cell.position(drill.getBlockPos(), facing),
                    OilRigPattern.block(cell.role()).defaultBlockState());
        }
        h.assertTrue(drill.structureValid(), "Complete rig");
        OilRigPattern.refreshFrameConnections(drill);
        for (var cell : OilRigPattern.cells()) {
            if (cell.role() == OilRigPattern.Role.FRAME) {
                var pos = cell.position(drill.getBlockPos(), facing);
                var state = h.getLevel().getBlockState(pos);
                h.assertTrue(state.getShape(h.getLevel(), pos).bounds().maxY
                        == (cell.y() == OilRigPattern.MOTOR_LEVEL ? 5.0 / 16 : 1.0),
                        "World frame height agrees with roof and continuous column");
            }
        }
        return drill;
    }

    private static void charge(GameTestHelper h, OilDrillBlockEntity drill, int amount) {
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(drill.energyHandler().insert(amount, tx), amount, "Exact FE input");
            tx.commit();
        }
    }

    private static void fluidAndRegistry(GameTestHelper h) {
        var source = OilRegistration.SOURCE.get();
        h.assertTrue(source.defaultFluidState().isSource(), "Oil source");
        h.assertFalse(OilRegistration.FLOWING.get().defaultFluidState().isSource(), "Oil flow is not a source");
        h.assertTrue(source.isSame(OilRegistration.FLOWING.get()), "One fluid family");
        h.assertFalse(source.isSame(Fluids.WATER) || source.isSame(Fluids.LAVA), "Distinct liquid");
        h.assertFalse(OilRegistration.TYPE.get().canConvertToSource(source.defaultFluidState(),
                h.getLevel(), h.absolutePos(POS)), "No infinite source creation");
        h.assertValueEqual(source.getBucket(), OilRegistration.BUCKET.get(), "Dedicated bucket");
        h.setBlock(POS, OilRegistration.OIL.get());
        h.assertTrue(h.getLevel().getFluidState(h.absolutePos(POS)).isSource(), "Real liquid block");
        var pickup = OilRegistration.OIL.get().pickupBlock(null, h.getLevel(), h.absolutePos(POS),
                h.getLevel().getBlockState(h.absolutePos(POS)));
        h.assertTrue(pickup.is(OilRegistration.BUCKET.get()), "Finite world source fills a bucket");
        h.assertTrue(h.getLevel().getFluidState(h.absolutePos(POS)).isEmpty(), "Source removed");
        h.setBlock(POS, OilRegistration.DEPOSIT.get());
        var state = h.getLevel().getBlockState(h.absolutePos(POS));
        h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) < 0, "Unbreakable deposit");
        h.assertValueEqual(state.getPistonPushReaction(), PushReaction.IMMOVEABLE, "Immovable deposit");
        h.assertTrue(state.is(BlockTags.WITHER_IMMUNE) && state.is(BlockTags.DRAGON_IMMUNE), "Boss protection");
        h.assertTrue(OilRegistration.DEPOSIT.get().asItem() == OilRegistration.DEPOSIT_ITEM.get(),
                "Reservoir available as creative block item");
        h.assertTrue(state.is(BlockTags.FEATURES_CANNOT_REPLACE), "Worldgen protection");
        var registries = h.getLevel().registryAccess();
        for (String name : List.of("oil_pocket", "oil_bedrock")) {
            var id = Identifier.fromNamespaceAndPath("trading_cells", name);
            h.assertTrue(registries.lookupOrThrow(Registries.FEATURE)
                    .get(ResourceKey.create(Registries.FEATURE, id)).isPresent(), "Feature loaded: " + name);
            h.assertTrue(registries.lookupOrThrow(Registries.PLACED_FEATURE)
                    .get(ResourceKey.create(Registries.PLACED_FEATURE, id)).isPresent(), "Placement loaded: " + name);
        }
        h.succeed();
    }

    private static void swimming(GameTestHelper h) {
        // Controlled two-deep pool; movement executes through LivingEntity.travel.
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 1, z), OilRegistration.OIL.get());
                h.setBlock(new BlockPos(x, 2, z), OilRegistration.OIL.get());
                h.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var origin = h.absolutePos(new BlockPos(2, 1, 2));
        player.setPos(origin.getX() + .5, origin.getY() + .1, origin.getZ() + .5);
        player.setYRot(0);
        player.setDeltaMovement(Vec3.ZERO);
        double startZ = player.getZ();
        for (int tick = 0; tick < 12; tick++) {
            h.assertTrue(player.getFluidInteraction().update(player, true), "Player immersed in oil");
            player.travel(new Vec3(0, 0, 1));
        }
        h.assertTrue(player.getZ() - startZ > .30, "Oil permits horizontal movement");
        h.assertTrue(player.getZ() - startZ < 1.0, "Oil remains viscous");
        player.setDeltaMovement(Vec3.ZERO);
        double startY = player.getY();
        var type = OilRegistration.TYPE.get();
        h.assertTrue(type.canSwim(player), "Swimming enabled");
        for (int tick = 0; tick < 35; tick++) {
            player.getFluidInteraction().update(player, true);
            player.jumpInFluid(type);
            player.travel(Vec3.ZERO);
            if (player.getY() >= origin.getY() + 1.90) {
                break;
            }
        }
        h.assertTrue(player.getY() - startY > 1.5, "Swimmer can rise to the surface");
        h.succeed();
    }

    private static void protectedLavaSwimming(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var origin = h.absolutePos(new BlockPos(2, 1, 2));
        var lavaType = NeoForgeMod.LAVA_TYPE.value();
        // Use a real fluid pool and initialize the entity's first tick outside it.
        player.setPos(origin.getX() + .5, origin.getY() + 3, origin.getZ() + .5);
        player.tick();
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 1, z), Blocks.LAVA);
                h.setBlock(new BlockPos(x, 2, z), Blocks.LAVA);
            }
        }
        player.setPos(origin.getX() + .5, origin.getY() + .1, origin.getZ() + .5);
        player.setYRot(0);
        player.setDeltaMovement(Vec3.ZERO);
        player.getFluidInteraction().update(player, true);
        h.assertTrue(player.isInLava(), "Real lava immersion");
        h.assertFalse(player.canSwimInFluidType(lavaType), "Unprotected lava unchanged");
        player.lavaIgnite();
        h.assertTrue(player.getRemainingFireTicks() > 0, "Unprotected lava ignites");
        player.travel(new Vec3(0, 0, 1));
        double unprotected = player.getDeltaMovement().z;
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false, false));
        h.assertTrue(player.canSwimInFluidType(lavaType), "Hidden resistance enables swimming");
        player.lavaIgnite();
        h.assertTrue(player.getRemainingFireTicks() <= 0, "Protected lava clears existing fire");
        player.lavaIgnite();
        h.assertTrue(player.getRemainingFireTicks() <= 0, "Protected lava does not ignite");
        player.setPos(origin.getX() + .5, origin.getY() + .1, origin.getZ() + .5);
        player.setDeltaMovement(Vec3.ZERO);
        player.getFluidInteraction().update(player, true);
        player.travel(new Vec3(0, 0, 1));
        double protectedSpeed = player.getDeltaMovement().z;
        h.assertTrue(protectedSpeed > unprotected, "Water drag instead of lava drag");
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
                h.setBlock(new BlockPos(x, 2, z), Blocks.WATER);
            }
        }
        player.setPos(origin.getX() + .5, origin.getY() + .1, origin.getZ() + .5);
        player.setDeltaMovement(Vec3.ZERO);
        player.getFluidInteraction().update(player, true);
        // The normal entity update maintains the cached water flag.
        player.tick();
        player.setDeltaMovement(Vec3.ZERO);
        player.travel(new Vec3(0, 0, 1));
        h.assertTrue(Math.abs(player.getDeltaMovement().z - protectedSpeed) < .001,
                "Same horizontal response as water");
        player.removeEffect(MobEffects.FIRE_RESISTANCE);
        h.assertFalse(player.canSwimInFluidType(lavaType), "Protection removal revokes swimming");
        player.lavaIgnite();
        h.assertTrue(player.getRemainingFireTicks() > 0, "Ignition restored when protection expires");
        h.succeed();
    }

    private static void combustion(GameTestHelper h) {
        var start = new BlockPos(1, 1, 1);
        var second = new BlockPos(2, 1, 1);
        var third = new BlockPos(2, 2, 1);
        var isolated = new BlockPos(4, 1, 3);
        // Stone walls prevent normal flow from connecting the isolated source.
        for (int x = 0; x <= 4; x++) {
            for (int y = 0; y <= 3; y++) {
                for (int z = 0; z <= 4; z++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        for (var pos : List.of(start, second, third, isolated)) {
            h.setBlock(pos, OilRegistration.OIL.get());
        }
        h.setBlock(start.above(), Blocks.FIRE);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getBlockState(h.absolutePos(start))
                        .is(OilRegistration.BURNING_OIL.get()), "Ordinary fire ignites crude"))
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getBlockState(h.absolutePos(third))
                        .is(OilRegistration.BURNING_OIL.get()), "Fire reaches vertically connected oil"))
                .thenWaitUntil(() -> {
                    for (var pos : List.of(start, second, third)) {
                        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(pos)).isAir(),
                                "Connected oil consumed");
                    }
                })
                .thenExecute(() -> {
                    h.assertTrue(h.getLevel().getBlockState(h.absolutePos(isolated)).is(OilRegistration.OIL.get()),
                            "Disconnected oil preserved");
                    h.assertTrue(h.getLevel().getBlockState(h.absolutePos(start.below())).is(Blocks.STONE),
                            "Ground preserved");
                })
                .thenSucceed();
    }

    private static void bankFire(GameTestHelper h) {
        // Reproduce a pool one block lower than the grass supporting the fire.
        var first = new BlockPos(2, 1, 2);
        var second = new BlockPos(3, 1, 2);
        var bank = new BlockPos(1, 1, 2);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
        }
        h.setBlock(bank, Blocks.GRASS_BLOCK);
        h.setBlock(first, OilRegistration.OIL.get());
        h.setBlock(second, OilRegistration.OIL.get());
        h.setBlock(bank.above(), Blocks.FIRE);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getBlockState(h.absolutePos(first))
                        .is(OilRegistration.BURNING_OIL.get()), "Fire on higher bank ignites exposed oil"))
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().getBlockState(h.absolutePos(second))
                        .is(OilRegistration.BURNING_OIL.get()), "Fire crosses connected pool"))
                .thenWaitUntil(() -> {
                    h.assertTrue(h.getLevel().getBlockState(h.absolutePos(first)).isAir(), "First source consumed");
                    h.assertTrue(h.getLevel().getBlockState(h.absolutePos(second)).isAir(), "Second source consumed");
                })
                .thenSucceed();
    }

    private static void worldgen(GameTestHelper h) {
        var level = h.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var random = RandomSource.create(1234);
        BlockPos reference = h.absolutePos(POS);
        int x = Math.floorDiv(reference.getX(), 16) * 16 + 8;
        int z = Math.floorDiv(reference.getZ(), 16) * 16 + 8;
        // Use the already loaded fixture chunk; restore every touched block.
        var origin = new BlockPos(x, level.getMinY() + 40, z);
        var saved = new LinkedHashMap<BlockPos, BlockState>();
        var pocket = new OilDepositFeature(false);
        var deep = new OilDepositFeature(true);
        try {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -1; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        var pos = origin.offset(dx, dy, dz);
                        saved.put(pos, level.getBlockState(pos));
                        level.setBlock(pos, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            var obstruction = origin.offset(2, 0, 0);
            level.setBlock(obstruction, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.assertFalse(pocket.place(level, generator, random, origin), "Open shell rejected");
            h.assertTrue(level.getBlockState(origin).is(Blocks.DEEPSLATE), "No partial generation");
            level.setBlock(obstruction, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.assertFalse(pocket.place(level, generator, random, origin.offset(-8, 0, 0)), "Chunk boundary rejected");
            h.assertTrue(pocket.place(level, generator, random, origin), "Sealed pocket generated");
            int sources = 0;
            for (var pos : saved.keySet()) {
                if (level.getFluidState(pos).isSource()
                        && level.getFluidState(pos).getType() == OilRegistration.SOURCE.get()) sources++;
            }
            h.assertValueEqual(sources, 10, "Ten finite source blocks");
            var bottom = new BlockPos(x, level.getMinY(), z);
            for (int dy = 0; dy <= 5; dy++) {
                var pos = bottom.above(dy);
                saved.put(pos, level.getBlockState(pos));
                level.setBlock(pos, (dy <= 2 ? Blocks.BEDROCK : Blocks.DEEPSLATE).defaultBlockState(),
                        Block.UPDATE_CLIENTS);
            }
            h.assertTrue(deep.place(level, generator, random, bottom.above(4)), "Deep deposit generated");
            h.assertTrue(level.getBlockState(bottom.above(2)).is(OilRegistration.DEPOSIT.get()),
                    "Highest accessible bedrock replaced");
            h.assertTrue(level.getBlockState(bottom).is(Blocks.BEDROCK), "Bottom layer preserved");
            h.assertTrue(level.getBlockState(bottom.above(1)).is(Blocks.BEDROCK), "Lower bedrock preserved");
        } finally {
            saved.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
        }
        h.succeed();
    }

    private static void extraction(GameTestHelper h) {
        var drill = place(h, Blocks.BEDROCK.defaultBlockState());
        charge(h, drill, 1000);
        drill.processTick();
        h.assertValueEqual(drill.storedFE(), 1000, "Ordinary bedrock does not produce oil");
        h.setBlock(POS.below(), OilRegistration.DEPOSIT.get());
        for (int i = 0; i < 50; i++) drill.processTick();
        h.assertValueEqual(drill.progress(), 50, "Half cycle");
        h.assertValueEqual(drill.storedOil(), 0, "No premature output");
        drill.processTick();
        h.assertValueEqual(drill.progress(), 50, "Pause when FE is empty");
        charge(h, drill, 1000);
        for (int i = 0; i < 50; i++) drill.processTick();
        h.assertValueEqual(drill.storedOil(), 1000, "One batch");
        h.assertValueEqual(drill.storedFE(), 0, "Exactly 2000 FE");
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(POS.below())).is(OilRegistration.DEPOSIT.get()),
                "Reservoir remains intact");
        var oil = FluidResource.of(OilRegistration.SOURCE.get());
        var facing = drill.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        var output = OilRigPattern.port(drill.getBlockPos(), facing, OilRigPattern.Role.OUTPUT);
        var input = OilRigPattern.port(drill.getBlockPos(), facing, OilRigPattern.Role.ENERGY);
        var tank = h.getLevel().getCapability(Capabilities.Fluid.BLOCK, output, Direction.NORTH);
        h.assertTrue(tank != null, "Fluid pipe capability");
        h.assertTrue(h.getLevel().getCapability(Capabilities.Fluid.BLOCK, drill.getBlockPos(), Direction.DOWN) == null,
                "Bottom reserved for reservoir");
        h.assertTrue(h.getLevel().getCapability(Capabilities.Energy.BLOCK, input, Direction.UP) != null,
                "Energy input capability");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(tank.extract(0, oil, 1000, tx), 1000, "Simulated extraction");
        }
        h.assertValueEqual(drill.storedOil(), 1000, "Rollback restores oil");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(tank.insert(0, oil, 1000, tx), 0, "No external insertion");
            h.assertValueEqual(tank.extract(0, FluidResource.of(Fluids.WATER), 1000, tx), 0, "No wrong fluid");
            h.assertValueEqual(tank.extract(0, oil, 1000, tx), 1000, "Committed extraction");
            tx.commit();
        }
        h.assertValueEqual(drill.storedOil(), 0, "No duplicated oil");
        charge(h, drill, 1000);
        drill.processTick();
        h.setBlock(POS.below(), Blocks.STONE);
        drill.processTick();
        h.assertValueEqual(drill.progress(), 0, "Removing deposit resets progress");
        h.assertValueEqual(drill.storedFE(), 980, "No debit without reservoir");
        h.succeed();
    }

    private static void rigDepthAndPorts(GameTestHelper h) {
        var drill = place(h, Blocks.STONE.defaultBlockState());
        var level = h.getLevel();
        var origin = drill.getBlockPos();
        var facing = drill.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        var input = OilRigPattern.port(origin, facing, OilRigPattern.Role.ENERGY);
        var output = OilRigPattern.port(origin, facing, OilRigPattern.Role.OUTPUT);
        h.assertValueEqual(input, origin.relative(facing.getCounterClockWise()), "Energy directly left of controller");
        h.assertValueEqual(output, origin.relative(facing.getClockWise()), "Oil directly right of controller");
        h.assertTrue(level.getBlockState(origin.above(3).north()).is(OilRegistration.FRAME.get()),
                "Motor has adjacent placement support");
        h.assertTrue(level.getBlockState(origin.above(4)).isAir(), "No floating motor required");
        var target = origin.below(12);
        var old = level.getBlockState(target);
        try {
            level.setBlockAndUpdate(target, OilRegistration.DEPOSIT.get().defaultBlockState());
            h.assertTrue(level.getCapability(Capabilities.Energy.BLOCK, origin, Direction.UP) == null, "Controller has no energy port");
            h.assertTrue(level.getCapability(Capabilities.Fluid.BLOCK, origin, Direction.UP) == null, "Controller has no oil port");
            h.assertTrue(level.getCapability(Capabilities.Fluid.BLOCK, input, Direction.UP) == null, "Energy port is not a fluid port");
            h.assertTrue(level.getCapability(Capabilities.Energy.BLOCK, output, Direction.UP) == null, "Fluid port is not an energy port");
            var handler = level.getCapability(Capabilities.Energy.BLOCK, input, Direction.UP);
            try (var tx = Transaction.openRoot()) {
                h.assertValueEqual(handler.insert(1000, tx), 1000, "Actual energy port");
                tx.commit();
            }
            drill.processTick();
            h.assertValueEqual(drill.depth(), 12, "Deep reservoir found");
            h.assertValueEqual(drill.deployed(), 1, "Shaft lowers one block");
            h.assertValueEqual(drill.progress(), 0, "No extraction during deployment");
            for (int i = 0; i < 10; i++) drill.processTick();
            h.assertValueEqual(drill.deployed(), 11, "Depth reached before production");
            drill.processTick();
            h.assertValueEqual(drill.progress(), 1, "Production begins at reservoir");
            var motor = origin.above(3);
            level.setBlockAndUpdate(motor, Blocks.AIR.defaultBlockState());
            int before = drill.storedFE();
            drill.processTick();
            h.assertValueEqual(drill.storedFE(), before, "Broken structure consumes no energy");
            try (var tx = Transaction.openRoot()) {
                h.assertValueEqual(handler.insert(100, tx), 0, "Previously cached port rejects invalid structure");
            }
            level.setBlockAndUpdate(motor, OilRegistration.MOTOR.get().defaultBlockState());
            h.assertTrue(drill.structureValid(), "Repaired structure");
            h.assertTrue(level.getBlockState(target).is(OilRegistration.DEPOSIT.get()), "No terrain destruction");
        } finally {
            level.setBlockAndUpdate(target, old);
        }
        h.succeed();
    }

    private static void deepRig(GameTestHelper h) {
        var level = h.getLevel();
        var reference = h.absolutePos(POS);
        var origin = new BlockPos(reference.getX(), level.getMinY() + 140, reference.getZ());
        var saved = new LinkedHashMap<BlockPos, BlockState>();
        var target = origin.below(96);
        try {
            // Independent east-facing plan: not derived from OilRigPattern.
            for (int y = 0; y <= 4; y++) {
                for (int x = -2; x <= 2; x++) {
                    for (int z = -2; z <= 2; z++) {
                        var pos = origin.offset(x, y, z);
                        saved.put(pos, level.getBlockState(pos));
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
            saved.put(target, level.getBlockState(target));
            level.setBlockAndUpdate(target, OilRegistration.DEPOSIT.get().defaultBlockState());
            var barrier = origin.below(32);
            saved.put(barrier, level.getBlockState(barrier));
            level.setBlockAndUpdate(barrier, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(origin, OilRegistration.DRILL.get().defaultBlockState()
                    .setValue(AbstractPortableMachineBlock.FACING, Direction.EAST));
            var frame = OilRegistration.FRAME.get().defaultBlockState();
            for (int y = 0; y < 4; y++) {
                for (int x : new int[]{-1, 1}) {
                    for (int z : new int[]{-1, 1}) {
                        level.setBlockAndUpdate(origin.offset(x, y, z), frame);
                    }
                }
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                level.setBlockAndUpdate(origin.above(3).relative(side), frame);
            }
            level.setBlockAndUpdate(origin.north(), OilRegistration.ENERGY_PORT.get().defaultBlockState());
            level.setBlockAndUpdate(origin.south(), OilRegistration.OUTPUT_PORT.get().defaultBlockState());
            level.setBlockAndUpdate(origin.above(3), OilRegistration.MOTOR.get().defaultBlockState());
            var drill = (OilDrillBlockEntity) level.getBlockEntity(origin);
            h.assertTrue(drill.structureValid(), "East-facing blueprint");
            charge(h, drill, 1000);
            charge(h, drill, 1000);
            drill.processTick();
            h.assertValueEqual(drill.depth(), 0, "First scan stops after 64 cells");
            h.assertValueEqual(drill.storedFE(), 2000, "Search does not debit FE");
            drill.processTick();
            h.assertValueEqual(drill.depth(), 96, "Second scan finds deep target");
            h.assertValueEqual(drill.deployed(), 1, "First deployment tick");
            for (int i = 0; i < 94; i++) drill.processTick();
            h.assertValueEqual(drill.deployed(), 95, "No artificial depth limit");
            h.assertValueEqual(drill.progress(), 0, "No early production");
            drill.processTick();
            h.assertValueEqual(drill.deployed(), 96, "Actual reservoir depth");
            h.assertValueEqual(drill.progress(), 1, "First extraction tick");
            h.assertValueEqual(drill.storedFE(), 80, "Deployment and one extraction tick cost");
            h.assertTrue(level.getBlockState(barrier).is(Blocks.STONE), "Shaft does not destroy stone");
            var restored = new OilDrillBlockEntity(origin, drill.getBlockState());
            restored.setLevel(level);
            restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                    level.registryAccess(), drill.saveCustomOnly(level.registryAccess())));
            h.assertValueEqual(restored.depth(), 96, "Depth persists");
            h.assertValueEqual(restored.deployed(), 96, "Shaft deployment persists");
            h.assertValueEqual(restored.storedFE(), 80, "Stored energy persists");
            h.assertValueEqual(restored.progress(), 1, "Paid progress persists");
        } finally {
            saved.forEach(level::setBlockAndUpdate);
        }
        h.succeed();
    }

    private static void capacityAndPersistence(GameTestHelper h) {
        var drill = place(h, OilRegistration.DEPOSIT.get().defaultBlockState());
        h.assertValueEqual(drill.machineDiagnosticSnapshot().outputUsed(), 0, "Empty diagnostic tank");
        h.assertValueEqual(drill.machineDiagnosticSnapshot().outputCapacity(), 8000, "Diagnostic capacity");
        for (int batch = 0; batch < 8; batch++) {
            charge(h, drill, 1000);
            charge(h, drill, 1000);
            for (int tick = 0; tick < 100; tick++) drill.processTick();
        }
        h.assertValueEqual(drill.storedOil(), 8000, "Tank capacity");
        h.assertValueEqual(drill.machineDiagnosticSnapshot().outputUsed(), 8000, "Full diagnostic tank");
        charge(h, drill, 1000);
        drill.processTick();
        h.assertValueEqual(drill.storedFE(), 1000, "Full tank blocks debit");
        try (var tx = Transaction.openRoot()) {
            drill.fluidHandler().extract(0, FluidResource.of(OilRegistration.SOURCE.get()), 1000, tx);
            tx.commit();
        }
        drill.processTick();
        drill.setRedstoneMode(MachineRedstoneMode.LOW_SIGNAL_PAUSES);
        drill.processServerTick();
        h.assertValueEqual(drill.progress(), 1, "Redstone pauses extraction");
        var restored = new OilDrillBlockEntity(drill.getBlockPos(), drill.getBlockState());
        restored.setLevel(h.getLevel());
        restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                h.getLevel().registryAccess(), drill.saveCustomOnly(h.getLevel().registryAccess())));
        h.assertValueEqual(restored.progress(), 1, "Persisted progress");
        h.assertValueEqual(restored.storedFE(), 980, "Persisted FE");
        h.assertValueEqual(restored.storedOil(), 7000, "Persisted oil");
        h.assertValueEqual(restored.machineDiagnosticSnapshot().outputUsed(), 7000, "Partial diagnostic tank");
        h.assertValueEqual(restored.redstoneMode(), drill.redstoneMode(), "Persisted redstone mode");
        h.succeed();
    }
}
