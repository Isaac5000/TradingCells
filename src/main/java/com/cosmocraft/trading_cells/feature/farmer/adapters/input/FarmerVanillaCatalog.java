package com.cosmocraft.trading_cells.feature.farmer.adapters.input;

import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.GrowthStyle;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.HarvestRule;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.Option;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.SoilKind;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.ToolRequirement;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerCrop;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerYield;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Fixed vanilla crop definitions; FarmerCropCatalog owns discovery and reload. */
final class FarmerVanillaCatalog {
    private static final List<Option> BASE_VILLAGER_OPTIONS = List.of(
            new Option(Items.WHEAT_SEEDS, Blocks.WHEAT, FarmerCrop.WHEAT),
            new Option(Items.CARROT, Blocks.CARROTS, FarmerCrop.CARROT),
            new Option(Items.POTATO, Blocks.POTATOES, FarmerCrop.POTATO),
            new Option(Items.BEETROOT_SEEDS, Blocks.BEETROOTS, FarmerCrop.BEETROOT),
            new Option(Items.PUMPKIN_SEEDS, Blocks.PUMPKIN_STEM, FarmerCrop.PUMPKIN),
            new Option(Items.MELON_SEEDS, Blocks.MELON_STEM, FarmerCrop.MELON),
            new Option(Items.SUGAR_CANE, Blocks.SUGAR_CANE, FarmerCrop.SUGAR_CANE),
            new Option(Items.COCOA_BEANS, Blocks.COCOA, FarmerCrop.COCOA),
            new Option(Items.TORCHFLOWER_SEEDS, Blocks.TORCHFLOWER_CROP, FarmerCrop.TORCHFLOWER),
            new Option(Items.PITCHER_POD, Blocks.PITCHER_CROP, FarmerCrop.PITCHER_PLANT)
    );

    private FarmerVanillaCatalog() {
    }

    static List<Option> create() {
        ArrayList<Option> options = new ArrayList<>(BASE_VILLAGER_OPTIONS);
        addPoisonousPotato(options);

        addTree(options, "oak_sapling", "oak_log", "oak_leaves", true);
        addTree(options, "spruce_sapling", "spruce_log", "spruce_leaves", false);
        addTree(options, "birch_sapling", "birch_log", "birch_leaves", false);
        addTree(options, "jungle_sapling", "jungle_log", "jungle_leaves", false);
        addTree(options, "acacia_sapling", "acacia_log", "acacia_leaves", false);
        addTree(options, "dark_oak_sapling", "dark_oak_log", "dark_oak_leaves", true);
        addTree(options, "cherry_sapling", "cherry_log", "cherry_leaves", false);
        addTree(options, "pale_oak_sapling", "pale_oak_log", "pale_oak_leaves", false);
        addTree(
                options,
                "mangrove_propagule",
                "mangrove_log",
                "mangrove_leaves",
                false,
                "mangrove_roots"
        );
        addTree(options, "azalea", "oak_log", "azalea_leaves", false);
        addTree(options, "flowering_azalea", "oak_log", "flowering_azalea_leaves", false);

        addMushroom(options, "brown_mushroom", "brown_mushroom_block");
        addMushroom(options, "red_mushroom", "red_mushroom_block");
        addCactus(options);
        addMoss(options, false);
        addMoss(options, true);
        addCoral(options, "tube");
        addCoral(options, "brain");
        addCoral(options, "bubble");
        addCoral(options, "fire");
        addCoral(options, "horn");
        addChorus(options);

        addSimplePlants(options, SoilKind.DIRT,
                "bamboo",
                "vine",
                "glow_berries:cave_vines",
                "sweet_berries:sweet_berry_bush",
                "small_dripleaf",
                "big_dripleaf",
                "hanging_roots",
                "lily_pad"
        );
        addSimplePlants(options, SoilKind.SAND,
                "kelp",
                "seagrass",
                "sea_pickle"
        );
        addSimplePlants(options, SoilKind.STONE,
                "glow_lichen"
        );
        addSimplePlants(options, SoilKind.GRASS,
                "short_grass",
                "fern",
                "bush",
                "firefly_bush",
                "dead_bush",
                "leaf_litter",
                "pale_hanging_moss",
                "spore_blossom",
                "pink_petals",
                "wildflowers",
                "short_dry_grass",
                "tall_dry_grass"
        );
        addSimplePlants(options, SoilKind.GRASS,
                "tall_grass",
                "large_fern",
                "sunflower",
                "lilac",
                "rose_bush",
                "peony"
        );
        addSimplePlants(options, SoilKind.GRASS,
                "dandelion",
                "golden_dandelion",
                "poppy",
                "blue_orchid",
                "allium",
                "azure_bluet",
                "red_tulip",
                "orange_tulip",
                "white_tulip",
                "pink_tulip",
                "oxeye_daisy",
                "cornflower",
                "lily_of_the_valley",
                "wither_rose",
                "closed_eyeblossom",
                "open_eyeblossom"
        );
        return List.copyOf(options);
    }

