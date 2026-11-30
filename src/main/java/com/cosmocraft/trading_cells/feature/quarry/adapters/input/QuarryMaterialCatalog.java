package com.cosmocraft.trading_cells.feature.quarry.adapters.input;

import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.WOOD_SPEED;
import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.STONE_SPEED;
import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.IRON_SPEED;
import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.DIAMOND_SPEED;
import static com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialDefinition.weightsFrom;

import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryRockWeights;

import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryFortune;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryKind;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryUpgradeTier;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

/** Cached vanilla and datapack-aware result tables for both quarry variants. */
public final class QuarryMaterialCatalog {
    public static final int PROBABILITY_SCALE = 1_000_000;
    public static final int DYNAMIC_RARE_PROBABILITY = 500;

    private static final String MINECRAFT = "minecraft";
    private static final Identifier ANCIENT_DEBRIS_ID = Identifier.fromNamespaceAndPath(
            TradingCells.MOD_ID,
            "ancient_debris"
    );
    private static final int DYNAMIC_ORE_PERCENT = 20;
    private static final Comparator<QuarryMaterialDefinition> DEFINITION_ORDER = Comparator
            .comparing((QuarryMaterialDefinition definition) -> definition.kind().ordinal())
            .thenComparing(definition -> definition.id().toString());

    private static final TagKey<Block> EXCLUDED = ownTag("quarry/excluded");
    private static final Map<QuarryKind, Map<QuarryUpgradeTier, TagKey<Block>>> TIER_TAGS = tierTags();
    private static final Map<QuarryKind, TagKey<Block>> ROCK_TAGS = Map.of(
            QuarryKind.OVERWORLD, ownTag("quarry/overworld/rocks"),
            QuarryKind.NETHER, ownTag("quarry/nether/rocks")
    );
    private static final List<QuarryMaterialDefinition> VANILLA = QuarryVanillaMaterials.create().stream()
            .sorted(DEFINITION_ORDER).toList();
    private static final Set<Identifier> VANILLA_IDS = vanillaIds();
    private static final AtomicReference<List<QuarryMaterialDefinition>> DATAPACK =
            new AtomicReference<>(List.of());
    private static final AtomicReference<Set<String>> DATAPACK_EXCLUSIONS =
            new AtomicReference<>(Set.of());
    private static final AtomicReference<List<QuarryMaterialDefinition>> DEFINITIONS =
            new AtomicReference<>(VANILLA);
    private static final AtomicInteger REVISION = new AtomicInteger();

    private QuarryMaterialCatalog() {
    }

    public static int revision() {
        return REVISION.get() + QuarryBiomeProfiles.revision();
    }

    public static List<QuarryMaterialDefinition> definitions(QuarryKind kind) {
        return DEFINITIONS.get().stream().filter(definition -> definition.kind() == kind).toList();
    }

    public static void replaceDatapackDefinitions(List<QuarryMaterialDefinition> definitions) {
        replaceDatapackDefinitions(definitions, Set.of());
    }

    public static void replaceDatapackDefinitions(
            List<QuarryMaterialDefinition> definitions,
            Set<String> exclusions
    ) {
        DATAPACK.set(List.copyOf(definitions));
        DATAPACK_EXCLUSIONS.set(Set.copyOf(exclusions));
        refreshDynamic();
    }

    public static void refreshDynamic() {
        QuarryPickaxeCatalog.invalidate();
        try {
            List<QuarryMaterialDefinition> automatic = discoverTaggedMaterials();
            LinkedHashMap<String, QuarryMaterialDefinition> merged = new LinkedHashMap<>();
            VANILLA.forEach(definition -> merged.put(key(definition), definition));
            automatic.forEach(definition -> merged.put(key(definition), definition));
            DATAPACK.get().forEach(definition -> merged.put(key(definition), definition));
            DATAPACK_EXCLUSIONS.get().forEach(merged::remove);
            List<QuarryMaterialDefinition> next = new ArrayList<>(merged.values());
            next.sort(DEFINITION_ORDER);
            DEFINITIONS.set(List.copyOf(next));
            REVISION.incrementAndGet();
        } catch (RuntimeException | LinkageError exception) {
            TradingCells.LOGGER.warn(
                    "The dynamic quarry catalog failed to rebuild; the fixed vanilla table remains active.",
                    exception
            );
            DEFINITIONS.set(VANILLA);
            REVISION.incrementAndGet();
        }
    }

