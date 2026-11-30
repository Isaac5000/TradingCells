package com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.client;

import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceStabilizerBlockEntity;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.MobFarmRegistrationAdapter;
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
 * Displays three genuine inputs and the finished essence core from output
 * slot 3 on the compact laboratory analyzer. No decorative fake core is made.
 * The core appears only while the synchronized output slot contains one.
 * All previews stay fixed, moving only with the machine's facing.
 */
public final class EssenceStabilizerBlockEntityRenderer implements
        BlockEntityRenderer<EssenceStabilizerBlockEntity, EssenceStabilizerBlockEntityRenderer.State> {
    private static final int INPUT_COUNT = 3;
    private static final int OUTPUT_SLOT = 3;
    private static final int VISIBLE_SLOT_COUNT = INPUT_COUNT + 1;
    // NORTH-facing: four larger sockets form a symmetric diamond (X=8, Z=5).
    // The sprites tilt towards supports; all four anchors move back 1.25/16.
    private static final float[] ITEM_X = {0.25F, 0.5F, 0.75F, 0.5F};
    private static final float[] ITEM_Y = {0.284F, 0.287F, 0.284F, 0.28F};
    private static final float[] ITEM_Z = {0.390625F, 0.540625F, 0.390625F, 0.240625F};
    private static final float[] ITEM_SCALE = {0.19F, 0.205F, 0.19F, 0.17F};

    private final ItemModelResolver items;

    public EssenceStabilizerBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public @NonNull State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(@NonNull EssenceStabilizerBlockEntity stabilizer, @NonNull State state,
            float partialTick, @NonNull Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(stabilizer, state, partialTick, cameraPosition, breakProgress);
        state.facing = stabilizer.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        var level = stabilizer.getLevel();
        if (level == null) {
            state.clear();
            return;
        }

        state.light = PreviewEntityRenderUtil.sampleCageLightCoords(level, stabilizer.getBlockPos());
        for (int slot = 0; slot < VISIBLE_SLOT_COUNT; slot++) {
            ItemStack current = stabilizer.getItem(slot);
            // Do not synthesize a core icon; use only the actual output item.
            if (slot == OUTPUT_SLOT && !current.is(MobFarmRegistrationAdapter.ENTITY_ESSENCE.get())) {
                current = ItemStack.EMPTY;
            }
            if (current.isEmpty()) {
                state.items[slot].clear();
                state.cached[slot] = ItemStack.EMPTY;
            } else if (!ItemStack.isSameItemSameComponents(current, state.cached[slot])
                    || state.items[slot].isAnimated()) {
                items.updateForTopItem(state.items[slot], current, ItemDisplayContext.FIXED,
                        level, null, (int) (stabilizer.getBlockPos().asLong() + slot * 43L));
                state.cached[slot] = current.copy();
            }
        }
    }

    @Override
    public void submit(State state, @NonNull PoseStack pose, @NonNull SubmitNodeCollector collector,
            @NonNull CameraRenderState camera) {
        pose.pushPose();
        try {
            pose.translate(0.5D, 0, 0.5D);
            pose.rotate(Axis.YP.rotationDegrees(180.0F - state.facing.toYRot()));
            pose.translate(-0.5D, 0, -0.5D);
            for (int slot = 0; slot < VISIBLE_SLOT_COUNT; slot++) {
                if (state.items[slot].isEmpty()) {
                    continue;
                }
                pose.pushPose();
                try {
                    // All real inputs and the output core stay fixed.
                    // Only the machine facing rotates the full arrangement.
                    pose.translate(ITEM_X[slot], ITEM_Y[slot], ITEM_Z[slot]);
                    pose.rotate(Axis.XP.rotationDegrees(65.0F));
                    pose.scale(ITEM_SCALE[slot], ITEM_SCALE[slot], ITEM_SCALE[slot]);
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
        private final ItemStackRenderState[] items = new ItemStackRenderState[VISIBLE_SLOT_COUNT];
        private final ItemStack[] cached = new ItemStack[VISIBLE_SLOT_COUNT];
        private Direction facing = Direction.NORTH;
        private int light;

        State() {
            for (int i = 0; i < VISIBLE_SLOT_COUNT; i++) {
                items[i] = new ItemStackRenderState();
                cached[i] = ItemStack.EMPTY;
            }
        }

        private void clear() {
            for (int i = 0; i < VISIBLE_SLOT_COUNT; i++) {
                items[i].clear();
                cached[i] = ItemStack.EMPTY;
            }
        }
    }
}