    private static void addPoisonousPotato(List<Option> options) {
        options.add(new Option(
                Items.POISONOUS_POTATO,
                Blocks.POTATOES,
                FarmerCrop.NONE,
                SoilKind.FARMLAND,
                GrowthStyle.NATURAL,
                List.of(new HarvestRule(
                        Items.POISONOUS_POTATO,
                        1,
                        1,
                        FarmerYield.CHANCE_SCALE,
                        0,
                        FarmerYield.CHANCE_SCALE
                ))
        ));
    }

    private static void addTree(
            List<Option> options,
            String saplingPath,
            String logPath,
            String leavesPath,
            boolean dropsApples,
            String... additionalDrops
    ) {
        Item sapling = registeredItem(saplingPath);
        Block saplingBlock = registeredBlock(saplingPath);
        if (sapling == null || saplingBlock == null) {
            return;
        }
        ArrayList<HarvestRule> rules = new ArrayList<>(4 + additionalDrops.length);
        addRule(rules, logPath, 4, 1, FarmerYield.CHANCE_SCALE, 0, FarmerYield.CHANCE_SCALE);
        addRule(rules, leavesPath, 2, 1, 7_500, 0, 7_500);
        addRule(rules, saplingPath, 1, 0, 3_500, 500, 8_500);
        if (dropsApples) {
            addRule(rules, "apple", 1, 0, 1_000, 250, 4_000);
        }
        for (String additionalDrop : additionalDrops) {
            addRule(
                    rules,
                    additionalDrop,
                    2,
                    1,
                    FarmerYield.CHANCE_SCALE,
                    0,
                    FarmerYield.CHANCE_SCALE
            );
        }
        options.add(new Option(
                sapling,
                saplingBlock,
                FarmerCrop.NONE,
                SoilKind.DIRT,
                GrowthStyle.SCALED,
                rules
        ));
    }

    private static void addMushroom(List<Option> options, String mushroomPath, String blockPath) {
        Item mushroom = registeredItem(mushroomPath);
        Block mushroomBlock = registeredBlock(mushroomPath);
        if (mushroom == null || mushroomBlock == null) {
            return;
        }
        ArrayList<HarvestRule> rules = new ArrayList<>(3);
        addSilkTouchRule(
                rules,
                "mushroom_stem",
                2,
                1,
                6_500,
                500,
                9_000
        );
        addSilkTouchRule(rules, blockPath, 2, 1, 6_500, 500, 9_000);
        addRule(
                rules,
                mushroomPath,
                1,
                1,
                FarmerYield.CHANCE_SCALE,
                0,
                FarmerYield.CHANCE_SCALE
        );
        options.add(new Option(
                mushroom,
                mushroomBlock,
                FarmerCrop.NONE,
                SoilKind.PODZOL,
                GrowthStyle.SCALED,
                rules
        ));
    }

    private static void addCactus(List<Option> options) {
        Item cactus = registeredItem("cactus");
        Block cactusBlock = registeredBlock("cactus");
        if (cactus == null || cactusBlock == null) {
            return;
        }
        ArrayList<HarvestRule> rules = new ArrayList<>(2);
        addRule(rules, "cactus", 2, 1, FarmerYield.CHANCE_SCALE, 0, FarmerYield.CHANCE_SCALE);
        addRule(rules, "cactus_flower", 1, 0, 2_500, 500, 7_500);
        options.add(new Option(
                cactus,
                cactusBlock,
                FarmerCrop.NONE,
                SoilKind.SAND,
                GrowthStyle.SCALED,
                rules
        ));
    }