    public static CatalogSnapshot snapshot(
            QuarryKind kind,
            QuarryUpgradeTier upgrade,
            ItemStack pickaxe,
            boolean deepMining
    ) {
        return snapshot(kind, upgrade, pickaxe, deepMining, 0);
    }

    public static CatalogSnapshot snapshot(
            QuarryKind kind,
            QuarryUpgradeTier upgrade,
            ItemStack pickaxe,
            boolean deepMining,
            int fortuneLevel
    ) {
        return snapshot(kind, upgrade, pickaxe, deepMining, fortuneLevel, null, null);
    }

    /** Dimension/biome context comes from the placed block, not the player or a client packet. */
    public static CatalogSnapshot snapshot(
            QuarryKind kind,
            QuarryUpgradeTier upgrade,
            ItemStack pickaxe,
            boolean deepMining,
            int fortuneLevel,
            @org.jspecify.annotations.Nullable Identifier dimension,
            @org.jspecify.annotations.Nullable Identifier biome
    ) {
        QuarryKind materialKind = dimension == null || biome == null
                ? kind : QuarryBiomeProfiles.sourceKind(dimension, biome);
        if (materialKind == null) {
            return new CatalogSnapshot(List.of(), false, revision());
        }
        boolean deepActive = materialKind == QuarryKind.OVERWORLD
                && deepMining
                && upgrade.supportsDeepMining()
                && (dimension == null || dimension.equals(Identifier.withDefaultNamespace("overworld")));
        List<WeightedMaterial> weighted = buildWeightedMaterials(materialKind, upgrade, deepActive);
        applyDynamicOreLimit(weighted);
        if (dimension != null && biome != null) {
            for (WeightedMaterial material : weighted) {
                material.setWeight(QuarryBiomeProfiles.weight(
                        material.definition(), dimension, biome, material.weight()));
            }
        }
        if (fortuneLevel > 0) {
            applyFortuneWeightBoost(weighted, fortuneLevel);
        }

        List<CatalogEntry> entries = new ArrayList<>();
        long normalWeight = 0L;
        long dynamicRareWeight = 0L;
        int ancientDebrisProbability = 0;
        for (WeightedMaterial material : weighted) {
            QuarryMaterialDefinition definition = material.definition();
            boolean unlocked = upgrade.unlocks(definition.minimumUpgrade()) && material.weight() > 0;
            boolean mineable = unlocked && canMine(pickaxe, definition, deepActive);
            BlockedReason reason = !unlocked
                    ? BlockedReason.UPGRADE
                    : mineable ? BlockedReason.NONE : BlockedReason.PICKAXE;
            if (mineable) {
                if (definition.pool() == QuarryMaterialDefinition.Pool.PROTECTED_RARE) {
                    if (isAncientDebris(definition)) {
                        ancientDebrisProbability = (int) Math.clamp(
                                material.weight() * 100L,
                                0L,
                                PROBABILITY_SCALE
                        );
                    } else {
                        dynamicRareWeight += material.weight();
                    }
                } else {
                    normalWeight += material.weight();
                }
            }
            entries.add(new CatalogEntry(definition, material.weight(), 0, reason));
        }

        int dynamicRareProbability = dynamicRareWeight > 0L
                ? Math.min(DYNAMIC_RARE_PROBABILITY, PROBABILITY_SCALE - ancientDebrisProbability)
                : 0;
        int normalProbabilityScale = PROBABILITY_SCALE
                - ancientDebrisProbability
                - dynamicRareProbability;
        List<CatalogEntry> withProbabilities = new ArrayList<>(entries.size());
        for (CatalogEntry entry : entries) {
            int probability = 0;
            if (entry.blockedReason() == BlockedReason.NONE) {
                if (isAncientDebris(entry.definition())) {
                    probability = ancientDebrisProbability;
                } else if (entry.definition().pool() == QuarryMaterialDefinition.Pool.PROTECTED_RARE) {
                    probability = probability(entry.weight(), dynamicRareWeight, dynamicRareProbability);
                } else {
                    probability = probability(entry.weight(), normalWeight, normalProbabilityScale);
                }
            }
            withProbabilities.add(new CatalogEntry(
                    entry.definition(),
                    entry.weight(),
                    probability,
                    entry.blockedReason()
            ));
        }
        return new CatalogSnapshot(List.copyOf(withProbabilities), deepActive, revision());
    }

