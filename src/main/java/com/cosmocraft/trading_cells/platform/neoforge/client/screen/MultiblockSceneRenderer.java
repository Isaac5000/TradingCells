package com.cosmocraft.trading_cells.platform.neoforge.client.screen;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;

/** Native depth-buffered block models; no fake world, entities, or backend-specific calls. */
public final class MultiblockSceneRenderer extends PictureInPictureRenderer<MultiblockScene.State> {
    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(MultiblockScene.State.class, MultiblockSceneRenderer::new);
    }

    @Override public Class<MultiblockScene.State> getRenderStateClass() { return MultiblockScene.State.class; }
    @Override protected String getTextureLabel() { return "multiblock blueprint"; }
    @Override protected float getTranslateY(int height, int guiScale) { return height / 2F; }

    @Override protected void renderToTexture(MultiblockScene.State state, PoseStack pose, SubmitNodeCollector collector) {
        var mc = Minecraft.getInstance();
        mc.gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        pose.translate(state.panX() / state.scale(), state.panY() / state.scale(), 0);
        // Preserve native PiP winding: a rotation rather than a second reflection.
        pose.rotate(Axis.XP.rotationDegrees(180));
        pose.rotate(Axis.XP.rotationDegrees(state.pitch()));
        pose.rotate(Axis.YP.rotationDegrees(state.yaw()));
        pose.translate(-state.cx(),-state.cy(),-state.cz());
        var models = new HashMap<BlockState, BlockModelRenderState>();
        for (var p : state.visible()) {
            if (p.air()) {
                pose.pushPose();
                pose.translate(p.x(),p.y(),p.z());
                collector.submitShapeOutline(pose, Shapes.block(), RenderTypes.lines(), 0xFF8BBFC8, 1F, false);
                pose.popPose();
                continue;
            }
            var model = models.computeIfAbsent(p.state(), block -> {
                var result = new BlockModelRenderState();
                mc.getBlockModelResolver().update(result,block,BlockDisplayContext.create());
                return result;
            });
            pose.pushPose();
            pose.translate(p.x(),p.y(),p.z());
            model.submitMultiLayer(pose,collector,15728880,OverlayTexture.NO_OVERLAY,0);
            pose.popPose();
        }
    }
}
