package com.cosmocraft.trading_cells.feature.electronics.domain.model;

/** Universal synthesis choreography, measured in model units and normalized recipe phase. */
public final class SynthesizerMotion {
    private SynthesizerMotion() {}

    /** Lift first, hold clear of both rings, and land only at the cycle boundary. */
    public static float lift(float phase) {
        return 1.5F * (ease(phase, .08F, .25F) - ease(phase, .90F, 1));
    }

    /** Two whole turns; no rotation during lift or landing. */
    public static float rotationDegrees(float phase) {
        return 720 * ease(phase, .25F, .90F);
    }

    /** Sustained field, two processing pulses and a stronger completion pulse. */
    public static float field(float phase) {
        if (phase <= .05F || phase >= 1) {
            return 0;
        }
        float envelope = ease(phase, .05F, .38F) * (1 - ease(phase, .90F, 1));
        // Pulses do not overlap: evaluate only the active interval.
        float accent = 0;
        if (phase >= .39F && phase < .55F) {
            accent = .34F * pulse(phase, .39F, .47F, .55F);
        } else if (phase >= .59F && phase < .75F) {
            accent = .42F * pulse(phase, .59F, .67F, .75F);
        } else if (phase >= .78F && phase < .94F) {
            accent = .52F * pulse(phase, .78F, .86F, .94F);
        }
        return envelope * (.48F + accent);
    }

    /** Avoid rendering a barely charged beam and all inactive effects. */
    public static boolean beamVisible(float field) {
        return field > .035F;
    }

    /** Only the strongest final pulse crosses this threshold. */
    public static boolean dischargeVisible(float field) {
        return field >= .94F;
    }

    private static float pulse(float phase, float from, float peak, float to) {
        return phase < peak ? ease(phase, from, peak) : 1 - ease(phase, peak, to);
    }

    private static float ease(float phase, float from, float to) {
        float t = Math.clamp((phase - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
