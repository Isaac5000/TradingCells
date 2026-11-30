package com.cosmocraft.trading_cells.feature.quarry.adapters.input;

import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.WOOD_SPEED;
import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.STONE_SPEED;
import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.IRON_SPEED;
import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.DIAMOND_SPEED;
import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.weightsFrom;

import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryKind;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryUpgradeTier;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;

/** Fixed material definitions, independent of tag discovery, reload and random selection. */
final class QuarryVanillaMaterials {
    private static final String MINECRAFT = "minecraft";
    static final QuarryMaterialDefinition DEEP_DEEPSLATE = definition(
            "deep_deepslate",
            QuarryKind.OVERWORLD,
            QuarryUpgradeTier.DIAMOND,
            WOOD_SPEED,
            weights(0, 0, 0, 0, 0, 0),
            1,
            4,
            "minecraft:cobbled_deepslate",
            "minecraft:deepslate",
            null,
            false,
            true,
            false,
            false,
            MINECRAFT,
            QuarryMaterialDefinition.Pool.NORMAL
    );
    static final QuarryMaterialDefinition DEEP_TUFF = definition(
            "deep_tuff",
            QuarryKind.OVERWORLD,
            QuarryUpgradeTier.DIAMOND,
            WOOD_SPEED,
            weights(0, 0, 0, 0, 0, 0),
            1,
            4,
            "minecraft:tuff",
            "minecraft:tuff",
            null,
            false,
            true,
            false,
            false,
            MINECRAFT,
            QuarryMaterialDefinition.Pool.NORMAL
    );
    private QuarryVanillaMaterials() {
    }

