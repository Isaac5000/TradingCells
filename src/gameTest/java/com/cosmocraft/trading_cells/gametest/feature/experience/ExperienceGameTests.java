package com.cosmocraft.trading_cells.gametest.feature.experience;

import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import com.cosmocraft.trading_cells.gametest.shared.GameTestFixtures;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluids;
import com.cosmocraft.trading_cells.feature.experience.adapters.input.ExperienceStorageBlockEntity;
import com.cosmocraft.trading_cells.feature.experience.adapters.output.ExperienceStorageRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.infusion.adapters.input.ArcaneInfuserBlockEntity;
import com.cosmocraft.trading_cells.feature.infusion.adapters.output.ArcaneInfuserRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.trader.adapters.output.AutotraderRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.trader.adapters.output.TraderRegistrationAdapter;
import com.cosmocraft.trading_cells.platform.neoforge.registration.ExperienceFluidRegistration;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Behaviour-oriented GameTests for Experience. */
public final class ExperienceGameTests {
    private ExperienceGameTests() {
    }

    public static List<GameTestCase> tests() {
        return List.of(
            new GameTestCase("experience_fluid_contracts", 20,
                    ExperienceGameTests::experienceFluidContracts),
            new GameTestCase("experience_external_transfer_capacity_rollback", 20,
                    ExperienceGameTests::externalTransferCapacity)
        );
    }

