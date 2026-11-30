package com.cosmocraft.trading_cells.feature.energy.adapters.output.client;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilDrillBlockEntity;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigPattern;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Two shared meshes, independent of shaft depth. No client ticking or per-segment entities. */
public final class OilRigRenderer implements BlockEntityRenderer<OilDrillBlockEntity, OilRigRenderer.State> {
    private static final Set<Direction> FACES = Set.of(Direction.values());
    private static final ModelPart SHAFT = new ModelPart(List.of(
            new ModelPart.Cube(0, 0, -2, 0, -2, 4, 16, 4, 0, 0, 0, false, 64, 64, FACES)), Map.of());
    private static final ModelPart BIT = new ModelPart(List.of(
            new ModelPart.Cube(0, 24, -3, 4, -2, 6, 3, 4, 0, 0, 0, false, 64, 64, FACES),
            new ModelPart.Cube(0, 36, -2, 1, -3, 4, 3, 6, 0, 0, 0, false, 64, 64, FACES),
            new ModelPart.Cube(32, 0, -2, 0, -2, 4, 1, 4, 0, 0, 0, false, 64, 64, FACES)), Map.of());
    private static final RenderType METAL = RenderTypes.entitySolid(
            Identifier.fromNamespaceAndPath("trading_cells", "textures/block/oil/rig_shaft.png"));

    public OilRigRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public State createRenderState() { return new State(); }

    @Override public AABB getRenderBoundingBox(OilDrillBlockEntity drill) {
        var p = drill.getBlockPos();
        return new AABB(p.getX(), p.getY() - drill.depth(), p.getZ(),
                p.getX() + 1, p.getY() + OilRigPattern.MOTOR_LEVEL + 1, p.getZ() + 1);
    }

    private static double distanceSquared(OilDrillBlockEntity drill, Vec3 camera) {
        var p = drill.getBlockPos();
        double y = Math.clamp(camera.y, p.getY() - drill.depth(), p.getY() + OilRigPattern.MOTOR_LEVEL);
        double dx = camera.x - p.getX() - .5, dy = camera.y - y, dz = camera.z - p.getZ() - .5;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override public boolean shouldRender(OilDrillBlockEntity drill, Vec3 camera) {
        return drill.formed() && distanceSquared(drill, camera) < 64 * 64;
    }

    @Override public void extractRenderState(OilDrillBlockEntity drill, State state, float partialTicks,
            Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(drill, state, partialTicks, camera, breaking);
        state.formed = drill.formed();
        var level = drill.getLevel();
        if (level == null || !state.formed) { return; }
        boolean near = distanceSquared(drill, camera) < 32 * 32;
        double elapsed = Math.max(0, level.getGameTime() - drill.motionTick() + partialTicks);
        float depth = drill.motion() == 1
                ? Math.min(drill.depth(), drill.motionDepth() + (float) elapsed)
                : drill.deployed();
        state.bottom = 1 - depth;
        state.angle = near && drill.motion() != 0
                ? (drill.motionAngle() + (float) (elapsed * 4)) % 360F : drill.motionAngle();
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.formed) { return; }
        pose.pushPose();
        pose.translate(.5F, state.bottom, .5F);
        pose.pushPose();
        pose.rotate(Axis.YP.rotationDegrees(state.angle));
        collector.submitModelPart(BIT, pose, METAL, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
        pose.translate(0, 7F / 16F, 0);
        pose.scale(1, Math.max(.01F, OilRigPattern.MOTOR_LEVEL - state.bottom - 7F / 16F), 1);
        collector.submitModelPart(SHAFT, pose, METAL, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
    }

    public static final class State extends BlockEntityRenderState {
        boolean formed;
        float bottom;
        float angle;
    }
}
