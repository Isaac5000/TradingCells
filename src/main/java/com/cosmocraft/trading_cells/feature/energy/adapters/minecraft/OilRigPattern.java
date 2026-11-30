package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Shared construction, validation and port ownership blueprint. Local north is the controller front. */
public final class OilRigPattern {
    public enum Role { FRAME, ENERGY, OUTPUT, MOTOR, CLEAR }
    public record Cell(int x, int y, int z, Role role) {
        public BlockPos position(BlockPos origin, Direction facing) {
            Direction right = facing.getClockWise();
            return origin.offset(right.getStepX() * x - facing.getStepX() * z, y,
                    right.getStepZ() * x - facing.getStepZ() * z);
        }
        public boolean matches(Level level, BlockPos origin, Direction facing) {
            BlockPos pos = position(origin, facing);
            if (!loaded(level, pos)) {
                return false;
            }
            var state = level.getBlockState(pos);
            return role == Role.CLEAR ? state.isAir() : state.is(block(role));
        }
    }
    private static final Cell ENERGY = new Cell(-1, 0, 0, Role.ENERGY);
    private static final Cell OUTPUT = new Cell(1, 0, 0, Role.OUTPUT);
    public static final int MOTOR_LEVEL = 3;
    private static final List<Cell> CELLS = build();

    private OilRigPattern() {}

    private static List<Cell> build() {
        var cells = new ArrayList<Cell>();
        cells.add(ENERGY);
        cells.add(OUTPUT);
        for (int y = 0; y <= MOTOR_LEVEL; y++) {
            for (int x : new int[]{-1, 1}) {
                for (int z : new int[]{-1, 1}) {
                    cells.add(new Cell(x, y, z, Role.FRAME));
                }
            }
        }
        cells.add(new Cell(-1, MOTOR_LEVEL, 0, Role.FRAME));
        cells.add(new Cell(1, MOTOR_LEVEL, 0, Role.FRAME));
        cells.add(new Cell(0, MOTOR_LEVEL, -1, Role.FRAME));
        cells.add(new Cell(0, MOTOR_LEVEL, 1, Role.FRAME));
        for (int y = 1; y < MOTOR_LEVEL; y++) {
            cells.add(new Cell(0, y, 0, Role.CLEAR));
        }
        cells.add(new Cell(0, MOTOR_LEVEL, 0, Role.MOTOR));
        return List.copyOf(cells);
    }

    public static List<Cell> cells() { return CELLS; }

    public static Block block(Role role) {
        return switch (role) {
            case FRAME -> OilRegistration.FRAME.get();
            case ENERGY -> OilRegistration.ENERGY_PORT.get();
            case OUTPUT -> OilRegistration.OUTPUT_PORT.get();
            case MOTOR -> OilRegistration.MOTOR.get();
            case CLEAR -> Blocks.AIR;
        };
    }

    public static BlockPos port(BlockPos origin, Direction facing, Role role) {
        return (role == Role.ENERGY ? ENERGY : OUTPUT).position(origin, facing);
    }

    private static boolean loaded(Level level, BlockPos pos) {
        return level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    /** No port may be claimed by two controllers, even when one structure is incomplete. */
    public static @Nullable OilDrillBlockEntity owner(Level level, BlockPos pos, Role role) {
        if (!loaded(level, pos) || !level.getBlockState(pos).is(block(role))) {
            return null;
        }
        OilDrillBlockEntity owner = null;
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos candidate = pos.relative(facing.getClockWise(), role == Role.ENERGY ? 1 : -1);
            if (loaded(level, candidate)
                    && level.getBlockEntity(candidate) instanceof OilDrillBlockEntity drill
                    && !drill.isRemoved()
                    && drill.getBlockState().getValue(AbstractPortableMachineBlock.FACING) == facing) {
                if (owner != null) {
                    return null;
                }
                owner = drill;
            }
        }
        return owner;
    }

    public static void refreshFrameConnections(OilDrillBlockEntity drill) {
        Level level = drill.getLevel();
        BlockPos origin = drill.getBlockPos();
        Direction facing = drill.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        for (Cell cell : CELLS) {
            if (cell.role() != Role.FRAME) { continue; }
            BlockPos pos = cell.position(origin, facing);
            BlockState state = level.getBlockState(pos);
            BlockState connected = OilRigFrameBlock.withConnections(state, side -> {
                BlockPos neighbor = pos.relative(side);
                return loaded(level, neighbor) && OilRigFrameBlock.connects(level.getBlockState(neighbor));
            }).setValue(OilRigFrameBlock.UP, loaded(level, pos.above())
                    && level.getBlockState(pos.above()).getBlock() instanceof OilRigFrameBlock);
            if (connected != state) {
                level.setBlock(pos, connected, Block.UPDATE_CLIENTS);
            }
        }
    }

    public static boolean formed(OilDrillBlockEntity drill) {
        Level level = drill.getLevel();
        if (level == null || drill.isRemoved()) {
            return false;
        }
        BlockPos origin = drill.getBlockPos();
        Direction facing = drill.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        for (Cell cell : CELLS) {
            if (!cell.matches(level, origin, facing)) {
                return false;
            }
        }
        return owner(level, port(origin, facing, Role.ENERGY), Role.ENERGY) == drill
                && owner(level, port(origin, facing, Role.OUTPUT), Role.OUTPUT) == drill;
    }
}