    private static void addMoss(List<Option> options, boolean pale) {
        String mossPath = pale ? "pale_moss_block" : "moss_block";
        Item moss = registeredItem(mossPath);
        Block mossBlock = registeredBlock(mossPath);
        if (moss == null || mossBlock == null) {
            return;
        }
        ArrayList<HarvestRule> rules = new ArrayList<>(1);
        addRule(rules, mossPath, 1, 1, FarmerYield.CHANCE_SCALE, 0, FarmerYield.CHANCE_SCALE);
        options.add(new Option(
                moss,
                mossBlock,
                FarmerCrop.NONE,
                SoilKind.GRASS,
                GrowthStyle.SCALED,
                rules
        ));
        addSimplePlants(options, SoilKind.GRASS, pale ? "pale_moss_carpet" : "moss_carpet");
    }

    private static void addCoral(List<Option> options, String color) {
        String coralPath = color + "_coral";
        String coralBlockPath = coralPath + "_block";
        addSimplePlants(
                options,
                SoilKind.SAND,
                coralBlockPath,
                coralPath,
                coralPath + "_fan"
        );
    }

    private static void addChorus(List<Option> options) {
        Item chorusFlower = registeredItem("chorus_flower");
        Block chorusFlowerBlock = registeredBlock("chorus_flower");
        if (chorusFlower == null || chorusFlowerBlock == null) {
            return;
        }
        ArrayList<HarvestRule> rules = new ArrayList<>(2);
        addRule(rules, "chorus_fruit", 2, 1, 8_000, 250, FarmerYield.CHANCE_SCALE);
        addRule(rules, "chorus_flower", 1, 0, 3_000, 500, 8_500);
        options.add(new Option(
                chorusFlower,
                chorusFlowerBlock,
                FarmerCrop.NONE,
                SoilKind.END_STONE,
                GrowthStyle.SCALED,
                rules
        ));
    }

    private static void addSimplePlants(
            List<Option> options,
            SoilKind soil,
            String... definitions
    ) {
        for (String definition : definitions) {
            String[] paths = definition.split(":", 2);
            String itemPath = paths[0];
            String blockPath = paths.length == 2 ? paths[1] : itemPath;
            Item item = registeredItem(itemPath);
            Block block = registeredBlock(blockPath);
            if (item == null || block == null) {
                continue;
            }
            options.add(new Option(
                    item,
                    block,
                    FarmerCrop.NONE,
                    soil,
                    GrowthStyle.SCALED,
                    List.of(new HarvestRule(
                            item,
                            1,
                            1,
                            FarmerYield.CHANCE_SCALE,
                            0,
                            FarmerYield.CHANCE_SCALE
                    ))
            ));
        }
    }

    private static void addRule(
            List<HarvestRule> rules,
            String itemPath,
            int baseCount,
            int fortuneCount,
            int baseChance,
            int fortuneChance,
            int maximumChance
    ) {
        Item item = registeredItem(itemPath);
        if (item != null) {
            rules.add(new HarvestRule(
                    item,
                    baseCount,
                    fortuneCount,
                    baseChance,
                    fortuneChance,
                    maximumChance
            ));
        }
    }

    private static void addSilkTouchRule(
            List<HarvestRule> rules,
            String itemPath,
            int baseCount,
            int fortuneCount,
            int baseChance,
            int fortuneChance,
            int maximumChance
    ) {
        Item item = registeredItem(itemPath);
        if (item != null) {
            rules.add(new HarvestRule(
                    item,
                    baseCount,
                    fortuneCount,
                    baseChance,
                    fortuneChance,
                    maximumChance,
                    ToolRequirement.SILK_TOUCH
            ));
        }
    }

    private static Item registeredItem(String path) {
        return BuiltInRegistries.ITEM.getOptional(minecraftId(path)).orElse(null);
    }

    private static Block registeredBlock(String path) {
        return BuiltInRegistries.BLOCK.getOptional(minecraftId(path)).orElse(null);
    }

    private static Identifier minecraftId(String path) {
        return Identifier.fromNamespaceAndPath("minecraft", path);
    }

}
