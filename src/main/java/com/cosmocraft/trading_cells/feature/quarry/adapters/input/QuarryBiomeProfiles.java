package com.cosmocraft.trading_cells.feature.quarry.adapters.input;

import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryKind;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * World-local geology. Profiles only sample the biome of the quarry's block; no remote
 * chunks or dimensions are loaded. A future biome essence may select a different profile.
 */
public final class QuarryBiomeProfiles {
    private static final Identifier OVERWORLD = Identifier.withDefaultNamespace("overworld");
    private static final Identifier NETHER = Identifier.withDefaultNamespace("the_nether");
    private static final Identifier END = Identifier.withDefaultNamespace("the_end");
    private static final AtomicReference<Map<Key, Profile>> DATAPACK = new AtomicReference<>(Map.of());
    private static final AtomicInteger REVISION = new AtomicInteger();

    private QuarryBiomeProfiles() { }

    public record Key(Identifier dimension, Identifier biome) { }

    public record Profile(QuarryKind sourceKind, Map<String, Integer> weights,
                          Map<String, Integer> multipliers, boolean strict) {
        public Profile {
            Objects.requireNonNull(sourceKind);
            weights = Map.copyOf(weights);
            multipliers = Map.copyOf(multipliers);
        }
    }

    public static int revision() { return REVISION.get(); }

    public static void replaceDatapackProfiles(Map<Key, Profile> profiles) {
        DATAPACK.set(Map.copyOf(profiles));
        REVISION.incrementAndGet();
    }

    public static @Nullable QuarryKind sourceKind(Identifier dimension, Identifier biome) {
        Profile profile = profile(dimension, biome);
        return profile == null ? null : profile.sourceKind();
    }

    public static int weight(QuarryMaterialDefinition definition, Identifier dimension,
                             Identifier biome, int baseWeight) {
        Profile profile = profile(dimension, biome);
        if (profile == null || definition.kind() != profile.sourceKind() || baseWeight <= 0) {
            return 0;
        }
        String key = definition.id().toString();
        String local = definition.id().getPath();
        Integer absolute = profile.weights().getOrDefault(key, profile.weights().get(local));
        if (absolute != null) {
            return Math.clamp(absolute, 0, 1_000_000);
        }
        if (profile.strict() || local.startsWith("terrain_")) {
            return 0;
        }
        int multiplier = profile.multipliers().getOrDefault(key,
                profile.multipliers().getOrDefault(local, 1_000));
        return (int) Math.clamp((long) baseWeight * multiplier / 1_000L, 0L, 1_000_000L);
    }

    private static @Nullable Profile profile(Identifier dimension, Identifier biome) {
        Profile custom = DATAPACK.get().get(new Key(dimension, biome));
        if (custom != null) { return custom; }
        if (dimension.equals(OVERWORLD)) { return overworld(biome); }
        if (dimension.equals(NETHER)) { return nether(biome); }
        if (dimension.equals(END)) { return end(); }
        // Modded dimensions must opt in explicitly through a datapack biome profile.
        return null;
    }

    private static Profile overworld(Identifier biome) {
        String id = biome.getPath();
        Map<String, Integer> ground = new LinkedHashMap<>();
        Map<String, Integer> minerals = new HashMap<>();
        ground.put("terrain_dirt", 2_400);
        ground.put("terrain_grass_block", 1_200);
        ground.put("terrain_gravel", 900);
        if (id.equals("desert")) {
            ground.clear();
            ground.put("terrain_sand", 5_800);
            ground.put("terrain_sandstone", 2_900);
            ground.put("terrain_gravel", 500);
            minerals.put("stone", 600);
        } else if (id.contains("badlands")) {
            ground.clear();
            ground.put("terrain_red_sand", 4_400);
            ground.put("terrain_red_sandstone", 2_500);
            ground.put("terrain_terracotta", 3_000);
            ground.put("terrain_coarse_dirt", 250);
            minerals.put("gold", 2_500);
            minerals.put("stone", 750);
        } else if (id.contains("beach") || id.equals("river") || id.equals("frozen_river")) {
            ground.clear();
            ground.put("terrain_sand", 3_200);
            ground.put("terrain_gravel", 2_100);
            ground.put("terrain_clay", 450);
        } else if (id.equals("mushroom_fields")) {
            ground.put("terrain_mycelium", 4_300);
            ground.put("terrain_grass_block", 0);
        } else if (id.contains("old_growth") && id.contains("taiga")) {
            ground.put("terrain_podzol", 3_800);
            ground.put("terrain_coarse_dirt", 1_400);
            ground.put("terrain_grass_block", 200);
        } else if (id.contains("taiga")) {
            ground.put("terrain_podzol", 1_700);
            ground.put("terrain_grass_block", 600);
        } else if (id.contains("swamp")) {
            ground.put("terrain_mud", 3_100);
            ground.put("terrain_clay", 1_800);
        } else if (id.contains("snowy") || id.contains("ice") || id.contains("frozen")) {
            ground.put("terrain_snow_block", 2_300);
            ground.put("terrain_grass_block", 300);
        } else if (id.contains("windswept") || id.contains("peak") || id.equals("meadow")) {
            ground.put("terrain_gravel", 1_600);
            ground.put("terrain_grass_block", 650);
            minerals.put("emerald", 3_000);
            minerals.put("stone", 1_400);
        } else if (id.equals("stony_shore")) {
            ground.clear();
            ground.put("terrain_gravel", 3_000);
            minerals.put("stone", 1_700);
        } else if (id.equals("lush_caves")) {
            ground.put("terrain_moss_block", 2_600);
            ground.put("terrain_clay", 800);
        } else if (id.equals("dripstone_caves")) {
            minerals.put("copper", 1_800);
            minerals.put("dripstone_block", 2_500);
        }
        return new Profile(QuarryKind.OVERWORLD, ground, minerals, false);
    }

    private static Profile nether(Identifier biome) {
        String id = biome.getPath();
        Map<String, Integer> ground = new LinkedHashMap<>();
        Map<String, Integer> minerals = new HashMap<>();
        // Non-delta biomes must not generate the basalt-delta rock pool.
        ground.put("basalt", 0);
        ground.put("blackstone", 0);
        ground.put("magma_block", 150);
        if (id.equals("basalt_deltas")) {
            ground.put("basalt", 5_500);
            ground.put("blackstone", 2_100);
            ground.put("magma_block", 1_250);
            minerals.put("netherrack", 300);
        } else if (id.equals("soul_sand_valley")) {
            ground.put("terrain_soul_sand", 5_400);
            ground.put("terrain_soul_soil", 2_900);
            ground.put("terrain_gravel_nether", 900);
            minerals.put("netherrack", 500);
        } else if (id.equals("crimson_forest")) {
            ground.put("terrain_crimson_nylium", 4_900);
            ground.put("terrain_nether_wart_block", 900);
        } else if (id.equals("warped_forest")) {
            ground.put("terrain_warped_nylium", 4_900);
            ground.put("terrain_warped_wart_block", 900);
        } else if (id.equals("nether_wastes")) {
            ground.put("terrain_soul_sand", 250);
        }
        return new Profile(QuarryKind.NETHER, ground, minerals, false);
    }

    private static Profile end() {
        return new Profile(QuarryKind.OVERWORLD,
                Map.of("terrain_end_stone", 8_000), Map.of(), true);
    }
}
