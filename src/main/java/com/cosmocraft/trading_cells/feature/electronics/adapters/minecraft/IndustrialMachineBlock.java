package com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/** Directional solid machinery with model-matched selection and full-block collision. */
public final class IndustrialMachineBlock extends AbstractPortableMachineBlock<IndustrialMachineBlockEntity> {
    private final IndustrialMachineKind kind;

    public IndustrialMachineBlock(IndustrialMachineKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public IndustrialMachineKind kind() { return kind; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IndustrialMachineBlockEntity(pos, state);
    }

    @Override
    protected BlockEntityType<IndustrialMachineBlockEntity> machineType() {
        return ElectronicsRegistrationAdapter.ENTITY.get();
    }

    @Override
    public <B extends BlockEntity> @Nullable BlockEntityTicker<B> getTicker(
            Level level, BlockState state, BlockEntityType<B> type) {
        if (!kind.animated()) {
            return super.getTicker(level, state, type);
        }
        return level.isClientSide() ? null
                : createTickerHelper(type, machineType(), (world, pos, block, machine) -> machine.tickAnimated());
    }

    @Override
    protected @NonNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                                            CollisionContext context) {
        return IndustrialMachineGeometry.shape(kind, state.getValue(FACING));
    }

    @Override
    protected @NonNull VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                                     CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected @NonNull VoxelShape getOcclusionShape(BlockState state) {
        return IndustrialMachineGeometry.shape(kind, state.getValue(FACING));
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 0.8F; }
}
