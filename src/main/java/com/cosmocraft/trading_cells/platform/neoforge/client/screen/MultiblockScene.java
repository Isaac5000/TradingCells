package com.cosmocraft.trading_cells.platform.neoforge.client.screen;

import com.cosmocraft.trading_cells.platform.neoforge.machine.MultiblockBlueprint;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Shared orthographic scene and cursor picking for REI and the standalone viewer. */
public final class MultiblockScene {
    private static final float DEFAULT_PITCH = 32F;
    private final MultiblockBlueprint blueprint;
    private List<MultiblockBlueprint.Placement> visible;
    private final Map<BlockState,List<AABB>> shapes = new HashMap<>();
    private int layer;
    private float yaw = 145F;
    private float pitch = DEFAULT_PITCH;
    private boolean isolated;
    private float panX;
    private float panY;
    private int dragButton = -1;

    public MultiblockScene(MultiblockBlueprint blueprint) {
        this.blueprint = blueprint;
        select(0);
    }

    public int layer() { return layer; }
    public boolean isolated() { return isolated; }
    public void rotate(int degrees) { orbit(degrees, 0); }
    public void orbit(double dx, double dy) {
        yaw = (float) ((yaw + dx) % 360 + 360) % 360;
        pitch = Math.clamp(pitch - (float) dy, 5F, 85F);
    }
    public boolean beginDrag(int button, boolean inside) {
        if (!inside || (button != InputConstants.MOUSE_BUTTON_LEFT && button != InputConstants.MOUSE_BUTTON_RIGHT) || dragButton != -1) { return false; }
        dragButton = button;
        return true;
    }
    public boolean drag(int button, double dx, double dy, int width, int height) {
        if (dragButton != button || button == -1) { return false; }
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            orbit(dx * 1.5, dy * 1.5);
        } else {
            panX = Math.clamp(panX + (float) dx, -width / 2F, width / 2F);
            panY = Math.clamp(panY + (float) dy, -height / 2F, height / 2F);
        }
        return true;
    }
    public boolean endDrag(int button) {
        if (dragButton != button || button == -1) { return false; }
        dragButton = -1;
        return true;
    }
    public boolean dragging() { return dragButton != -1; }
    public void toggle() { isolated = !isolated; select(layer); }
    public void select(int index) {
        layer = Math.clamp(index, 0, blueprint.height() - 1);
        visible = blueprint.placements().stream()
                .filter(p -> p.y() <= layer && (!isolated || p.y() == layer)).toList();
    }

    public State state(int x, int y, int w, int h, @Nullable ScreenRectangle scissor) {
        float horizontal = (float) Math.hypot(blueprint.width(), blueprint.depth());
        float radians = (float) Math.toRadians(pitch);
        float vertical = (isolated ? 1 : layer + 1) * (float) Math.cos(radians)
                + horizontal * Math.abs((float) Math.sin(radians));
        float scale = Math.min((w - 6) / horizontal, (h - 6) / vertical);
        float centerY = isolated ? layer + .5F : (layer + 1) / 2F;
        return new State(visible, yaw, pitch, blueprint.width() / 2F, centerY, blueprint.depth() / 2F,
                x, y, x+w, y+h, scale, Math.clamp(panX, -w / 2F, w / 2F),
                Math.clamp(panY, -h / 2F, h / 2F), scissor);
    }

    public void draw(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        MultiblockSceneInput.show(this, x, y, w, h);
        g.fill(x, y, x+w, y+h, 0xFF151C20);
        g.submitPictureInPictureRenderState(state(x,y,w,h,g.peekScissorStack()));
    }

    public @Nullable Component hover(int mouseX, int mouseY, int x, int y, int w, int h) {
        if (dragging() || mouseX < x || mouseX >= x+w || mouseY < y || mouseY >= y+h) { return null; }
        State state = state(x,y,w,h,null);
        Matrix4f inverse = new Matrix4f().rotationX((float) Math.toRadians(state.pitch()))
                .rotateY((float) Math.toRadians(state.yaw())).invert();
        var from = new Vector3f((mouseX-x-w/2F-state.panX())/state.scale(), -(mouseY-y-h/2F-state.panY())/state.scale(), 100);
        inverse.transformPosition(from).add(state.cx(),state.cy(),state.cz());
        var direction = inverse.transformDirection(new Vector3f(0,0,-1));
        MultiblockBlueprint.Placement hit = null;
        float nearest = Float.POSITIVE_INFINITY;
        for (var p : visible) {
            // Pick real selection geometry where available, not the enclosing grid cube.

            if (p.air()) {
                float t = intersect(from,direction,p.x(),p.y(),p.z(),p.x()+1,p.y()+1,p.z()+1);
                if (t < nearest) { nearest = t; hit = p; }
            } else {
                for (var b : shapes.computeIfAbsent(p.state(), block ->
                        block.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs())) {
                    float t = intersect(from,direction,p.x()+b.minX,p.y()+b.minY,p.z()+b.minZ,
                            p.x()+b.maxX,p.y()+b.maxY,p.z()+b.maxZ);
                    if (t < nearest) { nearest = t; hit = p; }
                }
            }
        }
        return hit == null ? null : hit.air()
                ? Component.translatable("gui.trading_cells.multiblock.air") : hit.state().getBlock().getName();
    }

    static float intersect(Vector3f origin, Vector3f dir, double x0, double y0, double z0,
            double x1, double y1, double z1) {
        double lo=0, hi=Double.POSITIVE_INFINITY;
        for (int axis=0; axis<3; axis++) {
            double a=axis==0?x0:axis==1?y0:z0, b=axis==0?x1:axis==1?y1:z1;
            double o=origin.get(axis), d=dir.get(axis);
            if (Math.abs(d)<1e-7) { if (o<a || o>b) { return Float.POSITIVE_INFINITY; } }
            else {
                double t0=(a-o)/d,t1=(b-o)/d;
                lo=Math.max(lo,Math.min(t0,t1));hi=Math.min(hi,Math.max(t0,t1));
                if (hi<lo) { return Float.POSITIVE_INFINITY; }
            }
        }
        return (float) lo;
    }

    public record State(List<MultiblockBlueprint.Placement> visible, float yaw, float pitch, float cx,float cy,float cz,
                        int x0,int y0,int x1,int y1,float scale,float panX,float panY,@Nullable ScreenRectangle scissorArea)
            implements PictureInPictureRenderState {
        @Override public @Nullable ScreenRectangle bounds() {
            return PictureInPictureRenderState.getBounds(x0,y0,x1,y1,scissorArea);
        }
    }
}
