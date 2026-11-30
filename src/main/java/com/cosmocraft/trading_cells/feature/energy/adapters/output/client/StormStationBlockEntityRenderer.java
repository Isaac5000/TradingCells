package com.cosmocraft.trading_cells.feature.energy.adapters.output.client;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.StormStationBlockEntity;
import com.cosmocraft.trading_cells.platform.neoforge.client.render.PreviewEntityRenderUtil;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * One real battery preview, no fake crystals/shards/particles.
 * Charge changes update the actual cached ItemStack only every five ticks;
 * otherwise the renderer reuses its static item render state.
 */
public final class StormStationBlockEntityRenderer implements
        BlockEntityRenderer<StormStationBlockEntity, StormStationBlockEntityRenderer.State> {

    private static final int INPUT_COUNT = 1;
    // Upright capacitor centered on X=8, Z=6, with its foot on Y=3.35.
    // Model bottom Y=3.5; FIXED scale 0.7; outer scale 0.8.
    // Translation = (3.35 + (8 - 3.5) * 0.7 * 0.8) / 16.
    private static final float ITEM_X = 0.5F;
    private static final float ITEM_Y = 0.366875F;
    private static final float ITEM_Z = 0.375F;
    private static final float ITEM_SCALE = 0.8F;

    private final ItemModelResolver items;

    public StormStationBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override
    public @NonNull State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(@NonNull StormStationBlockEntity station,
            @NonNull State state, float partialTick, @NonNull Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(station, state, partialTick,
                cameraPosition, breakProgress);
        state.facing = station.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        var level = station.getLevel();
        if (level == null) {
            state.clear();
            return;
        }

        state.light = PreviewEntityRenderUtil.sampleCageLightCoords(level, station.getBlockPos());
        for (int slot = 0; slot < INPUT_COUNT; slot++) {
            ItemStack current = station.getItem(1);
            if (current.isEmpty()) {
                state.items[slot].clear();
                state.cached[slot] = ItemStack.EMPTY;
            } else if (!ItemStack.isSameItemSameComponents(current, state.cached[slot])
                    || state.items[slot].isAnimated()) {
                items.updateForTopItem(state.items[slot], current, ItemDisplayContext.FIXED,
                        level, null, (int) (station.getBlockPos().asLong() + slot * 43L));
                state.cached[slot] = current.copy();
            }
        }
    }

    @Override
    public void submit(State state, @NonNull PoseStack pose,
            @NonNull SubmitNodeCollector collector, @NonNull CameraRenderState camera) {
        pose.pushPose();
        try {
            pose.translate(0.5D, 0, 0.5D);
            pose.rotate(Axis.YP.rotationDegrees(180.0F - state.facing.toYRot()));
            pose.translate(-0.5D, 0, -0.5D);
            for (int slot = 0; slot < INPUT_COUNT; slot++) {
                if (state.items[slot].isEmpty()) {
                    continue;
                }
                pose.pushPose();
                try {
                    pose.translate(ITEM_X, ITEM_Y, ITEM_Z);
                    float scale = ITEM_SCALE;
                    pose.scale(scale, scale, scale);
                    state.items[slot].submit(pose, collector, state.light,
                            OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE);
                } finally {
                    pose.popPose();
                }
            }
        } finally {
            pose.popPose();
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState[] items = new ItemStackRenderState[INPUT_COUNT];
        private final ItemStack[] cached = new ItemStack[INPUT_COUNT];
        private Direction facing = Direction.NORTH;
        private int light;

        State() {
            for (int i = 0; i < INPUT_COUNT; i++) {
                items[i] = new ItemStackRenderState();
                cached[i] = ItemStack.EMPTY;
            }
        }

        private void clear() {
            for (int i = 0; i < INPUT_COUNT; i++) {
                items[i].clear();
                cached[i] = ItemStack.EMPTY;
            }
        }
    }
}
