package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;

import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineBlock;
import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineBlockEntity;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMotion;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.RefineryMotion;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.LithographyMotion;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.AssemblerMotion;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.SynthesizerMotion;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Shared native renderer; fixed models omit only the permanently rendered moving assemblies. */
public final class IndustrialMachineRenderer
        implements BlockEntityRenderer<IndustrialMachineBlockEntity, IndustrialMachineRenderer.State> {
    private static final int ANIMATION_DISTANCE = 32;
    private static final RenderType PRESS_METAL = RenderTypes.entitySolid(Identifier.fromNamespaceAndPath(
            "trading_cells", "textures/block/electronics/press_moving.png"));

    private static final RenderType REFINERY_METAL = RenderTypes.entitySolid(Identifier.fromNamespaceAndPath(
            "trading_cells", "textures/block/electronics/refinery_moving.png"));

    private static final RenderType LITHOGRAPHY_METAL = RenderTypes.entitySolid(Identifier.fromNamespaceAndPath(
            "trading_cells", "textures/block/electronics/lithography_moving.png"));

    private static final RenderType ASSEMBLER_METAL = RenderTypes.entitySolid(Identifier.fromNamespaceAndPath(
            "trading_cells", "textures/block/electronics/assembler_moving.png"));

    private static final RenderType SYNTHESIZER_METAL = RenderTypes.entitySolid(Identifier.fromNamespaceAndPath(
            "trading_cells", "textures/block/electronics/synthesizer_moving.png"));

    private static final RenderType LITHOGRAPHY_LIGHT = RenderTypes.entityTranslucentEmissive(
            Identifier.fromNamespaceAndPath("trading_cells", "textures/block/electronics/lithography_moving.png"));
    private static final int OPTICAL_LIGHT = 0x00F000F0;
    private static final float BEAM_CORE_WIDTH = 0.125F;
    private static final float BEAM_HALO_WIDTH = 0.4375F;

    public IndustrialMachineRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public boolean shouldRender(IndustrialMachineBlockEntity machine, Vec3 camera) {
        // Frustum and loaded-chunk selection are performed by the native dispatcher.
        // Do not distance-cull the head independently of its static chassis.
        return machine.getBlockState().getBlock() instanceof IndustrialMachineBlock block
                && block.kind().animated();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(IndustrialMachineBlockEntity machine, State state, float partialTicks,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(machine, state, partialTicks, cameraPosition, breaking);
        state.facing = machine.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        var level = machine.getLevel();
        state.kind = ((IndustrialMachineBlock) machine.getBlockState().getBlock()).kind();
        state.extension = 0;
        state.refineryPhase = 0;
        state.lithographyPhase = 0;
        state.assemblerPhase = 0;
        state.synthesizerPhase = 0;
        state.mode = machine.motion().mode();
        if (level != null) {
            // The chamber is open at the front; sampling only the opaque machine
            // position may produce zero light even in broad daylight.
            state.lightCoords = LightCoordsUtil.max(state.lightCoords,
                    LightCoordsUtil.getLightCoords(level, machine.getBlockPos().relative(state.facing)));
            boolean nearby = Vec3.atCenterOf(machine.getBlockPos()).closerThan(cameraPosition, ANIMATION_DISTANCE);
            if (nearby) {
                if (state.kind == IndustrialMachineKind.PRESS && machine.motion().running()) {
                    state.extension = machine.motion().extension(level.getGameTime(), partialTicks);
                } else if (state.kind == IndustrialMachineKind.REFINERY) {
                    state.refineryPhase = machine.motion().refineryPhase(level.getGameTime(), partialTicks);
                } else if (state.kind == IndustrialMachineKind.LITHOGRAPHY) {
                    state.lithographyPhase = machine.motion().lithographyPhase(level.getGameTime(), partialTicks);
                } else if (state.kind == IndustrialMachineKind.ASSEMBLER) {
                    state.assemblerPhase = machine.motion().assemblerPhase(level.getGameTime(), partialTicks);
                } else if (state.kind == IndustrialMachineKind.SYNTHESIZER) {
                    state.synthesizerPhase = machine.motion().synthesizerPhase(level.getGameTime(), partialTicks);
                }
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        try {
            pose.translate(0.5F, 0, 0.5F);
            pose.rotate(Axis.YP.rotationDegrees(180.0F - state.facing.toYRot()));
            pose.translate(-0.5F, 0, -0.5F);
            if (state.kind == IndustrialMachineKind.PRESS) {
                pose.translate(0, -state.extension / 16, 0);
                collector.submitModelPart(PressMovingGeometry.HEAD, pose, PRESS_METAL,
                        state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            } else if (state.kind == IndustrialMachineKind.REFINERY) {
                collector.submitModelPart(RefineryMovingGeometry.INDICATOR, pose, REFINERY_METAL,
                        state.lightCoords, OverlayTexture.NO_OVERLAY, null, indicatorColor(state.mode));
                submitRefinery(state, pose, collector);
            } else if (state.kind == IndustrialMachineKind.LITHOGRAPHY) {
                submitLithography(state, pose, collector);
            } else if (state.kind == IndustrialMachineKind.ASSEMBLER) {
                submitAssembler(state, pose, collector);
            } else if (state.kind == IndustrialMachineKind.SYNTHESIZER) {
                submitSynthesizer(state, pose, collector);
            }
        } finally {
            pose.popPose();
        }
    }

    private static void submitSynthesizer(State state, PoseStack pose, SubmitNodeCollector collector) {
        float phase = state.synthesizerPhase;
        float field = state.mode == IndustrialMotion.Mode.RUNNING ? SynthesizerMotion.field(phase) : 0;
        int fieldTint = thermalTint(field, 105, 90, 155, 255, 250, 255);
        // Keep the core readable even when the field is discharged or the machine pauses.
        int coreTint = thermalTint(field, 220, 207, 245, 255, 255, 255);
        // Opaque, pre-authored surfaces only; packed full light does not illuminate the world.
        // Shared prebuilt variants: no extra submissions or per-frame mesh construction.
        ModelPart fieldMesh = SynthesizerMotion.dischargeVisible(field)
                ? SynthesizerMovingGeometry.FIELD_SURGE
                : SynthesizerMotion.beamVisible(field)
                        ? SynthesizerMovingGeometry.FIELD_ACTIVE : SynthesizerMovingGeometry.FIELD;
        collector.submitModelPart(fieldMesh, pose, SYNTHESIZER_METAL,
                OPTICAL_LIGHT, OverlayTexture.NO_OVERLAY, null, fieldTint);
        pose.pushPose();
        try {
            if (phase != 0) {
                pose.translate(.5F, (5 + SynthesizerMotion.lift(phase)) / 16, .5F);
                pose.rotate(Axis.YP.rotationDegrees(SynthesizerMotion.rotationDegrees(phase)));
                pose.translate(-.5F, -5F / 16, -.5F);
            }
            // A single full-size core lands on the lower ring; no premature exchange.
            collector.submitModelPart(SynthesizerMovingGeometry.CORE, pose, SYNTHESIZER_METAL,
                    OPTICAL_LIGHT, OverlayTexture.NO_OVERLAY, null, coreTint);
        } finally {
            pose.popPose();
        }
    }

    private static void submitAssembler(State state, PoseStack pose, SubmitNodeCollector collector) {
        float phase = state.assemblerPhase;
        long headPose = AssemblerMotion.headPose(phase);
        float x = AssemblerMotion.poseX(headPose);
        float extension = AssemblerMotion.poseExtension(headPose);
        float lift = AssemblerMotion.boardLift(phase);
        submitAssemblyPart(AssemblerMovingGeometry.INDICATOR, pose, collector, state, indicatorColor(state.mode));
        submitAssemblyPart(AssemblerMovingGeometry.HEAT, pose, collector, state,
                thermalTint(state.mode == IndustrialMotion.Mode.RUNNING ? AssemblerMotion.heat(phase) : 0,
                        73, 128, 139, 255, 145, 55));

        pose.pushPose();
        try {
            pose.translate((x - 8) / 16, 0, 0);
            submitAssemblyPart(AssemblerMovingGeometry.HEAD, pose, collector, state, 0xFFFFFFFF);
            pose.pushPose();
            try {
                pose.translate(0, 10F / 16, 0);
                pose.scale(1, 1 + extension, 1);
                pose.translate(0, -10F / 16, 0);
                submitAssemblyPart(AssemblerMovingGeometry.STEM, pose, collector, state, 0xFFFFFFFF);
            } finally {
                pose.popPose();
            }
            pose.translate(0, -extension / 16, 0);
            submitAssemblyPart(AssemblerMovingGeometry.TIP, pose, collector, state, 0xFFFFFFFF);
        } finally {
            pose.popPose();
        }

        if (AssemblerMotion.carrying(phase)) {
            submitAssemblyChip(x, 1 - extension, 0, pose, collector, state);
        }
        float feedOffset = AssemblerMotion.feedOffset(phase);
        if (AssemblerMotion.leftFeed(phase)) {
            submitAssemblyChip(4.5F, 0, feedOffset, pose, collector, state);
        }
        if (AssemblerMotion.rightFeed(phase)) {
            submitAssemblyChip(11.5F, 0, feedOffset, pose, collector, state);
        }
        if (lift > -2) {
            pose.pushPose();
            try {
                // Board and mounted parts share the same transfer transform.
                if (lift != 0) {
                    pose.translate(0, 5.5F / 16, 0);
                    pose.scale(1, 1 + lift / 2, 1);
                    pose.translate(0, -5.5F / 16, 0);
                }
                submitAssemblyPart(AssemblerMovingGeometry.BOARD, pose, collector, state, 0xFFFFFFFF);
                if (AssemblerMotion.leftPlaced(phase)) {
                    submitAssemblyChip(6.5F, 0, 0, pose, collector, state);
                }
                if (AssemblerMotion.rightPlaced(phase)) {
                    submitAssemblyChip(9.5F, 0, 0, pose, collector, state);
                }
            } finally {
                pose.popPose();
            }
        }
    }

    private static void submitAssemblyChip(float centerX, float offsetY, float offsetZ, PoseStack pose,
                                           SubmitNodeCollector collector, State state) {
        pose.pushPose();
        try {
            pose.translate((centerX - 6.5F) / 16, offsetY / 16, offsetZ / 16);
            submitAssemblyPart(AssemblerMovingGeometry.CHIP, pose, collector, state, 0xFFFFFFFF);
        } finally {
            pose.popPose();
        }
    }

    private static void submitAssemblyPart(ModelPart part, PoseStack pose, SubmitNodeCollector collector,
                                           State state, int tint) {
        collector.submitModelPart(part, pose, ASSEMBLER_METAL, state.lightCoords,
                OverlayTexture.NO_OVERLAY, null, tint);
    }

    private static void submitLithography(State state, PoseStack pose, SubmitNodeCollector collector) {
        float phase = state.lithographyPhase;
        float exposure = state.mode == IndustrialMotion.Mode.RUNNING ? LithographyMotion.exposure(phase) : 0;
        collector.submitModelPart(LithographyMovingGeometry.INDICATOR, pose, LITHOGRAPHY_METAL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, null, indicatorColor(state.mode));
        pose.pushPose();
        try {
            pose.translate(LithographyMotion.stageX(phase) / 16, 0, LithographyMotion.stageZ(phase) / 16);
            collector.submitModelPart(LithographyMovingGeometry.STAGE, pose, LITHOGRAPHY_METAL,
                    state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            float lift = LithographyMotion.waferLift(phase);
            // The exchange is occluded by the opaque stage; do not submit a
            // coplanar wafer while its upper surface is flush with the stage.
            if (lift > -0.5F) {
                pose.translate(0, (2.5F + lift) / 16, 0);
                pose.scale(1, 0.5F, 1);
                ModelPart wafer = switch (LithographyMotion.patternStage(phase)) {
                    case 1 -> LithographyMovingGeometry.PATTERN_1;
                    case 2 -> LithographyMovingGeometry.PATTERN_2;
                    case 3 -> LithographyMovingGeometry.PATTERN_3;
                    case 4 -> LithographyMovingGeometry.PATTERN_4;
                    default -> LithographyMovingGeometry.WAFER;
                };
                collector.submitModelPart(wafer, pose, LITHOGRAPHY_METAL,
                        state.lightCoords, OverlayTexture.NO_OVERLAY, null,
                        thermalTint(exposure, 240, 240, 245, 235, 224, 255));
            }
        } finally {
            pose.popPose();
        }
        if (exposure > 0.001F) {
            submitOpticalBeam(pose, collector, BEAM_HALO_WIDTH, exposure, 0xB994FF, 24);
            submitOpticalBeam(pose, collector, BEAM_CORE_WIDTH, exposure, 0xFFFFFF, 235);
            // The focal point stays under the fixed lens, while the wafer moves.
            // It is a single horizontal quad just above the wafer surface.
            collector.submitModelPart(LithographyMovingGeometry.APERTURE, pose, LITHOGRAPHY_LIGHT,
                    OPTICAL_LIGHT, OverlayTexture.NO_OVERLAY, null, opticalTint(0xF4E8FF, 240, exposure));
            pose.pushPose();
            try {
                pose.translate(0, -0.5F / 16, 0);
                collector.submitModelPart(LithographyMovingGeometry.SPOT, pose, LITHOGRAPHY_LIGHT,
                        OPTICAL_LIGHT, OverlayTexture.NO_OVERLAY, null, opticalTint(0xF4E8FF, 224, exposure));
            } finally {
                pose.popPose();
            }
        }
    }

    private static void submitOpticalBeam(PoseStack pose, SubmitNodeCollector collector,
                                          float width, float exposure, int rgb, int alpha) {
        pose.pushPose();
        try {
            pose.translate(0.5F, 10F / 16, 0.5F);
            pose.scale(width, 1.125F, width);
            pose.translate(-0.5F, -10F / 16, -0.5F);
            collector.submitModelPart(LithographyMovingGeometry.BEAM, pose, LITHOGRAPHY_LIGHT,
                    OPTICAL_LIGHT, OverlayTexture.NO_OVERLAY, null, opticalTint(rgb, alpha, exposure));
        } finally {
            pose.popPose();
        }
    }

    private static int opticalTint(int rgb, int alpha, float exposure) {
        return (Math.round(alpha * exposure) << 24) | rgb;
    }

    private static void submitRefinery(State state, PoseStack pose, SubmitNodeCollector collector) {
        float phase = state.refineryPhase;
        float heat = RefineryMotion.heat(phase);
        int meltTint = thermalTint(heat, 118, 88, 65, 255, 190, 91);
        submitVerticalPart(RefineryMovingGeometry.MELT, 5, 5, RefineryMotion.meltY(phase) - 5,
                state, pose, collector, meltTint);
        int heaterTint = thermalTint(heat, 113, 105, 98, 255, 145, 55);
        collector.submitModelPart(RefineryMovingGeometry.HEATERS, pose, REFINERY_METAL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, null, heaterTint);
        collector.submitModelPart(RefineryMovingGeometry.TEMPERATURE, pose, REFINERY_METAL,
                state.lightCoords, OverlayTexture.NO_OVERLAY, null,
                thermalTint(heat, 86, 153, 161, 255, 184, 65));

        float seedY = RefineryMotion.seedY(phase);
        pose.pushPose();
        try {
            pose.translate(0.5F, 0, 0.5F);
            pose.rotate(Axis.YP.rotationDegrees(RefineryMotion.rotationDegrees(phase)));
            pose.translate(-0.5F, 0, -0.5F);
            float seedHeight = Math.clamp(RefineryMotion.ROOF_Y - seedY, 0, 1);
            if (seedHeight > 0) {
                submitVerticalPart(RefineryMovingGeometry.SEED, 10, seedY, seedHeight, state, pose, collector);
            }
            float rodBottom = seedY + 1;
            if (rodBottom < RefineryMotion.ROOF_Y) {
                submitVerticalPart(RefineryMovingGeometry.ROD, 11, rodBottom,
                        RefineryMotion.ROOF_Y - rodBottom, state, pose, collector);
            }
            float crystalHeight = RefineryMotion.crystalHeight(phase);
            if (crystalHeight > 0) {
                submitVerticalPart(RefineryMovingGeometry.CRYSTAL, 0, RefineryMotion.crystalBottom(phase),
                        crystalHeight, state, pose, collector,
                        thermalTint(RefineryMotion.crystalCooling(phase), 230, 213, 197, 225, 241, 255));
            }
        } finally {
            pose.popPose();
        }
    }

    private static void submitVerticalPart(ModelPart part,
                                           float originalY, float bottomY, float height,
                                           State state, PoseStack pose, SubmitNodeCollector collector) {
        submitVerticalPart(part, originalY, bottomY, height, state, pose, collector, 0xFFFFFFFF);
    }

    private static void submitVerticalPart(ModelPart part, float originalY, float bottomY, float height,
                                           State state, PoseStack pose, SubmitNodeCollector collector, int tint) {
        pose.pushPose();
        try {
            pose.translate(0, bottomY / 16, 0);
            pose.scale(1, height, 1);
            pose.translate(0, -originalY / 16, 0);
            collector.submitModelPart(part, pose, REFINERY_METAL,
                    state.lightCoords, OverlayTexture.NO_OVERLAY, null, tint);
        } finally {
            pose.popPose();
        }
    }

    private static int thermalTint(float phase, int r0, int g0, int b0, int r1, int g1, int b1) {
        return 0xFF000000 | (Math.round(r0 + (r1 - r0) * phase) << 16)
                | (Math.round(g0 + (g1 - g0) * phase) << 8) | Math.round(b0 + (b1 - b0) * phase);
    }

    private static int indicatorColor(IndustrialMotion.Mode mode) {
        return switch (mode) {
            case RUNNING -> 0xFF65E6E5;
            case PAUSED -> 0xFF7098B1;
            case BLOCKED -> 0xFFE5A33F;
            case UNPOWERED -> 0xFF35434A;
            case IDLE -> 0xFF68999D;
        };
    }

    public static final class State extends BlockEntityRenderState {
        private Direction facing = Direction.NORTH;
        private float extension;
        private IndustrialMachineKind kind = IndustrialMachineKind.PRESS;
        private IndustrialMotion.Mode mode = IndustrialMotion.Mode.IDLE;
        private float refineryPhase;
        private float lithographyPhase;
        private float assemblerPhase;
        private float synthesizerPhase;
    }
}