    static List<QuarryMaterialDefinition> create() {
        List<QuarryMaterialDefinition> definitions = new ArrayList<>();
        definitions.add(vanilla("stone", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weights(4800, 3800, 3400, 3100, 3100, 2000), 1, 4,
                "minecraft:cobblestone", "minecraft:stone", null, false, true));
        definitions.add(vanilla("granite", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weights(1400, 1000, 900, 800, 800, 400), 1, 4,
                "minecraft:granite", "minecraft:granite", null, false, true));
        definitions.add(vanilla("diorite", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weights(1400, 1000, 900, 800, 800, 400), 1, 4,
                "minecraft:diorite", "minecraft:diorite", null, false, true));
        definitions.add(vanilla("andesite", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weights(1400, 1000, 900, 800, 800, 400), 1, 4,
                "minecraft:andesite", "minecraft:andesite", null, false, true));
        definitions.add(vanilla("tuff", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weights(500, 500, 500, 500, 500, 400), 1, 4,
                "minecraft:tuff", "minecraft:tuff", null, false, true));
        definitions.add(vanilla("calcite", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weights(300, 200, 200, 200, 200, 200), 1, 3,
                "minecraft:calcite", "minecraft:calcite", null, false, true));
        definitions.add(vanilla("dripstone_block", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weights(200, 100, 100, 100, 100, 200), 1, 3,
                "minecraft:dripstone_block", "minecraft:dripstone_block", null, false, true));
        definitions.add(vanillaOre("coal", QuarryUpgradeTier.COPPER, WOOD_SPEED,
                weights(0, 1200, 1000, 900, 800, 1200), 1, 3,
                "minecraft:coal", "minecraft:coal_ore", "minecraft:deepslate_coal_ore"));
        definitions.add(vanillaOre("copper", QuarryUpgradeTier.COPPER, STONE_SPEED,
                weights(0, 1200, 1000, 900, 800, 1200), 2, 5,
                "minecraft:raw_copper", "minecraft:copper_ore", "minecraft:deepslate_copper_ore"));
        definitions.add(vanillaOre("iron", QuarryUpgradeTier.IRON, STONE_SPEED,
                weights(0, 0, 1100, 1000, 900, 1400), 1, 3,
                "minecraft:raw_iron", "minecraft:iron_ore", "minecraft:deepslate_iron_ore"));
        definitions.add(vanillaOre("gold", QuarryUpgradeTier.GOLD, IRON_SPEED,
                weights(0, 0, 0, 300, 300, 600), 1, 2,
                "minecraft:raw_gold", "minecraft:gold_ore", "minecraft:deepslate_gold_ore"));
        definitions.add(vanillaOre("lapis", QuarryUpgradeTier.GOLD, STONE_SPEED,
                weights(0, 0, 0, 300, 300, 500), 4, 9,
                "minecraft:lapis_lazuli", "minecraft:lapis_ore", "minecraft:deepslate_lapis_ore"));
        definitions.add(vanillaOre("redstone", QuarryUpgradeTier.GOLD, IRON_SPEED,
                weights(0, 0, 0, 300, 400, 700), 4, 8,
                "minecraft:redstone", "minecraft:redstone_ore", "minecraft:deepslate_redstone_ore"));
        definitions.add(vanillaOre("diamond", QuarryUpgradeTier.DIAMOND, IRON_SPEED,
                weights(0, 0, 0, 0, 150, 300), 1, 1,
                "minecraft:diamond", "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore"));
        definitions.add(vanillaOre("emerald", QuarryUpgradeTier.NETHERITE, IRON_SPEED,
                weights(0, 0, 0, 0, 0, 100), 1, 1,
                "minecraft:emerald", "minecraft:emerald_ore", "minecraft:deepslate_emerald_ore"));

        definitions.add(vanilla("terrain_dirt", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:dirt", "minecraft:dirt", null, false, false));
        definitions.add(vanilla("terrain_grass_block", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:dirt", "minecraft:grass_block", null, false, false));
        definitions.add(vanilla("terrain_gravel", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:gravel", "minecraft:gravel", null, false, false));
        definitions.add(vanilla("terrain_sand", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:sand", "minecraft:sand", null, false, false));
        definitions.add(vanilla("terrain_sandstone", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:sandstone", "minecraft:sandstone", null, false, false));
        definitions.add(vanilla("terrain_red_sand", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:red_sand", "minecraft:red_sand", null, false, false));
        definitions.add(vanilla("terrain_red_sandstone", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:red_sandstone", "minecraft:red_sandstone", null, false, false));
        definitions.add(vanilla("terrain_terracotta", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:terracotta", "minecraft:terracotta", null, false, false));
        definitions.add(vanilla("terrain_coarse_dirt", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:coarse_dirt", "minecraft:coarse_dirt", null, false, false));
        definitions.add(vanilla("terrain_podzol", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:dirt", "minecraft:podzol", null, false, false));
        definitions.add(vanilla("terrain_mycelium", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:dirt", "minecraft:mycelium", null, false, false));
        definitions.add(vanilla("terrain_mud", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:mud", "minecraft:mud", null, false, false));
        definitions.add(vanilla("terrain_clay", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:clay_ball", "minecraft:clay", null, false, false));
        definitions.add(vanilla("terrain_snow_block", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:snow_block", "minecraft:snow_block", null, false, false));
        definitions.add(vanilla("terrain_moss_block", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:moss_block", "minecraft:moss_block", null, false, false));
        definitions.add(vanilla("terrain_end_stone", QuarryKind.OVERWORLD, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:end_stone", "minecraft:end_stone", null, false, false));
        definitions.add(vanilla("terrain_soul_sand", QuarryKind.NETHER, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:soul_sand", "minecraft:soul_sand", null, false, false));
        definitions.add(vanilla("terrain_soul_soil", QuarryKind.NETHER, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:soul_soil", "minecraft:soul_soil", null, false, false));
        definitions.add(vanilla("terrain_gravel_nether", QuarryKind.NETHER, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:gravel", "minecraft:gravel", null, false, false));
        definitions.add(vanilla("terrain_crimson_nylium", QuarryKind.NETHER, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:netherrack", "minecraft:crimson_nylium", null, false, false));
        definitions.add(vanilla("terrain_warped_nylium", QuarryKind.NETHER, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:netherrack", "minecraft:warped_nylium", null, false, false));
        definitions.add(vanilla("terrain_nether_wart_block", QuarryKind.NETHER, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:nether_wart_block", "minecraft:nether_wart_block", null, false, false));
        definitions.add(vanilla("terrain_warped_wart_block", QuarryKind.NETHER, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weightsFrom(QuarryUpgradeTier.NONE, 1_000), 1, 4,
                "minecraft:warped_wart_block", "minecraft:warped_wart_block", null, false, false));

        definitions.add(vanilla("netherrack", QuarryKind.NETHER, QuarryUpgradeTier.NONE, WOOD_SPEED,
                weights(10000, 8500, 6800, 6000, 4800, 4795), 1, 4,
                "minecraft:netherrack", "minecraft:netherrack", null, false, true));
        definitions.add(vanilla("nether_quartz", QuarryKind.NETHER, QuarryUpgradeTier.COPPER, WOOD_SPEED,
                weights(0, 1500, 1200, 1200, 2000, 2000), 1, 4,
                "minecraft:quartz", "minecraft:nether_quartz_ore", null, true, false));
        definitions.add(vanilla("basalt", QuarryKind.NETHER, QuarryUpgradeTier.IRON, WOOD_SPEED,
                weights(0, 0, 700, 700, 600, 600), 1, 3,
                "minecraft:basalt", "minecraft:basalt", null, false, true));
        definitions.add(vanilla("blackstone", QuarryKind.NETHER, QuarryUpgradeTier.IRON, WOOD_SPEED,
                weights(0, 0, 700, 700, 600, 600), 1, 3,
                "minecraft:blackstone", "minecraft:blackstone", null, false, true));
        definitions.add(vanilla("magma_block", QuarryKind.NETHER, QuarryUpgradeTier.IRON, WOOD_SPEED,
                weights(0, 0, 600, 600, 700, 700), 1, 1,
                "minecraft:magma_block", "minecraft:magma_block", null, false, true));
        definitions.add(vanilla("nether_gold", QuarryKind.NETHER, QuarryUpgradeTier.GOLD, WOOD_SPEED,
                weights(0, 0, 0, 800, 1300, 1300), 2, 6,
                "minecraft:gold_nugget", "minecraft:nether_gold_ore", null, true, false));
        definitions.add(definition(
                "ancient_debris",
                QuarryKind.NETHER,
                QuarryUpgradeTier.NETHERITE,
                DIAMOND_SPEED,
                weights(0, 0, 0, 0, 0, 5),
                1,
                1,
                "minecraft:ancient_debris",
                "minecraft:ancient_debris",
                null,
                false,
                false,
                false,
                false,
                MINECRAFT,
                QuarryMaterialDefinition.Pool.PROTECTED_RARE
        ));
        return List.copyOf(definitions);
    }

    private static QuarryMaterialDefinition vanillaOre(
            String id,
            QuarryUpgradeTier tier,
            double speed,
            List<Integer> weights,
            int minimum,
            int maximum,
            String normal,
            String silk,
            String deep
    ) {
        return vanilla(id, QuarryKind.OVERWORLD, tier, speed, weights, minimum, maximum,
                normal, silk, deep, true, false);
    }

    private static QuarryMaterialDefinition vanilla(
            String id,
            QuarryKind kind,
            QuarryUpgradeTier tier,
            double speed,
            List<Integer> weights,
            int minimum,
            int maximum,
            String normal,
            String silk,
            String deep,
            boolean fortune,
            boolean rock
    ) {
        return definition(
                id,
                kind,
                tier,
                speed,
                weights,
                minimum,
                maximum,
                normal,
                silk,
                deep,
                fortune,
                rock,
                false,
                false,
                MINECRAFT,
                QuarryMaterialDefinition.Pool.NORMAL
        );
    }

    private static QuarryMaterialDefinition definition(
            String id,
            QuarryKind kind,
            QuarryUpgradeTier tier,
            double speed,
            List<Integer> weights,
            int minimum,
            int maximum,
            String normal,
            String silk,
            String deep,
            boolean fortune,
            boolean rock,
            boolean dynamic,
            boolean blockLoot,
            String sourceMod,
            QuarryMaterialDefinition.Pool pool
    ) {
        return new QuarryMaterialDefinition(
                Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, id),
                kind,
                tier,
                speed,
                weights,
                minimum,
                maximum,
                Identifier.parse(normal),
                Identifier.parse(silk),
                deep == null ? null : Identifier.parse(deep),
                fortune,
                rock,
                dynamic,
                blockLoot,
                sourceMod,
                pool
        );
    }

    private static List<Integer> weights(int none, int copper, int iron, int gold, int diamond, int netherite) {
        return List.of(none, copper, iron, gold, diamond, netherite);
    }

}
