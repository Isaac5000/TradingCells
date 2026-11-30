package com.cosmocraft.trading_cells.feature.quarry.adapters.input;

/** Compact, five-row layout without changing the persistent inventory slot indices. */
public final class VillagerQuarryMenuLayout {
    public static final int ATLAS_WIDTH = 512;
    public static final int ATLAS_HEIGHT = 256;
    public static final int WIDTH = 348;
    public static final int HEIGHT = 204;

    // A single source of truth for the row backgrounds and the actual menu slots.
    // A 26px row and an 18px frame leave exactly 4px above and below.
    public static final int INPUT_ROW_X = 10;
    public static final int INPUT_ROW_FIRST_Y = 26;
    public static final int INPUT_ROW_STEP = 28;
    public static final int INPUT_ROW_WIDTH = 103;
    public static final int INPUT_ROW_HEIGHT = 26;
    public static final int INPUT_ICON_COLUMN_WIDTH = 30;
    public static final int SLOT_FRAME_SIZE = 18;
    public static final int SLOT_ITEM_INSET = 1;

    public static int inputRowY(int row) {
        return INPUT_ROW_FIRST_Y + row * INPUT_ROW_STEP;
    }

    public static int inputSlotY(int row) {
        return inputRowY(row) + (INPUT_ROW_HEIGHT - SLOT_FRAME_SIZE) / 2 + SLOT_ITEM_INSET;
    }

    private static final int INPUT_SLOT_X = INPUT_ROW_X
            + (INPUT_ICON_COLUMN_WIDTH - SLOT_FRAME_SIZE) / 2 + SLOT_ITEM_INSET;

    public static final int PICKAXE_SLOT_X = INPUT_SLOT_X;
    public static final int PICKAXE_SLOT_Y = inputSlotY(0);
    public static final int WORKER_SLOT_X = INPUT_SLOT_X;
    public static final int WORKER_SLOT_Y = inputSlotY(1);
    public static final int BIOME_ESSENCE_SLOT_X = INPUT_SLOT_X;
    public static final int BIOME_ESSENCE_SLOT_Y = inputSlotY(2);
    public static final int UPGRADE_SLOT_X = INPUT_SLOT_X;
    public static final int UPGRADE_SLOT_Y = inputSlotY(3);
    public static final int SPEED_SLOT_X = INPUT_SLOT_X;
    public static final int SPEED_SLOT_Y = inputSlotY(4);

    public static final int OUTPUT_FIRST_X = 152;
    public static final int OUTPUT_FIRST_Y = 49;
    public static final int OUTPUT_COLUMNS = 9;
    public static final int OUTPUT_SPACING = 18;

    public static final int PLAYER_INVENTORY_X = 163;
    public static final int PLAYER_INVENTORY_Y = 124;
    public static final int PLAYER_HOTBAR_Y = 182;

    public static final int EQUIPMENT_X = 143;
    public static final int EQUIPMENT_HEAD_Y = 110;
    public static final int EQUIPMENT_CHEST_Y = 128;
    public static final int EQUIPMENT_LEGS_Y = 146;
    public static final int EQUIPMENT_FEET_Y = 164;
    public static final int EQUIPMENT_OFFHAND_Y = 182;

    private VillagerQuarryMenuLayout() {
    }
}