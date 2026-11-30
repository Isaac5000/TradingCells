package com.cosmocraft.trading_cells.feature.electronics.domain.model;

/** Transient presentation state. Server owns progress; the client evaluates it on demand. */
public record IndustrialMotion(Mode mode, long startTick, int stoppedProgress) {
    public enum Mode {
        IDLE, RUNNING, PAUSED, BLOCKED, UNPOWERED;

        public static Mode decode(String value) {
            return switch (value) {
                case "RUNNING" -> RUNNING;
                case "PAUSED" -> PAUSED;
                case "BLOCKED" -> BLOCKED;
                case "UNPOWERED" -> UNPOWERED;
                default -> IDLE;
            };
        }
    }

    public static final IndustrialMotion REST = new IndustrialMotion(Mode.IDLE, 0, 0);
    public static final int CYCLE_TICKS = IndustrialMachineKind.PRESS.durationTicks();
    public static final float STROKE_UNITS = 3.0F;

    public boolean running() {
        return mode == Mode.RUNNING;
    }

    public IndustrialMotion reconcile(Mode next, long gameTick, int progress, int duration) {
        if (next != Mode.RUNNING) {
            int stopped = next == Mode.IDLE ? 0 : progress;
            return mode == next && stoppedProgress == stopped ? this
                    : next == Mode.IDLE ? REST : new IndustrialMotion(next, 0, stopped);
        }
        long anchor = gameTick - progress;
        return running() && Math.floorMod(anchor - startTick, duration) == 0 ? this
                : new IndustrialMotion(next, anchor, 0);
    }

    private float phase(long gameTick, float partialTick, int duration) {
        return running() ? (Math.floorMod(gameTick - startTick, duration)
                + Math.clamp(partialTick, 0, 1)) / duration
                : Math.clamp(stoppedProgress / (float) duration, 0, 1);
    }

    public float extension(long gameTick, float partialTick) {
        if (!running()) {
            return 0;
        }
        float phase = phase(gameTick, partialTick, CYCLE_TICKS);
        if (phase < 0.4F) {
            return STROKE_UNITS * smooth(phase / 0.4F);
        }
        if (phase < 0.5F) {
            return STROKE_UNITS;
        }
        if (phase < 0.9F) {
            return STROKE_UNITS * (1 - smooth((phase - 0.5F) / 0.4F));
        }
        return 0;
    }

    /** Recipe phase for the thermal extractor, including a frozen pause. */
    public float refineryPhase(long gameTick, float partialTick) {
        return phase(gameTick, partialTick, IndustrialMachineKind.REFINERY.durationTicks());
    }

    /** Normalized lithography phase, frozen at the authoritative progress when stopped. */
    public float lithographyPhase(long gameTick, float partialTick) {
        return phase(gameTick, partialTick, IndustrialMachineKind.LITHOGRAPHY.durationTicks());
    }

    public float assemblerPhase(long gameTick, float partialTick) {
        return phase(gameTick, partialTick, IndustrialMachineKind.ASSEMBLER.durationTicks());
    }

    public float synthesizerPhase(long gameTick, float partialTick) {
        return phase(gameTick, partialTick, IndustrialMachineKind.SYNTHESIZER.durationTicks());
    }

    private static float smooth(float value) {
        return value * value * (3 - 2 * value);
    }
}
