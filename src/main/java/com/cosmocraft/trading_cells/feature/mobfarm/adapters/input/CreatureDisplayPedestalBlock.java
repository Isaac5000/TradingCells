package com.cosmocraft.trading_cells.feature.mobfarm.adapters.input;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/** A two-block-high display. Legacy one-block pedestals remain valid in existing worlds. */
public final class CreatureDisplayPedestalBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    // Absent from old saved states: false preserves already placed one-block pedestals.
    public static final BooleanProperty TALL = BooleanProperty.create("tall");
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 3, 15),
            Block.box(5, 3, 5, 11, 11, 11),
            Block.box(1, 11, 1, 15, 15, 15)
    ).optimize();
    // The upper half reserves placement space, without a hitbox or player collision.

    public CreatureDisplayPedestalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(TALL, false));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(@NonNull BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (context.getLevel().isOutsideBuildHeight(above)
                || !context.getLevel().getBlockState(above).canBeReplaced(context)
                || context.getPlayer() != null
                && !context.getPlayer().mayUseItemAt(above, Direction.UP, context.getItemInHand())) {
            return null;
        }
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(TALL, true);
    }

    @Override
    public void setPlacedBy(@NonNull Level level, @NonNull BlockPos pos, @NonNull BlockState state,
            @Nullable LivingEntity placer, @NonNull ItemStack stack) {
        if (state.getValue(TALL) && state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            // Only new placements own the upper space. Never overwrite a saved legacy neighbor.
            BlockPos above = pos.above();
            if (level.getBlockState(above).canBeReplaced()) {
                level.setBlock(above, state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
            }
        }
        super.setPlacedBy(level, pos, state, placer, stack);
    }

    /** Safely upgrade an old saved pedestal when its second space is actually empty. */
    @Override
    protected void tick(@NonNull BlockState state, @NonNull ServerLevel level,
            @NonNull BlockPos pos, @NonNull RandomSource random) {
        super.tick(state, level, pos, random);
        if (state.getValue(HALF) != DoubleBlockHalf.LOWER || state.getValue(TALL)) { return; }
        BlockPos above = pos.above();
        // Never destroy an existing roof, machine, or other player's block.
        if (level.isOutsideBuildHeight(above) || !level.getBlockState(above).isAir()) { return; }
        BlockState lower = state.setValue(TALL, true);
        BlockState upper = lower.setValue(HALF, DoubleBlockHalf.UPPER);
        // Update the lower state first without publishing an intermediate broken pair.
        if (level.setBlock(pos, lower, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
            level.setBlock(above, upper, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NonNull Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, TALL);
    }

    @Override
    protected @NonNull RenderShape getRenderShape(@NonNull BlockState state) {
        // The upper half reserves the second space without rendering an enclosure.
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected @NonNull VoxelShape getShape(@NonNull BlockState state, @NonNull BlockGetter level,
            @NonNull BlockPos pos, @NonNull CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? Shapes.empty() : SHAPE;
    }

    @Override
    protected @NonNull VoxelShape getCollisionShape(@NonNull BlockState state, @NonNull BlockGetter level,
            @NonNull BlockPos pos, @NonNull CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? Shapes.empty() : SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NonNull BlockPos pos, @NonNull BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER
                ? new CreatureDisplayPedestalBlockEntity(pos, state) : null;
    }

    private static BlockPos basePosition(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override
    protected @NonNull InteractionResult useItemOn(@NonNull ItemStack stack, @NonNull BlockState state,
            @NonNull Level level, @NonNull BlockPos pos, @NonNull Player player,
            @NonNull InteractionHand hand, @NonNull BlockHitResult hit) {
        if (!(level.getBlockEntity(basePosition(state, pos)) instanceof CreatureDisplayPedestalBlockEntity stand)) {
            return InteractionResult.PASS;
        }
        // No rotating mode: sneaking behaves like a normal interaction.
        if (stand.hasModel()) {
            if (!level.isClientSide()) { giveBackModel(stand, player); }
            return interactionResult(level);
        }
        if (!CreatureDisplayPedestalBlockEntity.accepts(stack)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && stand.insert(stack) && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return interactionResult(level);
    }

    @Override
    protected @NonNull InteractionResult useWithoutItem(@NonNull BlockState state, @NonNull Level level,
            @NonNull BlockPos pos, @NonNull Player player, @NonNull BlockHitResult hit) {
        if (!(level.getBlockEntity(basePosition(state, pos)) instanceof CreatureDisplayPedestalBlockEntity stand)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && stand.hasModel()) { giveBackModel(stand, player); }
        return interactionResult(level);
    }

    private static InteractionResult interactionResult(Level level) {
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    private static void giveBackModel(CreatureDisplayPedestalBlockEntity stand, Player player) {
        ItemStack model = stand.removeModel();
        if (model.isEmpty()) { return; }
        if (!player.getInventory().add(model)) {
            player.drop(model, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.getInventory().setChanged();
    }

    @Override
    protected @NonNull BlockState updateShape(@NonNull BlockState state,
            @NonNull LevelReader level, @NonNull ScheduledTickAccess ticks, @NonNull BlockPos pos,
            @NonNull Direction direction, @NonNull BlockPos neighborPos, @NonNull BlockState neighbor,
            @NonNull RandomSource random) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER && direction == Direction.DOWN
                && (!neighbor.is(this) || neighbor.getValue(HALF) != DoubleBlockHalf.LOWER
                    || !neighbor.getValue(TALL))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }

    @Override
    protected void neighborChanged(@NonNull BlockState state, @NonNull Level level, @NonNull BlockPos pos,
            @NonNull Block neighborBlock, net.minecraft.world.level.redstone.@Nullable Orientation orientation,
            boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
        if (level.isClientSide() || !state.getValue(TALL)
                || state.getValue(HALF) != DoubleBlockHalf.LOWER) { return; }
        BlockState upper = level.getBlockState(pos.above());
        if (!upper.is(this) || upper.getValue(HALF) != DoubleBlockHalf.UPPER
                || !upper.getValue(TALL)) {
            // The real inventory is in the lower block entity: destroy it once,
            // letting the existing loot table return the pedestal and displayed module.
            level.destroyBlock(pos, true);
        }
    }

    @Override
    public @NonNull BlockState playerWillDestroy(@NonNull Level level, @NonNull BlockPos pos,
            @NonNull BlockState state, @NonNull Player player) {
        if (!level.isClientSide() && player.isCreative()) {
            BlockPos base = basePosition(state, pos);
            if (level.getBlockEntity(base) instanceof CreatureDisplayPedestalBlockEntity stand
                    && stand.hasModel()) {
                // Creative breaking bypasses loot tables, but must return the stored module.
                Block.popResource(level, base, stand.removeModel());
            }
            if (state.getValue(HALF) == DoubleBlockHalf.UPPER
                    && level.getBlockState(base).is(this)) {
                level.destroyBlock(base, false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected @NonNull List<ItemStack> getDrops(@NonNull BlockState state, LootParams.@NonNull Builder params) {
        // Only the lower half owns the item and block entity; no double drops.
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) { return List.of(); }
        var drops = new ArrayList<>(super.getDrops(state, params));
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY)
                instanceof CreatureDisplayPedestalBlockEntity stand && stand.hasModel()) {
            drops.add(stand.model());
        }
        return drops;
    }
}