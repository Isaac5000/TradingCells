package com.cosmocraft.trading_cells.feature.mobfarm.adapters.minecraft;

/** Shared inventory geometry for mob farms; feature screens remain independently styled. */
public final class MobFarmMenuLayout {
    public static final int ATLAS_WIDTH = 512;
    public static final int ATLAS_HEIGHT = 256;
    public static final int WIDTH = 348;
    public static final int HEIGHT = 210;
    public static final int PLAYER_INVENTORY_X = 162;
    public static final int PLAYER_INVENTORY_Y = 116;
    public static final int PLAYER_HOTBAR_Y = 174;
    public static final int EQUIPMENT_X = 142;
    public static final int EQUIPMENT_HEAD_Y = 108;
    public static final int EQUIPMENT_CHEST_Y = 126;
    public static final int EQUIPMENT_LEGS_Y = 144;
    public static final int EQUIPMENT_FEET_Y = 162;
    public static final int EQUIPMENT_OFFHAND_Y = 180;

    private MobFarmMenuLayout() {
    }

    public static int itemX(int frameX) {
        return frameX + 1;
    }

    public static int itemY(int frameY) {
        return frameY + 1;
    }
}
