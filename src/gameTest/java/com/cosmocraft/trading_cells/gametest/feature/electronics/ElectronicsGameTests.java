package com.cosmocraft.trading_cells.gametest.feature.electronics;

import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineBlockEntity;
import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineMenu;
import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialRecipes;
import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMotion;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.RefineryMotion;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.LithographyMotion;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.AssemblerMotion;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.SynthesizerMotion;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineRedstoneMode;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import com.cosmocraft.trading_cells.platform.neoforge.registration.CreativeTabRegistration;
import com.cosmocraft.trading_cells.platform.neoforge.registration.ExperienceFluidRegistration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class ElectronicsGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private ElectronicsGameTests() {}

    public static List<GameTestCase> tests() {
        return List.of(
                new GameTestCase("electronics_creative_catalog", 40, ElectronicsGameTests::creative),
                new GameTestCase("electronics_recipe_catalog", 40, ElectronicsGameTests::recipeCatalog),
                new GameTestCase("electronics_model_rotations", 40, ElectronicsGameTests::modelRotations),
                new GameTestCase("electronics_menu_slot_cardinality", 40, ElectronicsGameTests::menuSlots),
                new GameTestCase("electronics_press_energy_and_persistence", 40, ElectronicsGameTests::press),
                new GameTestCase("electronics_press_motion", 100, ElectronicsGameTests::pressMotion),
                new GameTestCase("electronics_refinery_motion", 180, ElectronicsGameTests::refineryMotion),
                new GameTestCase("electronics_lithography_motion", 300, ElectronicsGameTests::lithographyMotion),
                new GameTestCase("electronics_assembler_motion", 180, ElectronicsGameTests::assemblerMotion),
                new GameTestCase("electronics_production_chain", 40, ElectronicsGameTests::chain),
                new GameTestCase("electronics_standard_all_recipes", 80, ElectronicsGameTests::standardProduction),
                new GameTestCase("electronics_synthesizer_motion", 150, ElectronicsGameTests::synthesizerMotion),
                new GameTestCase("electronics_synthesizer_experience_and_capacity", 40, ElectronicsGameTests::synthesizer));
    }

    private static void creative(GameTestHelper h) {
        CreativeModeTabs.tryRebuildTabContents(h.getLevel().enabledFeatures(), true, h.getLevel().registryAccess());
        var tab = CreativeTabRegistration.ELECTRONICS_TAB.get();
        h.assertTrue(tab.getIconItem().is(ElectronicsRegistrationAdapter.CIRCUIT_BOARD.get()), "Circuit board icon");
        var displayed = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
        var general = CreativeTabRegistration.ITEMS_TAB.get().getDisplayItems().stream().map(ItemStack::getItem).toList();
        List<Item> expected = new ArrayList<>(List.of(EnergyRegistrationAdapter.GENERATOR_ITEM.get(),
                EnergyRegistrationAdapter.STATION_ITEM.get(), EnergyRegistrationAdapter.CAPACITOR.get(),
                OilRegistration.DEPOSIT_ITEM.get(), OilRegistration.DRILL_ITEM.get(), OilRegistration.BUCKET.get(),
                OilRegistration.FRAME_ITEM.get(), OilRegistration.MOTOR_ITEM.get(),
                OilRegistration.ENERGY_PORT_ITEM.get(), OilRegistration.OUTPUT_PORT_ITEM.get()));
        ElectronicsRegistrationAdapter.machineItems().forEach(item -> expected.add(item.get()));
        ElectronicsRegistrationAdapter.components().forEach(item -> expected.add(item.get()));
        h.assertValueEqual(expected.size(), 51, "5 machines, 36 components and 10 energy/oil items");
        for (Item item : expected) {
            h.assertValueEqual(Collections.frequency(displayed, item), 1, "Each electronics item appears once");
            h.assertFalse(general.contains(item), "Electronics items are absent from the utilities tab");
        }
        for (IndustrialMachineKind kind : IndustrialMachineKind.values()) {
            h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                    Identifier.fromNamespaceAndPath("trading_cells", "electronics/" + kind.id()))).isPresent(),
                    "Bootstrap recipe loaded: " + kind.id());
        }
        h.succeed();
    }

    private static void recipeCatalog(GameTestHelper h) {
        int[] expectedCounts = {4, 2, 3, 21, 6};
        int[] expectedFE = {800, 4000, 16000, 12000, 102400};
        List<Item> outputs = new ArrayList<>();
        for (IndustrialMachineKind kind : IndustrialMachineKind.values()) {
            var recipes = IndustrialRecipes.recipes(kind);
            h.assertValueEqual(recipes.size(), expectedCounts[kind.ordinal()], "Recipe count for " + kind);
            h.assertValueEqual(kind.fePerTick() * kind.durationTicks(), expectedFE[kind.ordinal()], "Batch FE");
            Set<List<Item>> signatures = new HashSet<>();
            for (var recipe : recipes) {
                h.assertTrue(signatures.add(recipe.parts().stream().map(IndustrialRecipes.Part::item).toList()),
                        "No ambiguous positional recipe: " + recipe.id());
                h.assertFalse(outputs.contains(recipe.output()), "Unique industrial output");
                outputs.add(recipe.output());
                h.assertTrue(recipe.count() > 0 && recipe.parts().size() >= 1 && recipe.parts().size() <= 3,
                        "Real recipe has bounded inputs and a positive output");
                h.assertTrue(kind == IndustrialMachineKind.SYNTHESIZER ? recipe.experience() > 0
                        : recipe.experience() == 0, "Only quantum synthesis spends XP");
            }
        }
        h.assertValueEqual(outputs.size(), 36, "Every electronic component has one production recipe");
        for (var component : ElectronicsRegistrationAdapter.components()) {
            h.assertTrue(outputs.contains(component.get()), "Every registered component is obtainable");
        }
        // Prove that every component can be produced from vanilla inputs, even if
        // recipes within the same tier reference one another.
        Set<Item> reachable = new HashSet<>();
        int previous;
        do {
            previous = reachable.size();
            for (IndustrialMachineKind kind : IndustrialMachineKind.values()) {
                for (var recipe : IndustrialRecipes.recipes(kind)) {
                    if (recipe.parts().stream().allMatch(part ->
                            !outputs.contains(part.item()) || reachable.contains(part.item()))) {
                        reachable.add(recipe.output());
                    }
                }
            }
        } while (reachable.size() != previous);
        h.assertValueEqual(reachable.size(), 36, "All components reachable; no circular dependency");
        var allTag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(
                "trading_cells", "electronics/components"));
        int[] tierCounts = {0, 0, 0, 0};
        for (var component : ElectronicsRegistrationAdapter.components()) {
            var stack = new ItemStack(component.get());
            h.assertTrue(stack.is(allTag), "All components belong to the public standard");
            int memberships = 0;
            for (int tier = 0; tier < tierCounts.length; tier++) {
                var tag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(
                        "trading_cells", "electronics/tier_" + tier));
                if (stack.is(tag)) {
                    tierCounts[tier]++;
                    memberships++;
                }
            }
            h.assertValueEqual(memberships, 1, "Exactly one technology tier");
            var role = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(
                    "trading_cells", "electronics/" + component.getId().getPath()));
            h.assertTrue(stack.is(role), "Public per-component compatibility tag");
        }
        int[] expectedTiers = {6, 9, 15, 6};
        for (int i = 0; i < expectedTiers.length; i++) {
            h.assertValueEqual(tierCounts[i], expectedTiers[i], "Tier " + i);
        }
        h.succeed();
    }

    private static void menuSlots(GameTestHelper h) {
        int[] expected = {1, 1, 3, 3, 3};
        var player = h.makeMockServerPlayer(GameType.SURVIVAL);
        for (IndustrialMachineKind kind : IndustrialMachineKind.values()) {
            var machine = place(h, kind);
            var menu = (IndustrialMachineMenu) machine.createMenu(1, player.getInventory(), player);
            int inputs = expected[kind.ordinal()];
            int machineSlots = inputs + 1;
            h.assertValueEqual(menu.inputSlotCount(), inputs, "Exact input count");
            h.assertValueEqual(menu.slots.size(), 36 + machineSlots, "No hidden menu slots");
            h.assertValueEqual(machine.getContainerSize(), 4, "Persistent inventory unchanged");
            h.assertValueEqual(menu.getSlot(inputs).getContainerSlot(), 3, "Output keeps persistent slot 3");
            h.assertFalse(menu.getSlot(inputs).mayPlace(new ItemStack(Items.STONE)), "Output rejects insertion");
            h.assertValueEqual(menu.getType(), inputs == 1 ? ElectronicsRegistrationAdapter.COMPACT_MENU.get()
                    : ElectronicsRegistrationAdapter.MENU.get(), "Correct menu type before slot synchronization");
            var client = (IndustrialMachineMenu) menu.getType().create(1, player.getInventory());
            h.assertValueEqual(client.slots.size(), menu.slots.size(), "Client and server slot counts match before data sync");
            client.setData(4, kind.ordinal());
            h.assertValueEqual(client.kind(), kind, "Client receives machine identity");
            h.assertValueEqual(client.getSlot(inputs).getContainerSlot(), 3, "Client output mapping");
            var recipe = IndustrialRecipes.recipes(kind).getFirst();
            for (int i = 0; i < recipe.parts().size(); i++) {
                var part = recipe.parts().get(i);
                menu.getSlot(machineSlots).set(new ItemStack(part.item(), part.count()));
                h.assertTrue(client.getSlot(i).mayPlace(new ItemStack(part.item(), part.count())),
                        "Client accepts valid ingredient");
                h.assertFalse(menu.quickMoveStack(player, machineSlots).isEmpty(), "Shift-click inserts ingredient");
                h.assertValueEqual(machine.getItem(i).getCount(), part.count(), "Ingredient reaches correct input");
            }
            if (inputs == 1) {
                h.assertTrue(machine.getItem(1).isEmpty() && machine.getItem(2).isEmpty(),
                        "Unused stored slots remain empty");
            }
            machine.setItem(3, new ItemStack(recipe.output(), recipe.count()), true);
            h.assertFalse(menu.quickMoveStack(player, inputs).isEmpty(), "Shift-click extracts output");
            h.assertTrue(machine.getItem(3).isEmpty(), "Output extracted from correct persistent slot");
            player.getInventory().clearContent();
        }
        h.succeed();
    }

    private static void modelRotations(GameTestHelper h) {
        // Independent points inside recognizable parts and in the corresponding open bays.
        int[][] solid = {{7,8,7}, {7,5,7}, {7,10,7}, {8,12,8}, {7,7,7}};
        int[][] open = {{5,8,2}, {7,8,1}, {7,8,5}, {7,10,3}, {7,8,1}};
        List<VoxelShape> northShapes = new ArrayList<>();
        for (IndustrialMachineKind kind : IndustrialMachineKind.values()) {
            var block = ElectronicsRegistrationAdapter.block(kind).get();
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                var state = block.defaultBlockState().setValue(AbstractPortableMachineBlock.FACING, facing);
                var pos = h.absolutePos(POS);
                var selection = state.getShape(h.getLevel(), pos);
                h.assertTrue(state.canOcclude(), "Real model occlusion enabled");
                h.assertFalse(Shapes.joinIsNotEmpty(selection, state.getOcclusionShape(), BooleanOp.NOT_SAME),
                        "Occlusion agrees with selected geometry");
                h.assertFalse(Shapes.joinIsNotEmpty(state.getCollisionShape(h.getLevel(), pos),
                        Shapes.block(), BooleanOp.NOT_SAME), "Existing full-block collision is preserved");
                h.assertTrue(Shapes.joinIsNotEmpty(selection, rotatedVoxel(solid[kind.ordinal()], facing),
                        BooleanOp.AND), "Recognizable solid part in " + kind + " " + facing);
                h.assertFalse(Shapes.joinIsNotEmpty(selection, rotatedVoxel(open[kind.ordinal()], facing),
                        BooleanOp.AND), "Visible open bay in " + kind + " " + facing);
                if (facing == Direction.NORTH) {
                    for (var previous : northShapes) {
                        h.assertTrue(Shapes.joinIsNotEmpty(selection, previous, BooleanOp.NOT_SAME),
                                "Machines have distinct silhouettes");
                    }
                    northShapes.add(selection);
                }
            }
        }
        h.succeed();
    }

    private static VoxelShape rotatedVoxel(int[] point, Direction facing) {
        int x = point[0];
        int y = point[1];
        int z = point[2];
        return switch (facing) {
            case EAST -> Block.box(15 - z, y, x, 16 - z, y + 1, x + 1);
            case SOUTH -> Block.box(15 - x, y, 15 - z, 16 - x, y + 1, 16 - z);
            case WEST -> Block.box(z, y, 15 - x, z + 1, y + 1, 16 - x);
            default -> Block.box(x, y, z, x + 1, y + 1, z + 1);
        };
    }

    private static IndustrialMachineBlockEntity place(GameTestHelper h, IndustrialMachineKind kind) {
        h.setBlock(POS, ElectronicsRegistrationAdapter.block(kind).get());
        return h.getBlockEntity(POS, IndustrialMachineBlockEntity.class);
    }

    private static void charge(GameTestHelper h, IndustrialMachineBlockEntity machine, int amount) {
        var receiver = machine.energyHandler();
        try (var tx = Transaction.openRoot()) {
            int remaining = amount;
            while (remaining > 0) {
                int moved = receiver.insert(Math.min(1024, remaining), tx);
                h.assertTrue(moved > 0, "Energy insertion must make progress");
                remaining -= moved;
            }
            tx.commit();
        }
    }

    private static void pressMotion(GameTestHelper h) {
        var clock = IndustrialMotion.REST.reconcile(IndustrialMotion.Mode.RUNNING, 100, 0, 40);
        h.assertValueEqual(clock.extension(100, 0), 0.0F, "Cycle starts retracted");
        h.assertValueEqual(clock.extension(116, 0), 3.0F, "Full stroke at pressure dwell");
        h.assertValueEqual(clock.extension(140, 0), 0.0F, "Cycle returns to rest");
        h.assertTrue(clock.reconcile(IndustrialMotion.Mode.RUNNING, 141, 1, 40) == clock, "Continuous cycles retain the same anchor");
        h.assertTrue(clock.reconcile(IndustrialMotion.Mode.RUNNING, 145, 1, 40) != clock, "Discontinuous phase reanchors");
        h.assertValueEqual(clock.reconcile(IndustrialMotion.Mode.PAUSED, 120, 20, 40).extension(120, 0), 0.0F, "Inactive retracts");
        for (int t = 0; t < 40; t++) {
            float extension = clock.extension(100 + t, 0.5F);
            h.assertTrue(extension >= 0 && extension <= 3, "Stroke stays inside chamber");
        }
        var machine = place(h, IndustrialMachineKind.PRESS);
        charge(h, machine, 800);
        machine.setItem(0, new ItemStack(Items.COPPER_INGOT));
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Paid processing starts motion"))
                .thenExecute(() -> {
                    var tag = machine.getUpdateTag(h.getLevel().registryAccess());
                    var mirror = new IndustrialMachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
                    mirror.setLevel(h.getLevel());
                    mirror.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING,
                            h.getLevel().registryAccess(), tag));
                    h.assertValueEqual(mirror.motion(), machine.motion(), "Late observer receives motion anchor");
                    var saved = machine.saveWithFullMetadata(h.getLevel().registryAccess());
                    h.assertFalse(saved.contains("PressMotionRunning") || saved.contains("PressMotionStart"),
                            "Visual data is not persisted");
                    machine.setRedstoneMode(MachineRedstoneMode.LOW_SIGNAL_PAUSES);
                })
                .thenWaitUntil(() -> h.assertFalse(machine.motion().running(), "Redstone pause stops motion"))
                .thenExecute(() -> machine.setRedstoneMode(MachineRedstoneMode.IGNORE))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Processing resumes motion"))
                .thenExecute(() -> machine.setItem(3, new ItemStack(Items.STONE, 64), true))
                .thenWaitUntil(() -> h.assertFalse(machine.motion().running(), "Blocked output stops motion"))
                .thenExecute(() -> machine.removeItem(3, 64))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Unblocked output resumes motion"))
                .thenWaitUntil(() -> h.assertTrue(machine.getItem(3).is(ElectronicsRegistrationAdapter.COPPER_PLATE.get()),
                        "Processing completes normally"))
                .thenWaitUntil(() -> h.assertFalse(machine.motion().running(), "Completed batch returns to rest"))
                .thenExecute(() -> h.assertValueEqual(machine.storedFE(), 0, "Animation consumes no additional FE"))
                .thenSucceed();
    }

    private static void refineryMotion(GameTestHelper h) {
        var clock = IndustrialMotion.REST.reconcile(IndustrialMotion.Mode.RUNNING, 100, 0, 100);
        h.assertValueEqual(clock.refineryPhase(100, 0), 0.0F, "Extractor starts at rest");
        h.assertValueEqual(RefineryMotion.seedY(0), 10.0F, "Seed retracted");
        h.assertValueEqual(RefineryMotion.seedY(0.25F), 6.0F, "Seed contacts molten silicon");
        h.assertValueEqual(RefineryMotion.crystalHeight(0.25F), 0.0F, "Growth begins at contact");
        h.assertValueEqual(RefineryMotion.crystalHeight(0.70F), 4.5F, "Full ingot has grown");
        h.assertValueEqual(RefineryMotion.rotationDegrees(0.70F), 180.0F, "Half controlled turn");
        h.assertValueEqual(RefineryMotion.crystalHeight(0.95F), 0.0F, "Ingot transferred behind roof");
        h.assertValueEqual(RefineryMotion.seedY(1), 10.0F, "Cycle returns to rest");
        h.assertValueEqual(RefineryMotion.heat(0), 0.0F, "Idle crucible is not hot");
        h.assertValueEqual(RefineryMotion.heat(0.30F), 1.0F, "Crystallization is hot");
        h.assertValueEqual(RefineryMotion.heat(0.85F), 0.0F, "Transfer cools crucible");
        h.assertValueEqual(RefineryMotion.meltY(0), 6.0F, "Full crucible at rest");
        h.assertValueEqual(RefineryMotion.meltY(0.70F), 5.5F, "Silicon level drops as crystal grows");
        h.assertValueEqual(RefineryMotion.meltY(1), 6.0F, "Crucible returns to rest level");
        h.assertValueEqual(RefineryMotion.crystalHeight(0.85F), 4.5F, "Full ingot remains visible during cooling");
        h.assertValueEqual(RefineryMotion.crystalCooling(0.70F), 0.0F, "Cooling starts after growth");
        h.assertValueEqual(RefineryMotion.crystalCooling(0.85F), 1.0F, "Cooling complete before transfer");
        float lastVisibleSeed = RefineryMotion.seedY(0);
        float lastHeight = 0;
        float lastMelt = 6;
        for (int step = 0; step <= 1000; step++) {
            float phase = step / 1000.0F;
            float bottom = RefineryMotion.crystalBottom(phase);
            float height = RefineryMotion.crystalHeight(phase);
            float visibleSeed = Math.min(12, RefineryMotion.seedY(phase));
            float melt = RefineryMotion.meltY(phase);
            h.assertTrue(Math.abs(visibleSeed - lastVisibleSeed) < 0.11F, "No visible seed teleport");
            h.assertTrue(Math.abs(height - lastHeight) < 0.11F, "No visible crystal teleport");
            h.assertTrue(Math.abs(melt - lastMelt) < 0.03F, "Continuous melt level");
            h.assertTrue(melt >= 5.5F && melt <= 6, "Melt stays in crucible");
            lastVisibleSeed = visibleSeed;
            lastHeight = height;
            lastMelt = melt;
            h.assertTrue(height >= 0 && height <= 4.5001F, "Crystal growth bounded");
            h.assertTrue(bottom >= 5.5F && bottom + height <= 12.0001F, "Crystal stays in chamber");
            if (height > 0) {
                h.assertTrue(Math.abs(bottom + height - Math.min(12, RefineryMotion.seedY(phase))) < 0.001F,
                        "Crystal remains attached until hidden by roof");
            }
        }
        var stopped = clock.reconcile(IndustrialMotion.Mode.PAUSED, 150, 50, 100);
        h.assertValueEqual(stopped.refineryPhase(99999, 0.7F), 0.5F, "Paused extraction holds phase");
        h.assertTrue(stopped.reconcile(IndustrialMotion.Mode.PAUSED, 99999, 50, 100) == stopped,
                "No updates during steady pause");
        var resumed = stopped.reconcile(IndustrialMotion.Mode.RUNNING, 100000, 50, 100);
        h.assertValueEqual(resumed.refineryPhase(100000, 0), 0.5F, "Resumes at same phase");
        h.assertTrue(resumed.reconcile(IndustrialMotion.Mode.RUNNING, 100100, 50, 100) == resumed,
                "Continuous batches do not send periodic updates");

        var machine = place(h, IndustrialMachineKind.REFINERY);
        machine.setItem(0, new ItemStack(Items.QUARTZ, 2));
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.UNPOWERED,
                        "Insufficient energy stops extraction"))
                .thenExecute(() -> charge(h, machine, 4000))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Refining starts extraction"))
                .thenIdle(10)
                .thenExecute(() -> {
                    var tag = machine.getUpdateTag(h.getLevel().registryAccess());
                    var mirror = new IndustrialMachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
                    mirror.setLevel(h.getLevel());
                    mirror.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING,
                            h.getLevel().registryAccess(), tag));
                    h.assertValueEqual(mirror.motion(), machine.motion(), "Late observer receives phase");
                    var save = machine.saveWithFullMetadata(h.getLevel().registryAccess());
                    h.assertFalse(save.contains("IndustrialMotionMode") || save.contains("IndustrialMotionProgress"),
                            "Visual state is not persistent");
                    machine.setRedstoneMode(MachineRedstoneMode.LOW_SIGNAL_PAUSES);
                })
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.PAUSED,
                        "Redstone pause is explicit"))
                .thenExecute(() -> h.assertValueEqual(machine.motion().stoppedProgress(), machine.progress(),
                        "Pause preserves authoritative progress"))
                .thenIdle(3)
                .thenExecute(() -> machine.setRedstoneMode(MachineRedstoneMode.IGNORE))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Refining resumes"))
                .thenExecute(() -> machine.setItem(3, new ItemStack(Items.STONE, 64), true))
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.BLOCKED,
                        "Output blocked state"))
                .thenExecute(() -> machine.removeItem(3, 64))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Clearing output resumes"))
                .thenWaitUntil(() -> h.assertTrue(machine.getItem(3).is(ElectronicsRegistrationAdapter.SILICON_WAFER.get()),
                        "Refining completes"))
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.IDLE,
                        "Finished extractor returns to rest"))
                .thenExecute(() -> {
                    h.assertValueEqual(machine.storedFE(), 0, "No animation energy cost");
                    h.assertValueEqual(machine.getItem(3).getCount(), 2, "Original output unchanged");
                })
                .thenSucceed();
    }

    private static void lithographyMotion(GameTestHelper h) {
        var clock = IndustrialMotion.REST.reconcile(IndustrialMotion.Mode.RUNNING, 100, 0, 200);
        h.assertValueEqual(clock.lithographyPhase(100, 0), 0.0F, "Starts in rest");
        h.assertValueEqual(LithographyMotion.exposure(0.1F), 0.0F, "No exposure while aligning");
        h.assertValueEqual(LithographyMotion.exposure(0.45F), 1.0F, "Exposure at full intensity");
        h.assertValueEqual(LithographyMotion.exposure(0.70F), 0.0F, "Beam ends before development");
        h.assertValueEqual(LithographyMotion.patternStage(0.2F), 0, "Raw before exposure");
        h.assertValueEqual(LithographyMotion.patternStage(0.35F), 1, "First region");
        h.assertValueEqual(LithographyMotion.patternStage(0.5F), 2, "Second region");
        h.assertValueEqual(LithographyMotion.patternStage(0.6F), 3, "Third region");
        h.assertValueEqual(LithographyMotion.patternStage(0.85F), 4, "Complete circuit visible");
        h.assertValueEqual(LithographyMotion.patternStage(0.94F), 0, "Hidden wafer exchange");
        h.assertValueEqual(LithographyMotion.waferLift(0.94F), -0.5F, "Swap is occluded");
        h.assertValueEqual(LithographyMotion.patternStage(1), 0, "Returns to raw display");
        float lift = 0;
        int previousPattern = 0;
        float x = 0, z = 0, beam = 0;
        for (int i = 0; i <= 1000; i++) {
            float phase = i / 1000F;
            float nx = LithographyMotion.stageX(phase), nz = LithographyMotion.stageZ(phase);
            float intensity = LithographyMotion.exposure(phase);
            h.assertTrue(Math.abs(nx) <= 1 && Math.abs(nz) <= 1, "Stage inside clearance");
            h.assertTrue(Math.abs(nx-x) < 0.03F && Math.abs(nz-z) < 0.03F, "Continuous platform");
            h.assertTrue(intensity >= 0 && intensity <= 1 && Math.abs(intensity-beam) < 0.05F, "Continuous light");
            float nextLift = LithographyMotion.waferLift(phase);
            int pattern = LithographyMotion.patternStage(phase);
            h.assertTrue(nextLift >= -0.5F && nextLift <= 0
                    && Math.abs(nextLift - lift) < 0.02F, "Continuous exchange");
            if (pattern < previousPattern) {
                h.assertValueEqual(nextLift, -0.5F, "Never reset visible pattern");
            }
            if (nextLift < 0) {
                h.assertTrue(nx == 0 && nz == 0 && intensity == 0, "Exchange centered and unlit");
            }
            lift=nextLift; previousPattern=pattern;
            x=nx; z=nz; beam=intensity;
        }
        h.assertTrue(x == 0 && z == 0 && beam == 0, "Cycle returns to rest");
        var paused = clock.reconcile(IndustrialMotion.Mode.PAUSED, 180, 80, 200);
        h.assertValueEqual(paused.lithographyPhase(9999, 0.5F), 0.4F, "Frozen exposure phase");
        var resumed = paused.reconcile(IndustrialMotion.Mode.RUNNING, 10000, 80, 200);
        h.assertValueEqual(resumed.lithographyPhase(10000, 0), 0.4F, "Same phase after resume");
        var machine = place(h, IndustrialMachineKind.LITHOGRAPHY);
        machine.setItem(0, new ItemStack(ElectronicsRegistrationAdapter.SILICON_WAFER.get()));
        machine.setItem(1, new ItemStack(ElectronicsRegistrationAdapter.GOLD_PLATE.get()));
        machine.setItem(2, new ItemStack(Items.REDSTONE, 2));
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.UNPOWERED,
                        "Unpowered lithography"))
                .thenExecute(() -> charge(h, machine, 16000))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Lithography starts"))
                .thenIdle(45)
                .thenExecute(() -> {
                    var mirror = new IndustrialMachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
                    mirror.setLevel(h.getLevel());
                    mirror.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING,
                            h.getLevel().registryAccess(), machine.getUpdateTag(h.getLevel().registryAccess())));
                    h.assertValueEqual(mirror.motion(), machine.motion(), "Late observer phase");
                    machine.setRedstoneMode(MachineRedstoneMode.LOW_SIGNAL_PAUSES);
                })
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.PAUSED,
                        "Pause stops optical exposure"))
                .thenExecute(() -> h.assertValueEqual(machine.motion().stoppedProgress(), machine.progress(), "Progress preserved"))
                .thenIdle(3)
                .thenExecute(() -> machine.setRedstoneMode(MachineRedstoneMode.IGNORE))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Resume exposure"))
                .thenExecute(() -> machine.setItem(3, new ItemStack(Items.STONE, 64), true))
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.BLOCKED, "Blocked output"))
                .thenExecute(() -> machine.removeItem(3,64))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Unblocked exposure"))
                .thenWaitUntil(() -> h.assertTrue(machine.getItem(3).is(ElectronicsRegistrationAdapter.LOGIC_MICROCHIP.get()), "Microchips produced"))
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.IDLE, "Returns to rest"))
                .thenExecute(() -> {
                    h.assertValueEqual(machine.storedFE(), 0, "Original energy budget");
                    h.assertValueEqual(machine.getItem(3).getCount(), 2, "Original output");
                })
                .thenSucceed();
    }

    private static void assemblerMotion(GameTestHelper h) {
        h.assertValueEqual(AssemblerMotion.headX(0),8.0F,"Centered head");
        h.assertValueEqual(AssemblerMotion.headX(.15F),4.5F,"Left pickup");
        h.assertValueEqual(AssemblerMotion.headX(.39F),6.5F,"Left placement");
        h.assertValueEqual(AssemblerMotion.headX(.61F),11.5F,"Right pickup");
        h.assertValueEqual(AssemblerMotion.headX(.82F),9.5F,"Right placement");
        for (float t : new float[]{.15F,.39F,.61F,.82F}) {
            h.assertValueEqual(AssemblerMotion.extension(t),1.0F,"Nozzle contacts component");
        }
        float previousX=8, previousExtension=0, previousLift=0;
        for (int i=0;i<=1000;i++) {
            float t=i/1000F;
            float x=AssemblerMotion.headX(t), e=AssemblerMotion.extension(t), lift=AssemblerMotion.boardLift(t);
            h.assertTrue(x>=4.5F && x<=11.5F && e>=0 && e<=1,"Head within chamber");
            h.assertTrue(Math.abs(x-previousX)<.12F && Math.abs(e-previousExtension)<.04F
                    && Math.abs(lift-previousLift)<.11F,"Continuous motion");
            if (Math.abs(x-previousX)>.001F) {
                h.assertTrue(e==0 && previousExtension==0,"Retracted during lateral travel");
            }
            if (t<.96F) {
                int count=(AssemblerMotion.leftFeed(t)?1:0)+(AssemblerMotion.rightFeed(t)?1:0)
                        +(AssemblerMotion.carrying(t)?1:0)+(AssemblerMotion.leftPlaced(t)?1:0)
                        +(AssemblerMotion.rightPlaced(t)?1:0);
                h.assertValueEqual(count,2,"No duplicated or missing sample components");
            }
            previousX=x; previousExtension=e; previousLift=lift;
        }
        h.assertValueEqual(AssemblerMotion.heat(.42F),1.0F,"First placement solder pulse");
        h.assertValueEqual(AssemblerMotion.heat(.87F),1.0F,"Second placement solder pulse");
        h.assertValueEqual(AssemblerMotion.heat(.5F),0.0F,"No heat during transfer");
        h.assertValueEqual(AssemblerMotion.heat(0),0.0F,"No heat at rest");
        h.assertValueEqual(AssemblerMotion.feedOffset(.95F),0.0F,"No premature refill");
        h.assertValueEqual(AssemblerMotion.feedOffset(.96F),4.0F,"New component begins behind reel");
        float previousFeed=4;
        for (int i=960;i<=1000;i++) {
            float feed=AssemblerMotion.feedOffset(i/1000F);
            h.assertTrue(feed>=0 && feed<=previousFeed && previousFeed-feed<.16F,"Continuous feeder advance");
            previousFeed=feed;
        }
        h.assertValueEqual(AssemblerMotion.feedOffset(1),0.0F,"New component at pickup position");
        h.assertValueEqual(AssemblerMotion.boardLift(.96F),-2.0F,"Exchange hidden in fixture");
        h.assertValueEqual(AssemblerMotion.boardLift(1),0.0F,"New board at rest");
        var machine=place(h,IndustrialMachineKind.ASSEMBLER);
        machine.setItem(0,new ItemStack(ElectronicsRegistrationAdapter.COPPER_PLATE.get()));
        machine.setItem(1,new ItemStack(ElectronicsRegistrationAdapter.SILICON_WAFER.get()));
        machine.setItem(2,new ItemStack(Items.REDSTONE));
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(),IndustrialMotion.Mode.UNPOWERED,"No energy"))
                .thenExecute(() -> charge(h,machine,12000))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(),"Assembly starts"))
                .thenIdle(20)
                .thenExecute(() -> {
                    var mirror=new IndustrialMachineBlockEntity(machine.getBlockPos(),machine.getBlockState());
                    mirror.setLevel(h.getLevel());
                    mirror.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING,
                            h.getLevel().registryAccess(),machine.getUpdateTag(h.getLevel().registryAccess())));
                    h.assertValueEqual(mirror.motion(),machine.motion(),"Late observer phase");
                    machine.setRedstoneMode(MachineRedstoneMode.LOW_SIGNAL_PAUSES);
                })
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(),IndustrialMotion.Mode.PAUSED,"Pause"))
                .thenExecute(() -> h.assertValueEqual(machine.motion().stoppedProgress(),machine.progress(),"Frozen progress"))
                .thenIdle(3)
                .thenExecute(() -> machine.setRedstoneMode(MachineRedstoneMode.IGNORE))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(),"Resume"))
                .thenExecute(() -> machine.setItem(3,new ItemStack(Items.STONE,64),true))
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(),IndustrialMotion.Mode.BLOCKED,"Blocked"))
                .thenExecute(() -> machine.removeItem(3,64))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(),"Unblocked"))
                .thenWaitUntil(() -> h.assertTrue(machine.getItem(3).is(ElectronicsRegistrationAdapter.CIRCUIT_BOARD.get()),"Original recipe"))
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(),IndustrialMotion.Mode.IDLE,"Rest"))
                .thenExecute(() -> {
                    h.assertValueEqual(machine.storedFE(),0,"Original energy budget");
                    h.assertValueEqual(machine.getItem(3).getCount(),2,"Original output count");
                })
                .thenSucceed();
    }

    private static void press(GameTestHelper h) {
        var machine = place(h, IndustrialMachineKind.PRESS);
        var energy = h.getLevel().getCapability(Capabilities.Energy.BLOCK, machine.getBlockPos(), Direction.NORTH);
        var items = h.getLevel().getCapability(Capabilities.Item.BLOCK, machine.getBlockPos(), Direction.UP);
        h.assertTrue(energy != null && items != null, "Native item and FE capabilities");
        h.assertTrue(h.getLevel().getCapability(Capabilities.Fluid.BLOCK, machine.getBlockPos(), Direction.UP) == null,
                "Ordinary electronics machinery does not expose XP");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(energy.insert(800, tx), 800, "FE can be offered");
            h.assertValueEqual(items.insert(0, ItemResource.of(new ItemStack(Items.COPPER_INGOT)), 1, tx),
                    1, "Copper can be inserted");
        }
        h.assertValueEqual(machine.storedFE(), 0, "Aborted FE insertion rolls back");
        h.assertTrue(machine.getItem(0).isEmpty(), "Aborted item insertion rolls back");
        charge(h, machine, 800);
        machine.processTick();
        h.assertValueEqual(machine.storedFE(), 800, "Idle machine consumes no FE");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(items.insert(0, ItemResource.of(new ItemStack(Items.COPPER_INGOT)), 1, tx),
                    1, "Committed item insertion");
            h.assertValueEqual(energy.extract(100, tx), 0, "Input-only FE");
            tx.commit();
        }
        for (int i = 0; i < 10; i++) { machine.processTick(); }
        h.assertValueEqual(machine.progress(), 10, "Ten paid ticks");
        h.assertValueEqual(machine.storedFE(), 600, "Exact FE debit");
        var saved = machine.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored = new IndustrialMachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
        restored.setLevel(h.getLevel());
        restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                h.getLevel().registryAccess(), saved));
        h.assertValueEqual(restored.progress(), 10, "Progress survives reload");
        h.assertValueEqual(restored.storedFE(), 600, "FE survives reload");
        for (int i = 0; i < 30; i++) { restored.processTick(); }
        h.assertValueEqual(restored.storedFE(), 0, "Exactly 800 FE per completed batch");
        h.assertTrue(restored.getItem(0).isEmpty(), "One ingot consumed");
        h.assertTrue(restored.getItem(3).is(ElectronicsRegistrationAdapter.COPPER_PLATE.get()), "Correct product");
        h.assertValueEqual(restored.getItem(3).getCount(), 2, "Two plates produced once");
        restored.processTick();
        h.assertValueEqual(restored.getItem(3).getCount(), 2, "No free duplicate");
        h.succeed();
    }

    private static ItemStack run(GameTestHelper h, IndustrialMachineKind kind, ItemStack... inputs) {
        var machine = place(h, kind);
        for (int i = 0; i < inputs.length; i++) {
            h.assertTrue(machine.canPlaceItem(i, inputs[i]), "Recipe slot accepts ingredient");
            machine.setItem(i, inputs[i]);
        }
        for (int i = 0; i < kind.durationTicks(); i++) {
            charge(h, machine, kind.fePerTick());
            machine.processTick();
        }
        h.assertTrue(machine.getItem(0).isEmpty(), "Recipe inputs consumed");
        h.assertValueEqual(machine.storedFE(), 0, "No free energy");
        var output = machine.removeItem(3, 64);
        h.assertFalse(output.isEmpty(), "Recipe yields item");
        return output;
    }

    private static void chain(GameTestHelper h) {
        var copper = run(h, IndustrialMachineKind.PRESS, new ItemStack(Items.COPPER_INGOT));
        var gold = run(h, IndustrialMachineKind.PRESS, new ItemStack(Items.GOLD_INGOT));
        var wafer = run(h, IndustrialMachineKind.REFINERY, new ItemStack(Items.QUARTZ, 2));
        var chips = run(h, IndustrialMachineKind.LITHOGRAPHY, wafer.copyWithCount(1),
                gold.copyWithCount(1), new ItemStack(Items.REDSTONE, 2));
        h.assertTrue(chips.is(ElectronicsRegistrationAdapter.LOGIC_MICROCHIP.get()), "Lithography makes chips");
        var board = run(h, IndustrialMachineKind.ASSEMBLER, copper.copyWithCount(1),
                wafer.copyWithCount(1), new ItemStack(Items.REDSTONE));
        h.assertTrue(board.is(ElectronicsRegistrationAdapter.CIRCUIT_BOARD.get()), "Assembler makes PCB");
        var capacitor = run(h, IndustrialMachineKind.ASSEMBLER, copper.copyWithCount(1),
                new ItemStack(Items.QUARTZ), new ItemStack(Items.REDSTONE));
        var cpu = run(h, IndustrialMachineKind.ASSEMBLER, board.copyWithCount(1), chips, capacitor.copyWithCount(1));
        h.assertTrue(cpu.is(ElectronicsRegistrationAdapter.PROCESSING_UNIT.get()), "Processor produced");
        h.assertValueEqual(cpu.getCount(), 1, "One CPU per batch");
        h.succeed();
    }

    private static void synthesizerMotion(GameTestHelper h) {
        h.assertValueEqual(SynthesizerMotion.lift(0), 0.0F, "Rest");
        h.assertValueEqual(SynthesizerMotion.lift(.5F), 1.5F, "Suspended");
        h.assertValueEqual(SynthesizerMotion.lift(.90F), 1.5F, "Held through consolidation");
        h.assertTrue(SynthesizerMotion.lift(.95F) > 0, "Still landing");
        h.assertValueEqual(SynthesizerMotion.lift(1), 0.0F, "Landed at completion");
        h.assertValueEqual(SynthesizerMotion.rotationDegrees(.25F), 0.0F, "Lift only");
        h.assertValueEqual(SynthesizerMotion.rotationDegrees(.90F), 720.0F, "Rotation stops before landing");
        h.assertValueEqual(SynthesizerMotion.rotationDegrees(1), 720.0F, "Exact whole turns");
        h.assertValueEqual(SynthesizerMotion.field(0), 0.0F, "Field off at rest");
        h.assertTrue(SynthesizerMotion.field(.25F) > SynthesizerMotion.field(.10F), "Progressive charging during lift");
        h.assertTrue(SynthesizerMotion.field(.67F) > SynthesizerMotion.field(.47F), "Increasing processing pulses");
        h.assertTrue(SynthesizerMotion.field(.47F) - SynthesizerMotion.field(.55F) > .30F, "Distinct processing pulse");
        h.assertTrue(SynthesizerMotion.field(.47F) > SynthesizerMotion.field(.55F), "Processing pulse");
        h.assertTrue(SynthesizerMotion.field(.86F) > SynthesizerMotion.field(.67F), "Completion pulse");
        h.assertValueEqual(SynthesizerMotion.field(1), 0.0F, "Discharged");
        h.assertFalse(SynthesizerMotion.beamVisible(SynthesizerMotion.field(0)), "No beam at rest");
        h.assertTrue(SynthesizerMotion.beamVisible(SynthesizerMotion.field(.25F)), "Beam during lift");
        h.assertTrue(SynthesizerMotion.beamVisible(SynthesizerMotion.field(.5F)), "Sustained beam");
        h.assertFalse(SynthesizerMotion.dischargeVisible(SynthesizerMotion.field(.47F)), "No early arcs");
        h.assertFalse(SynthesizerMotion.dischargeVisible(SynthesizerMotion.field(.67F)), "No second-pulse arcs");
        h.assertTrue(SynthesizerMotion.dischargeVisible(SynthesizerMotion.field(.86F)), "Final arcs");
        h.assertFalse(SynthesizerMotion.beamVisible(SynthesizerMotion.field(1)), "No beam at completion");
        int dischargeSamples = 0;
        float previousLift = 0, previousRotation = 0, previousField = 0;
        for (int i = 0; i <= 1000; i++) {
            float phase = i / 1000F;
            float lift = SynthesizerMotion.lift(phase);
            float angle = SynthesizerMotion.rotationDegrees(phase);
            float field = SynthesizerMotion.field(phase);
            h.assertTrue(lift >= 0 && lift <= 1.5F && field >= 0 && field <= 1,
                    "Core within swept envelope and field within tint range");
            h.assertTrue(Math.abs(lift - previousLift) < .024F && angle >= previousRotation
                    && angle - previousRotation < 1.7F && Math.abs(field - previousField) < .02F,
                    "Continuous motion");
            h.assertTrue(angle == previousRotation || lift == 1.5F, "Rotate only while suspended");
            if (SynthesizerMotion.dischargeVisible(field)) {
                h.assertTrue(phase > .78F && phase < .90F && lift == 1.5F
                        && SynthesizerMotion.beamVisible(field), "Arcs only in final suspended pulse");
                dischargeSamples++;
            }
            previousLift = lift;
            previousRotation = angle;
            previousField = field;
        }
        h.assertTrue(dischargeSamples > 0 && dischargeSamples < 80, "Brief final discharge");
        var machine = place(h, IndustrialMachineKind.SYNTHESIZER);
        var recipe = IndustrialRecipes.recipes(IndustrialMachineKind.SYNTHESIZER).getFirst();
        for (int i = 0; i < recipe.parts().size(); i++) {
            var part = recipe.parts().get(i);
            machine.setItem(i, new ItemStack(part.item(), part.count()));
        }
        charge(h, machine, 16000);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.BLOCKED,
                        "Missing XP blocks animation"))
                .thenExecute(() -> {
                    var xp = h.getLevel().getCapability(Capabilities.Fluid.BLOCK, machine.getBlockPos(), Direction.NORTH);
                    h.assertTrue(xp != null, "XP input");
                    try (var tx = Transaction.openRoot()) {
                        h.assertValueEqual(xp.insert(0, FluidResource.of(ExperienceFluidRegistration.SOURCE.get()),
                                recipe.experience(), tx), recipe.experience(), "Supply XP");
                        tx.commit();
                    }
                })
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Synthesis starts"))
                .thenIdle(20)
                .thenExecute(() -> {
                    var mirror = new IndustrialMachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
                    mirror.setLevel(h.getLevel());
                    mirror.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING,
                            h.getLevel().registryAccess(), machine.getUpdateTag(h.getLevel().registryAccess())));
                    h.assertValueEqual(mirror.motion(), machine.motion(), "Late observer");
                    machine.setRedstoneMode(MachineRedstoneMode.LOW_SIGNAL_PAUSES);
                })
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.PAUSED, "Pause"))
                .thenExecute(() -> {
                    float phase = machine.motion().synthesizerPhase(h.getLevel().getGameTime(), 0);
                    h.assertValueEqual(phase, machine.progress() / 400F, "Authoritative phase");
                    h.assertValueEqual(machine.motion().synthesizerPhase(h.getLevel().getGameTime() + 20, .5F),
                            phase, "Frozen phase");
                    machine.setRedstoneMode(MachineRedstoneMode.IGNORE);
                })
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Resume"))
                .thenExecute(() -> machine.setItem(3, new ItemStack(Items.STONE, 64), true))
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.BLOCKED, "Blocked"))
                .thenExecute(() -> machine.removeItem(3, 64))
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Unblocked"))
                .thenWaitUntil(() -> h.assertValueEqual(machine.motion().mode(), IndustrialMotion.Mode.UNPOWERED, "No FE"))
                .thenExecute(() -> {
                    h.assertValueEqual(machine.storedExperience(), recipe.experience(), "XP preserved before completion");
                    charge(h, machine, 1024);
                })
                .thenWaitUntil(() -> h.assertTrue(machine.motion().running(), "Recharged"))
                .thenSucceed();
    }

    /** Exercise every actual machine recipe, including exact costs and no duplicate output. */
    private static void standardProduction(GameTestHelper h) {
        for (IndustrialMachineKind kind : IndustrialMachineKind.values()) {
            for (var recipe : IndustrialRecipes.recipes(kind)) {
                h.setBlock(POS, Blocks.AIR);
                var machine = place(h, kind);
                for (int slot = 0; slot < recipe.parts().size(); slot++) {
                    var part = recipe.parts().get(slot);
                    var input = new ItemStack(part.item(), part.count());
                    h.assertTrue(machine.canPlaceItem(slot, input), "Accepted ingredient: " + recipe.id());
                    machine.setItem(slot, input);
                }
                if (recipe.experience() > 0) {
                    var xp = h.getLevel().getCapability(Capabilities.Fluid.BLOCK,
                            machine.getBlockPos(), Direction.NORTH);
                    h.assertTrue(xp != null, "XP input available");
                    try (var tx = Transaction.openRoot()) {
                        h.assertValueEqual(xp.insert(0, FluidResource.of(ExperienceFluidRegistration.SOURCE.get()),
                                recipe.experience(), tx), recipe.experience(), "XP supplied: " + recipe.id());
                        tx.commit();
                    }
                }
                machine.processTick();
                h.assertValueEqual(machine.progress(), 0, "Unpowered machine cannot advance");
                machine.setItem(3, new ItemStack(recipe.output(), 64), true);
                charge(h, machine, kind.fePerTick());
                machine.processTick();
                h.assertValueEqual(machine.storedFE(), kind.fePerTick(), "Blocked output preserves FE");
                h.assertValueEqual(machine.storedExperience(), recipe.experience(), "Blocked output preserves XP");
                machine.removeItem(3, 64);
                machine.processTick();
                for (int tick = 1; tick < kind.durationTicks(); tick++) {
                    charge(h, machine, kind.fePerTick());
                    machine.processTick();
                }
                var output = machine.getItem(3);
                h.assertTrue(output.is(recipe.output()), "Correct output: " + recipe.id());
                h.assertValueEqual(output.getCount(), recipe.count(), "Exact batch quantity: " + recipe.id());
                h.assertValueEqual(machine.storedFE(), 0, "Exact FE consumed");
                h.assertValueEqual(machine.storedExperience(), 0, "Exact XP consumed");
                for (int slot = 0; slot < 3; slot++) {
                    h.assertTrue(machine.getItem(slot).isEmpty(), "All inputs consumed exactly");
                }
                machine.processTick();
                h.assertValueEqual(machine.getItem(3).getCount(), recipe.count(), "No duplicate production");
                machine.removeItem(3, 64);
            }
        }
        h.succeed();
    }

    private static void synthesizer(GameTestHelper h) {
        var machine = place(h, IndustrialMachineKind.SYNTHESIZER);
        var xp = h.getLevel().getCapability(Capabilities.Fluid.BLOCK, machine.getBlockPos(), Direction.NORTH);
        h.assertTrue(xp != null, "Synthesizer exposes XP fluid input");
        machine.setItem(0, new ItemStack(ElectronicsRegistrationAdapter.QUANTUM_COPROCESSOR.get()));
        machine.setItem(1, new ItemStack(ElectronicsRegistrationAdapter.CONTAINMENT_MATRIX.get()));
        machine.setItem(2, new ItemStack(ElectronicsRegistrationAdapter.MEMORY_MODULE.get()));
        charge(h, machine, 256);
        machine.processTick();
        h.assertValueEqual(machine.storedFE(), 256, "Missing XP blocks FE debit");
        var resource = FluidResource.of(ExperienceFluidRegistration.SOURCE.get());
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(xp.insert(0, resource, 3000, tx), 3000, "XP insert");
        }
        h.assertValueEqual(machine.storedExperience(), 0, "Aborted XP insert");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(xp.insert(0, resource, 3000, tx), 3000, "Committed XP");
            h.assertValueEqual(xp.extract(0, resource, 1, tx), 0, "Input-only XP");
            tx.commit();
        }
        machine.setItem(3, new ItemStack(ElectronicsRegistrationAdapter.VIRTUALIZATION_CORE.get(), 64), true);
        machine.processTick();
        h.assertValueEqual(machine.storedFE(), 256, "Full output blocks FE debit");
        h.assertValueEqual(machine.storedExperience(), 3000, "Full output preserves XP");
        machine.removeItem(3, 64);
        machine.processTick();
        for (int i = 1; i < 400; i++) {
            charge(h, machine, 256);
            machine.processTick();
        }
        h.assertTrue(machine.getItem(3).is(ElectronicsRegistrationAdapter.VIRTUALIZATION_CORE.get()), "Core produced");
        h.assertValueEqual(machine.getItem(3).getCount(), 1, "One core");
        h.assertValueEqual(machine.storedExperience(), 0, "Exact 3000 XP debit");
        h.assertValueEqual(machine.storedFE(), 0, "Exact 102400 FE debit");
        h.succeed();
    }
}
