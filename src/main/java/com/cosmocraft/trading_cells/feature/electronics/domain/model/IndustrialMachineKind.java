package com.cosmocraft.trading_cells.feature.electronics.domain.model;

/** Stable block identifiers and nominal active processing budgets. */
public enum IndustrialMachineKind {
    PRESS("industrial_press", 20, 40),
    REFINERY("material_refinery", 40, 100),
    LITHOGRAPHY("lithography_machine", 80, 200),
    ASSEMBLER("electronics_assembler", 120, 100),
    SYNTHESIZER("quantum_synthesizer", 256, 400);

    private final String id;
    private final int fePerTick;
    private final int durationTicks;

    IndustrialMachineKind(String id, int fePerTick, int durationTicks) {
        this.id = id;
        this.fePerTick = fePerTick;
        this.durationTicks = durationTicks;
    }

    public boolean animated() { return this == PRESS || this == REFINERY || this == LITHOGRAPHY || this == ASSEMBLER || this == SYNTHESIZER; }

    public String id() { return id; }
    public int fePerTick() { return fePerTick; }
    public int durationTicks() { return durationTicks; }
}
