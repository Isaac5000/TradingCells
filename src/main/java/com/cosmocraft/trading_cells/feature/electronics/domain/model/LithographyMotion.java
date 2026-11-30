package com.cosmocraft.trading_cells.feature.electronics.domain.model;

/** Pure client choreography for the optical stage. Offsets are in model units. */
public final class LithographyMotion {
    private static final float EXPOSURE_START = 0.20F;
    private static final float EXPOSURE_END = 0.70F;

    private LithographyMotion() {}

    public static float stageX(float phase) {
        if (phase < EXPOSURE_START) {
            return -ease(phase, 0, EXPOSURE_START);
        }
        if (phase < 0.45F) {
            return -1 + 2 * ease(phase, EXPOSURE_START, 0.45F);
        }
        if (phase < EXPOSURE_END) {
            return 1 - ease(phase, 0.45F, EXPOSURE_END);
        }
        return 0;
    }

    public static float stageZ(float phase) {
        if (phase < EXPOSURE_START) {
            return 0;
        }
        if (phase < EXPOSURE_END) {
            return -ease(phase, EXPOSURE_START, 0.45F)
                    + 2 * ease(phase, 0.45F, EXPOSURE_END);
        }
        return 1 - ease(phase, EXPOSURE_END, 0.85F);
    }

    /** Smoothly starts and stops the optical effect, never changes world lighting. */
    public static float exposure(float phase) {
        return ease(phase, EXPOSURE_START, 0.24F)
                * (1 - ease(phase, 0.66F, EXPOSURE_END));
    }

    /** Four cumulative exposures; swap to the raw wafer only while hidden. */
    public static int patternStage(float phase) {
        if (phase < 0.32F || phase >= 0.94F) {
            return 0;
        }
        if (phase < 0.44F) {
            return 1;
        }
        if (phase < 0.56F) {
            return 2;
        }
        if (phase < EXPOSURE_END) {
            return 3;
        }
        return 4;
    }

    public static float waferLift(float phase) {
        return -0.5F * ease(phase, 0.85F, 0.93F)
                + 0.5F * ease(phase, 0.95F, 1);
    }

    private static float ease(float phase, float start, float end) {
        float t = Math.clamp((phase - start) / (end - start), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