    private static void experienceFluidContracts(GameTestHelper helper) {
        FluidResource experience = FluidResource.of(ExperienceFluidRegistration.SOURCE.get());

        helper.setBlock(GameTestFixtures.TEST_POS, ExperienceStorageRegistrationAdapter.BLOCK.get());
        ExperienceStorageBlockEntity storage = helper.getBlockEntity(GameTestFixtures.TEST_POS, ExperienceStorageBlockEntity.class);
        ResourceHandler<FluidResource> storageFluid = helper.requireCapability(
                Capabilities.Fluid.BLOCK,
                GameTestFixtures.TEST_POS,
                null
        );
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(storageFluid.insert(0, experience, 120, transaction), 120, "XP insertion");
        }
        helper.assertValueEqual(storage.storedExperience(), 0, "Rolled-back XP insertion");
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(storageFluid.insert(0, experience, 120, transaction), 120, "XP insertion");
            transaction.commit();
        }
        helper.assertValueEqual(storage.storedExperience(), 120, "Committed XP insertion");
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(storageFluid.extract(0, experience, 20, transaction), 20, "XP extraction");
            transaction.commit();
        }
        helper.assertValueEqual(storage.storedExperience(), 100, "Committed XP extraction");

        for (var side : net.minecraft.core.Direction.values()) {
            var sided = helper.requireCapability(Capabilities.Fluid.BLOCK, GameTestFixtures.TEST_POS, side);
            try (var transaction = Transaction.openRoot()) {
                helper.assertValueEqual(sided.insert(0, experience, 70, transaction), 70, "XP input on " + side);
                transaction.commit();
            }
            try (var transaction = Transaction.openRoot()) {
                helper.assertValueEqual(sided.extract(0, experience, 70, transaction), 70, "XP output on " + side);
            }
            helper.assertValueEqual(storage.storedExperience(), 170, "Sided extraction rollback on " + side);
            try (var transaction = Transaction.openRoot()) {
                helper.assertValueEqual(sided.extract(0, experience, 70, transaction), 70, "XP output on " + side);
                transaction.commit();
            }
            helper.assertValueEqual(storage.storedExperience(), 100, "Sided XP conservation on " + side);
        }

        CompoundTag saved = storage.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(
                helper.absolutePos(GameTestFixtures.TEST_POS),
                storage.getBlockState(),
                saved,
                helper.getLevel().registryAccess()
        );
        helper.assertTrue(loaded instanceof ExperienceStorageBlockEntity, "Experience Storage failed to reload");
        helper.assertValueEqual(
                ((ExperienceStorageBlockEntity) loaded).storedExperience(),
                100,
                "Persisted XP"
        );

        helper.setBlock(GameTestFixtures.TEST_POS, ArcaneInfuserRegistrationAdapter.BLOCK.get());
        ArcaneInfuserBlockEntity infuser = helper.getBlockEntity(GameTestFixtures.TEST_POS, ArcaneInfuserBlockEntity.class);
        infuser.experience().toggleMode();
        ResourceHandler<FluidResource> infuserFluid = helper.requireCapability(
                Capabilities.Fluid.BLOCK,
                GameTestFixtures.TEST_POS,
                null
        );
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(infuserFluid.insert(0, experience, 30, transaction), 30, "Infuser XP insertion");
            transaction.commit();
        }
        helper.assertValueEqual(infuser.storedExperience(), 30, "Infuser XP storage");
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(
                    infuserFluid.extract(0, experience, 1, transaction),
                    1,
                    "Infuser permits XP extraction"
            );
            transaction.commit();
        }
        helper.assertValueEqual(infuser.storedExperience(), 29, "Infuser XP extraction is conserved");

        assertOutputOnlyFluid(helper, TraderRegistrationAdapter.VILLAGER_TRADER_BLOCK.get(), experience);
        assertOutputOnlyFluid(helper, AutotraderRegistrationAdapter.AUTOTRADER_BLOCK.get(), experience);
        helper.succeed();
    }

    /** One external transaction spanning two independent capability providers. */
    private static void externalTransferCapacity(GameTestHelper helper) {
        var sourcePos = GameTestFixtures.TEST_POS;
        var sinkPos = sourcePos.east();
        helper.setBlock(sourcePos, ExperienceStorageRegistrationAdapter.BLOCK.get());
        helper.setBlock(sinkPos, ExperienceStorageRegistrationAdapter.BLOCK.get());
        var source = helper.getBlockEntity(sourcePos, ExperienceStorageBlockEntity.class);
        var sink = helper.getBlockEntity(sinkPos, ExperienceStorageBlockEntity.class);
        var sourceFluid = helper.requireCapability(Capabilities.Fluid.BLOCK, sourcePos, Direction.EAST);
        var sinkFluid = helper.requireCapability(Capabilities.Fluid.BLOCK, sinkPos, Direction.WEST);
        var xp = FluidResource.of(ExperienceFluidRegistration.SOURCE.get());
        var water = FluidResource.of(Fluids.WATER);
        int capacity = ExperienceStorageBlockEntity.CAPACITY;
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(sourceFluid.insert(0, xp, 100, tx), 100, "Source seed");
            helper.assertValueEqual(sinkFluid.insert(0, xp, capacity - 7, tx), capacity - 7, "Sink seed");
            tx.commit();
        }
        var registries = helper.getLevel().registryAccess();
        var sourceBefore = source.saveWithoutMetadata(registries);
        var sinkBefore = sink.saveWithoutMetadata(registries);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(sourceFluid.extract(0, xp, 100, tx), 100, "Tentative source withdrawal");
            helper.assertValueEqual(sinkFluid.insert(0, xp, 100, tx), 7, "Sink rejects excess above capacity");
            // A real external consumer can abandon the mismatched transaction.
        }
        helper.assertValueEqual(source.saveWithoutMetadata(registries), sourceBefore, "Source rollback preserves NBT");
        helper.assertValueEqual(sink.saveWithoutMetadata(registries), sinkBefore, "Sink rollback preserves NBT");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(sinkFluid.insert(0, water, 7, tx), 0, "Foreign fluid rejected");
            helper.assertValueEqual(sourceFluid.extract(0, xp, 7, tx), 7, "Bounded source withdrawal");
            helper.assertValueEqual(sinkFluid.insert(0, xp, 7, tx), 7, "Exact sink admission");
            tx.commit();
        }
        helper.assertValueEqual(source.storedExperience(), 93, "Exactly seven XP removed");
        helper.assertValueEqual(sink.storedExperience(), capacity, "Sink saturated without overflow");
        helper.assertValueEqual((long) source.storedExperience() + sink.storedExperience(),
                (long) capacity + 93, "Cross-machine conservation beyond int range");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(sinkFluid.insert(0, xp, 1, tx), 0, "Full sink rejects further XP");
            tx.commit();
        }
        var loaded = BlockEntity.loadStatic(helper.absolutePos(sinkPos), sink.getBlockState(),
                sink.saveWithFullMetadata(registries), registries);
        helper.assertTrue(loaded instanceof ExperienceStorageBlockEntity, "Saturated storage reloads");
        helper.assertValueEqual(((ExperienceStorageBlockEntity) loaded).storedExperience(), capacity,
                "Reload preserves full capacity");
        helper.succeed();
    }

    private static void assertOutputOnlyFluid(
            GameTestHelper helper,
            Block block,
            FluidResource experience
    ) {
        helper.setBlock(GameTestFixtures.TEST_POS, block);
        ResourceHandler<FluidResource> handler = helper.requireCapability(
                Capabilities.Fluid.BLOCK,
                GameTestFixtures.TEST_POS,
                null
        );
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(handler.insert(0, experience, 1, transaction), 0, "Output-only XP insertion");
            transaction.commit();
        }
    }
}
