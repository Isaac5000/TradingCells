package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

/** Location-bound capability views; all resources remain in the controller. */
public final class OilRigPortAccess {
    private OilRigPortAccess() {}

    public static @Nullable EnergyHandler energy(Level level, BlockPos pos) {
        var drill = OilRigPattern.owner(level, pos, OilRigPattern.Role.ENERGY);
        return drill == null ? null : new EnergyView(level, pos.immutable(), drill);
    }

    public static @Nullable ResourceHandler<FluidResource> fluid(Level level, BlockPos pos) {
        var drill = OilRigPattern.owner(level, pos, OilRigPattern.Role.OUTPUT);
        return drill == null ? null : new FluidView(level, pos.immutable(), drill);
    }

    private record EnergyView(Level level, BlockPos pos, OilDrillBlockEntity drill) implements EnergyHandler {
        private boolean attached() {
            return OilRigPattern.owner(level, pos, OilRigPattern.Role.ENERGY) == drill;
        }
        @Override public long getAmountAsLong() { return attached() ? drill.storedFE() : 0; }
        @Override public long getCapacityAsLong() {
            return attached() ? OilDrillBlockEntity.ENERGY_CAPACITY : 0;
        }
        @Override public int insert(int amount, TransactionContext tx) {
            return attached() ? drill.energyHandler().insert(amount, tx) : 0;
        }
        @Override public int extract(int amount, TransactionContext tx) { return 0; }
    }

    private record FluidView(Level level, BlockPos pos, OilDrillBlockEntity drill)
            implements ResourceHandler<FluidResource> {
        private boolean attached() {
            return OilRigPattern.owner(level, pos, OilRigPattern.Role.OUTPUT) == drill;
        }
        @Override public int size() { return 1; }
        @Override public FluidResource getResource(int index) {
            return attached() ? drill.fluidHandler().getResource(index) : FluidResource.EMPTY;
        }
        @Override public long getAmountAsLong(int index) {
            return attached() ? drill.fluidHandler().getAmountAsLong(index) : 0;
        }
        @Override public long getCapacityAsLong(int index, FluidResource resource) {
            return attached() ? drill.fluidHandler().getCapacityAsLong(index, resource) : 0;
        }
        @Override public boolean isValid(int index, FluidResource resource) {
            return attached() && drill.fluidHandler().isValid(index, resource);
        }
        @Override public int insert(int index, FluidResource resource, int amount, TransactionContext tx) {
            return 0;
        }
        @Override public int extract(int index, FluidResource resource, int amount, TransactionContext tx) {
            return attached() ? drill.fluidHandler().extract(index, resource, amount, tx) : 0;
        }
    }
}
