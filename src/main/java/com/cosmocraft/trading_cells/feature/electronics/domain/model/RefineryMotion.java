package com.cosmocraft.trading_cells.feature.electronics.domain.model;

/** Thermal crystallization choreography in north-facing model units (0..16). */
public final class RefineryMotion {
    public static final float MELT_Y = 6;
    public static final float ROOF_Y = 12;
    public static final float REST_SEED_Y = 10;
    private static final float GROWTH_START = 0.25F;
    private static final float GROWTH_END = 0.70F;
    private static final float TRANSFER_START = 0.85F;
    private static final float RETURN_START = 0.95F;
    private static final float FINAL_MELT_Y = 5.5F;
    private static final float LIFTED_SEED_Y = 11;

    private RefineryMotion() {}

    public static float meltY(float phase) {
        return MELT_Y - 0.5F * ease(phase, GROWTH_START, GROWTH_END)
                + 0.5F * ease(phase, RETURN_START, 1);
    }

    public static float seedY(float phase) {
        if (phase < 0.15F) {
            return REST_SEED_Y;
        }
        if (phase < GROWTH_START) {
            return REST_SEED_Y - 4 * ease(phase, 0.15F, GROWTH_START);
        }
        if (phase < GROWTH_END) {
            return MELT_Y + 4 * ease(phase, GROWTH_START, GROWTH_END);
        }
        if (phase < TRANSFER_START) {
            return REST_SEED_Y + ease(phase, GROWTH_END, TRANSFER_START);
        }
        if (phase < RETURN_START) {
            // The real seed continues into the housing; only its visible segment is rendered.
            return LIFTED_SEED_Y + 5.5F * ease(phase, TRANSFER_START, RETURN_START);
        }
        return ROOF_Y - 2 * ease(phase, RETURN_START, 1);
    }

    public static float crystalBottom(float phase) {
        if (phase < GROWTH_END) {
            return meltY(phase);
        }
        if (phase < TRANSFER_START) {
            return FINAL_MELT_Y + ease(phase, GROWTH_END, TRANSFER_START);
        }
        return 6.5F + 5.5F * ease(phase, TRANSFER_START, RETURN_START);
    }

    public static float crystalHeight(float phase) {
        if (phase < GROWTH_START || phase >= RETURN_START) {
            return 0;
        }
        return Math.max(0, Math.min(ROOF_Y, seedY(phase)) - crystalBottom(phase));
    }

    /** Half a turn during growth; the stepped section is rotationally symmetric. */
    public static float rotationDegrees(float phase) {
        return 180 * ease(phase, GROWTH_START, GROWTH_END)
                * (1 - ease(phase, RETURN_START, 1));
    }

    public static float heat(float phase) {
        return ease(phase, 0, 0.15F) * (1 - ease(phase, GROWTH_END, TRANSFER_START));
    }

    public static float crystalCooling(float phase) {
        return ease(phase, GROWTH_END, TRANSFER_START);
    }

    private static float ease(float phase, float start, float end) {
        float t = Math.clamp((phase - start) / (end - start), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