    private static void applyFortuneWeightBoost(
            List<WeightedMaterial> entries,
            int fortuneLevel
    ) {
        for (WeightedMaterial entry : entries) {
            QuarryMaterialDefinition definition = entry.definition();
            boolean supportedPool = definition.pool() == QuarryMaterialDefinition.Pool.NORMAL
                    || isAncientDebris(definition);
            if (!fortuneAffectsSelection(definition)
                    || !supportedPool
                    || entry.weight() <= 0) {
                continue;
            }
            entry.setWeight(QuarryFortune.boostSelectionWeight(entry.weight(), fortuneLevel));
        }
    }

    private static List<WeightedMaterial> buildWeightedMaterials(
            QuarryKind kind,
            QuarryUpgradeTier upgrade,
            boolean deepActive
    ) {
        List<WeightedMaterial> result = new ArrayList<>();
        long rockWeight = 0L;
        for (QuarryMaterialDefinition definition : definitions(kind)) {
            int weight = definition.weight(upgrade);
            if (deepActive && definition.rock()) {
                rockWeight += weight;
                continue;
            }
            result.add(new WeightedMaterial(definition, weight));
        }
        if (deepActive && rockWeight > 0) {
            var split = QuarryRockWeights.split(rockWeight);
            result.add(new WeightedMaterial(QuarryVanillaMaterials.DEEP_DEEPSLATE, split.deepslate()));
            result.add(new WeightedMaterial(QuarryVanillaMaterials.DEEP_TUFF, split.tuff()));
        }
        result.sort(Comparator.comparing(material -> material.definition().id().toString()));
        return result;
    }

    private static void applyDynamicOreLimit(List<WeightedMaterial> entries) {
        for (QuarryUpgradeTier tier : QuarryUpgradeTier.values()) {
            applyDynamicOreLimit(entries, tier);
        }
    }

    private static void applyDynamicOreLimit(
            List<WeightedMaterial> entries,
            QuarryUpgradeTier tier
    ) {
        List<WeightedMaterial> vanillaOres = entries.stream()
                .filter(WeightedMaterial::isAdjustableVanillaOre)
                .filter(entry -> entry.definition().minimumUpgrade() == tier)
                .filter(entry -> entry.weight() > 0)
                .toList();
        List<WeightedMaterial> dynamicOres = entries.stream()
                .filter(WeightedMaterial::isDynamicOre)
                .filter(entry -> entry.definition().minimumUpgrade() == tier)
                .filter(entry -> entry.weight() > 0)
                .toList();
        long vanillaOreWeight = vanillaOres.stream().mapToLong(WeightedMaterial::weight).sum();
        long dynamicOreWeight = dynamicOres.stream().mapToLong(WeightedMaterial::weight).sum();
        if (vanillaOreWeight <= 0L || dynamicOreWeight <= 0L) {
            return;
        }
        long allowedDynamic = Math.min(
                dynamicOreWeight,
                vanillaOreWeight * DYNAMIC_ORE_PERCENT / 100L
        );
        long assignedDynamic = 0L;
        for (WeightedMaterial entry : dynamicOres) {
            int scaled = (int) (entry.weight() * allowedDynamic / dynamicOreWeight);
            entry.setWeight(scaled);
            assignedDynamic += scaled;
        }
        long remainingDynamic = allowedDynamic - assignedDynamic;
        for (WeightedMaterial entry : dynamicOres) {
            if (remainingDynamic <= 0L) {
                break;
            }
            entry.setWeight(entry.weight() + 1);
            remainingDynamic--;
        }

        long reduction = allowedDynamic;
        long reduced = 0L;
        for (WeightedMaterial entry : vanillaOres) {
            int decrease = (int) (entry.weight() * reduction / vanillaOreWeight);
            entry.setWeight(Math.max(0, entry.weight() - decrease));
            reduced += decrease;
        }
        long remainingReduction = reduction - reduced;
        for (WeightedMaterial entry : vanillaOres) {
            if (remainingReduction <= 0L) {
                break;
            }
            if (entry.weight() > 0) {
                entry.setWeight(entry.weight() - 1);
                remainingReduction--;
            }
        }
    }

