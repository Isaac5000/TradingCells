package com.cosmocraft.trading_cells.feature.electronics.domain.model;

/** Pick-and-place choreography in model units; no state is accumulated on the client. */
public final class AssemblerMotion {
    private static final float[] TIMES = {0, .08F, .15F, .22F, .32F, .39F, .46F,
            .54F, .61F, .68F, .76F, .82F, .87F, .94F, 1};
    private static final float[] X = {8, 4.5F, 4.5F, 4.5F, 6.5F, 6.5F, 6.5F,
            11.5F, 11.5F, 11.5F, 9.5F, 9.5F, 9.5F, 8, 8};
    private static final float[] EXTENSION = {0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 0};

    private static final long REST_POSE = 0x4100000000000000L; // x=8, extension=0

    private AssemblerMotion() {}

    public static float headX(float phase) {
        return poseX(headPose(phase));
    }

    public static float extension(float phase) {
        return poseExtension(headPose(phase));
    }

    /** One interval lookup for both channels; the rest pose needs no lookup. */
    public static long headPose(float phase) {
        if (phase == 0) {
            return REST_POSE;
        }
        for (int i = 1; i < TIMES.length; i++) {
            if (phase <= TIMES[i]) {
                float f = ease(phase, TIMES[i - 1], TIMES[i]);
                float x = X[i - 1] + (X[i] - X[i - 1]) * f;
                float extension = EXTENSION[i - 1] + (EXTENSION[i] - EXTENSION[i - 1]) * f;
                return ((long) Float.floatToRawIntBits(x) << 32)
                        | (Float.floatToRawIntBits(extension) & 0xffffffffL);
            }
        }
        return REST_POSE;
    }

    public static float poseX(long pose) {
        return Float.intBitsToFloat((int) (pose >>> 32));
    }

    public static float poseExtension(long pose) {
        return Float.intBitsToFloat((int) pose);
    }

    /** Replacement part advances from inside the opaque reel housing. */
    public static float feedOffset(float phase) {
        return phase < .96F ? 0 : 4 * (1 - ease(phase, .96F, 1));
    }

    public static boolean carrying(float phase) {
        return (phase >= .15F && phase < .39F) || (phase >= .61F && phase < .82F);
    }

    public static boolean leftFeed(float phase) {
        return phase < .15F || phase >= .96F;
    }

    public static boolean rightFeed(float phase) {
        return phase < .61F || phase >= .96F;
    }

    public static boolean leftPlaced(float phase) {
        return phase >= .39F && phase < .96F;
    }

    public static boolean rightPlaced(float phase) {
        return phase >= .82F && phase < .96F;
    }

    /** Board and mounted parts pass behind the opaque fixture before the reset. */
    public static float boardLift(float phase) {
        return -2 * ease(phase, .91F, .95F) + 2 * ease(phase, .97F, 1);
    }

    public static float heat(float phase) {
        if (phase < .5F) {
            return ease(phase, .39F, .41F) * (1 - ease(phase, .43F, .46F));
        }
        return ease(phase, .82F, .86F) * (1 - ease(phase, .88F, .91F));
    }

    private static float ease(float phase, float start, float end) {
        float t = Math.clamp((phase - start) / (end - start), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