    private static boolean canMine(
            ItemStack pickaxe,
            QuarryMaterialDefinition definition,
            boolean deepMining
    ) {
        Identifier blockId = definition.silkResult(deepMining);
        Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(blockId);
        return block.isPresent()
                && QuarryPickaxeCatalog.canMine(pickaxe, block.get(), definition.minimumPickaxeSpeed());
    }

    private static int probability(int weight, long totalWeight, int scale) {
        if (weight <= 0 || totalWeight <= 0L) {
            return 0;
        }
        return (int) Math.clamp(Math.round(weight * (double) scale / totalWeight), 0L, scale);
    }

    private static boolean isAncientDebris(QuarryMaterialDefinition definition) {
        return definition.kind() == QuarryKind.NETHER
                && definition.pool() == QuarryMaterialDefinition.Pool.PROTECTED_RARE
                && definition.id().equals(ANCIENT_DEBRIS_ID);
    }

    public static boolean fortuneAffectsSelection(QuarryMaterialDefinition definition) {
        return definition.fortuneCompatible() || isAncientDebris(definition);
    }

    private static List<QuarryMaterialDefinition> discoverTaggedMaterials() {
        List<QuarryMaterialDefinition> discovered = new ArrayList<>();
        Set<Identifier> deepVariants = new HashSet<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (id == null || MINECRAFT.equals(id.getNamespace()) || VANILLA_IDS.contains(id)) {
                continue;
            }
            try {
                if (block.defaultBlockState().is(EXCLUDED)) {
                    continue;
                }
                Optional<QuarryMaterialDefinition> definition = automaticDefinition(block, id);
                if (definition.isEmpty()) {
                    continue;
                }
                QuarryMaterialDefinition value = definition.get();
                if (value.deepSilkResult() != null) {
                    deepVariants.add(value.deepSilkResult());
                }
                discovered.add(value);
            } catch (RuntimeException | LinkageError exception) {
                TradingCells.LOGGER.warn("Discarding invalid dynamic quarry material '{}'.", id, exception);
            }
        }
        discovered.removeIf(definition -> deepVariants.contains(definition.id()));
        return discovered;
    }

    private static Optional<QuarryMaterialDefinition> automaticDefinition(Block block, Identifier id) {
        QuarryKind kind = explicitKind(block).orElseGet(() ->
                block.defaultBlockState().is(Tags.BlockItems.ORES_IN_GROUND_NETHERRACK.block())
                        ? QuarryKind.NETHER
                        : QuarryKind.OVERWORLD
        );
        boolean rock = block.defaultBlockState().is(ROCK_TAGS.get(kind));
        boolean ore = block.defaultBlockState().is(Tags.BlockItems.ORES.block());
        if (!rock && !ore && explicitTier(block, kind).isEmpty()) {
            return Optional.empty();
        }
        QuarryUpgradeTier tier = explicitTier(block, kind).orElseGet(() -> automaticTier(block));
        double minimumSpeed = minimumPickaxeSpeed(block);
        int maximumAmount = rock ? 4 : block.defaultBlockState().is(Tags.BlockItems.ORE_RATES_DENSE.block()) ? 3 : 1;
        Identifier deepVariant = kind == QuarryKind.OVERWORLD ? findDeepVariant(id) : null;
        return Optional.of(new QuarryMaterialDefinition(
                id,
                kind,
                tier,
                minimumSpeed,
                weightsFrom(tier, 100),
                1,
                maximumAmount,
                id,
                id,
                deepVariant,
                ore,
                rock,
                true,
                ore,
                id.getNamespace(),
                tier == QuarryUpgradeTier.NETHERITE
                        ? QuarryMaterialDefinition.Pool.PROTECTED_RARE
                        : QuarryMaterialDefinition.Pool.NORMAL
        ));
    }

    private static Optional<QuarryKind> explicitKind(Block block) {
        if (TIER_TAGS.get(QuarryKind.NETHER).values().stream().anyMatch(block.defaultBlockState()::is)
                || block.defaultBlockState().is(ROCK_TAGS.get(QuarryKind.NETHER))) {
            return Optional.of(QuarryKind.NETHER);
        }
        if (TIER_TAGS.get(QuarryKind.OVERWORLD).values().stream().anyMatch(block.defaultBlockState()::is)
                || block.defaultBlockState().is(ROCK_TAGS.get(QuarryKind.OVERWORLD))) {
            return Optional.of(QuarryKind.OVERWORLD);
        }
        return Optional.empty();
    }

    private static Optional<QuarryUpgradeTier> explicitTier(Block block, QuarryKind kind) {
        return TIER_TAGS.get(kind).entrySet().stream()
                .filter(entry -> block.defaultBlockState().is(entry.getValue()))
                .map(Map.Entry::getKey)
                .max(Comparator.comparingInt(Enum::ordinal));
    }

    private static QuarryUpgradeTier automaticTier(Block block) {
        if (block.defaultBlockState().is(Tags.BlockItems.ORES_NETHERITE_SCRAP.block())) {
            return QuarryUpgradeTier.NETHERITE;
        }
        if (block.defaultBlockState().is(Tags.BlockItems.ORES_EMERALD.block())) {
            return QuarryUpgradeTier.NETHERITE;
        }
        if (block.defaultBlockState().is(Tags.BlockItems.ORES_DIAMOND.block())
                || block.defaultBlockState().is(BlockTags.NEEDS_DIAMOND_TOOL)) {
            return QuarryUpgradeTier.DIAMOND;
        }
        if (block.defaultBlockState().is(Tags.BlockItems.ORES_GOLD.block())
                || block.defaultBlockState().is(Tags.BlockItems.ORES_LAPIS.block())
                || block.defaultBlockState().is(Tags.BlockItems.ORES_REDSTONE.block())
                || block.defaultBlockState().is(BlockTags.NEEDS_IRON_TOOL)) {
            return QuarryUpgradeTier.GOLD;
        }
        if (block.defaultBlockState().is(Tags.BlockItems.ORES_IRON.block())) {
            return QuarryUpgradeTier.IRON;
        }
        return QuarryUpgradeTier.COPPER;
    }

    private static double minimumPickaxeSpeed(Block block) {
        if (block.defaultBlockState().is(BlockTags.NEEDS_DIAMOND_TOOL)) {
            return DIAMOND_SPEED;
        }
        if (block.defaultBlockState().is(BlockTags.NEEDS_IRON_TOOL)) {
            return IRON_SPEED;
        }
        if (block.defaultBlockState().is(BlockTags.NEEDS_STONE_TOOL)) {
            return STONE_SPEED;
        }
        return WOOD_SPEED;
    }

    private static Identifier findDeepVariant(Identifier id) {
        Identifier deepId = Identifier.fromNamespaceAndPath(id.getNamespace(), "deepslate_" + id.getPath());
        return BuiltInRegistries.BLOCK.containsKey(deepId) ? deepId : null;
    }

    private static Set<Identifier> vanillaIds() {
        Set<Identifier> ids = new HashSet<>();
        for (QuarryMaterialDefinition definition : VANILLA) {
            ids.add(definition.silkResult());
            if (definition.deepSilkResult() != null) {
                ids.add(definition.deepSilkResult());
            }
        }
        return Set.copyOf(ids);
    }

    private static Map<QuarryKind, Map<QuarryUpgradeTier, TagKey<Block>>> tierTags() {
        Map<QuarryKind, Map<QuarryUpgradeTier, TagKey<Block>>> tags = new EnumMap<>(QuarryKind.class);
        for (QuarryKind kind : QuarryKind.values()) {
            String dimension = kind == QuarryKind.OVERWORLD ? "overworld" : "nether";
            Map<QuarryUpgradeTier, TagKey<Block>> tiers = new EnumMap<>(QuarryUpgradeTier.class);
            for (QuarryUpgradeTier tier : QuarryUpgradeTier.values()) {
                if (tier == QuarryUpgradeTier.NONE) {
                    continue;
                }
                tiers.put(tier, ownTag("quarry/" + dimension + "/" + tier.name().toLowerCase() + "_tier"));
            }
            tags.put(kind, Map.copyOf(tiers));
        }
        return Map.copyOf(tags);
    }

    private static TagKey<Block> ownTag(String path) {
        return TagKey.create(
                Registries.BLOCK,
                Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, path)
        );
    }

    private static String key(QuarryMaterialDefinition definition) {
        return definitionKey(definition.kind(), definition.id());
    }

    static String definitionKey(QuarryKind kind, Identifier id) {
        return kind.name() + ':' + id;
    }

    public enum BlockedReason {
        NONE,
        UPGRADE,
        PICKAXE
    }

    public record CatalogEntry(
            QuarryMaterialDefinition definition,
            int weight,
            int probabilityPartsPerMillion,
            BlockedReason blockedReason
    ) {
        public boolean available() {
            return blockedReason == BlockedReason.NONE;
        }
    }

    public record CatalogSnapshot(List<CatalogEntry> entries, boolean deepMining, int revision) {
        public CatalogSnapshot {
            entries = List.copyOf(entries);
        }

        public Optional<CatalogEntry> select(RandomSource random) {
            Optional<CatalogEntry> ancientDebris = entries.stream()
                    .filter(CatalogEntry::available)
                    .filter(entry -> isAncientDebris(entry.definition()))
                    .findFirst();
            List<CatalogEntry> dynamicRare = entries.stream()
                    .filter(CatalogEntry::available)
                    .filter(entry -> entry.definition().pool() == QuarryMaterialDefinition.Pool.PROTECTED_RARE)
                    .filter(entry -> !isAncientDebris(entry.definition()))
                    .filter(entry -> entry.weight() > 0)
                    .toList();
            int protectedRoll = random.nextInt(PROBABILITY_SCALE);
            int dynamicRareStart = 0;
            if (ancientDebris.isPresent()) {
                int ancientProbability = ancientDebris.get().probabilityPartsPerMillion();
                if (protectedRoll < ancientProbability) {
                    return ancientDebris;
                }
                dynamicRareStart = ancientProbability;
            }
            if (!dynamicRare.isEmpty()
                    && protectedRoll >= dynamicRareStart
                    && protectedRoll < dynamicRareStart + dynamicRare.stream()
                            .mapToInt(CatalogEntry::probabilityPartsPerMillion)
                            .sum()) {
                return selectWeighted(dynamicRare, random);
            }

            List<CatalogEntry> normal = entries.stream()
                    .filter(CatalogEntry::available)
                    .filter(entry -> entry.definition().pool() == QuarryMaterialDefinition.Pool.NORMAL)
                    .filter(entry -> entry.weight() > 0)
                    .toList();
            return selectWeighted(normal, random);
        }

        private static Optional<CatalogEntry> selectWeighted(
                List<CatalogEntry> entries,
                RandomSource random
        ) {
            long total = entries.stream().mapToLong(CatalogEntry::weight).sum();
            if (total <= 0L) {
                return Optional.empty();
            }
            long selected = Math.floorMod(random.nextLong(), total);
            for (CatalogEntry entry : entries) {
                selected -= entry.weight();
                if (selected < 0L) {
                    return Optional.of(entry);
                }
            }
            return Optional.of(entries.getLast());
        }
    }

    private static final class WeightedMaterial {
        private final QuarryMaterialDefinition definition;
        private int weight;

        private WeightedMaterial(QuarryMaterialDefinition definition, int weight) {
            this.definition = definition;
            this.weight = Math.max(0, weight);
        }

        private QuarryMaterialDefinition definition() {
            return definition;
        }

        private int weight() {
            return weight;
        }

        private void setWeight(int weight) {
            this.weight = Math.max(0, weight);
        }

        private boolean isDynamicOre() {
            return definition.dynamic()
                    && !definition.rock()
                    && definition.pool() == QuarryMaterialDefinition.Pool.NORMAL;
        }

        private boolean isAdjustableVanillaOre() {
            return !definition.dynamic()
                    && !definition.rock()
                    && definition.pool() == QuarryMaterialDefinition.Pool.NORMAL;
        }
    }
}