package com.cosmocraft.trading_cells.feature.farmer.adapters.input;

import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.GrowthStyle;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.HarvestRule;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.Option;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.RenderSupport;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.SoilKind;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerCropStackAdapter.ToolRequirement;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerCrop;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerKind;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerYield;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.cosmocraft.trading_cells.platform.neoforge.catalog.SafeDynamicCatalog;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Owns crop discovery, descriptor resolution and immutable catalog snapshots. */
final class FarmerCropCatalog {
    private static final TagKey<Item> VILLAGER_FARMER_PLANTS = TagKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, "villager_farmer_plants")
    );

    private final List<Option> vanillaVillagerOptions = FarmerVanillaCatalog.create();
    private final Catalog vanillaVillagerCatalog = Catalog.create(vanillaVillagerOptions);
    private final AtomicReference<Catalog> villagerSnapshot = new AtomicReference<>();
    private final AtomicReference<Catalog> piglinSnapshot =
            new AtomicReference<>(Catalog.create(List.of()));
    private final AtomicInteger catalogRevision = new AtomicInteger();

    List<Option> villagerOptions() {
        return villagerCatalog().options();
    }

    int revision() {
        return catalogRevision.get();
    }

    private Catalog villagerCatalog() {
        Catalog cached = villagerSnapshot.get();
        if (cached != null) {
            return cached;
        }
        Catalog discovered = mergeDefinitions(discoverVillagerCatalog(), FarmerKind.VILLAGER);
        villagerSnapshot.compareAndSet(null, discovered);
        return villagerSnapshot.get();
    }

    void refresh() {
        try {
            Catalog discovered = discoverVillagerCatalog();
            villagerSnapshot.set(mergeDefinitions(discovered, FarmerKind.VILLAGER));
            piglinSnapshot.set(mergeDefinitions(Catalog.create(List.of()), FarmerKind.PIGLIN));
        } catch (RuntimeException | LinkageError exception) {
            TradingCells.LOGGER.warn("Farmer crop catalogs could not be rebuilt; fixed crops remain active.",
                    exception);
            villagerSnapshot.set(vanillaVillagerCatalog);
            piglinSnapshot.set(Catalog.create(List.of()));
        }
        catalogRevision.incrementAndGet();
    }

    private Catalog mergeDefinitions(Catalog base, FarmerKind kind) {
        Map<Item, Option> merged = new LinkedHashMap<>();
        base.options().forEach(option -> merged.put(option.item(), option));
        for (FarmerCropReloadListener.Definition definition : FarmerCropReloadListener.definitions(kind)) {
            try {
                Option option = descriptorOption(definition);
                merged.put(option.item(), option);
            } catch (RuntimeException | LinkageError exception) {
                TradingCells.LOGGER.warn("Discarding farmer crop descriptor '{}': {}",
                        definition.sourceId(), exception.getMessage());
            }
        }
        return Catalog.create(List.copyOf(merged.values()));
    }

    private static Option descriptorOption(FarmerCropReloadListener.Definition definition) {
        Item input = BuiltInRegistries.ITEM.getOptional(definition.input())
                .orElseThrow(() -> new IllegalArgumentException("unknown input " + definition.input()));
        Block cropBlock = BuiltInRegistries.BLOCK.getOptional(definition.block())
                .orElseThrow(() -> new IllegalArgumentException("unknown block " + definition.block()));
        Block supportBlock = BuiltInRegistries.BLOCK.getOptional(definition.support())
                .orElseThrow(() -> new IllegalArgumentException("unknown support " + definition.support()));
        GrowthStyle growthStyle = switch (definition.growthStyle()) {
            case "natural" -> GrowthStyle.NATURAL;
            case "scaled" -> GrowthStyle.SCALED;
            default -> throw new IllegalArgumentException("unknown growth_style " + definition.growthStyle());
        };
        RenderSupport renderSupport = switch (definition.renderSupport()) {
            case "floor" -> RenderSupport.FLOOR;
            case "wall" -> RenderSupport.WALL;
            case "water" -> RenderSupport.WATER;
            case "ceiling" -> RenderSupport.CEILING;
            default -> throw new IllegalArgumentException("unknown render_support " + definition.renderSupport());
        };
        List<HarvestRule> rules = definition.outputs().stream().map(output -> {
            Item item = BuiltInRegistries.ITEM.getOptional(output.item())
                    .orElseThrow(() -> new IllegalArgumentException("unknown output " + output.item()));
            return new HarvestRule(
                    item,
                    output.baseCount(),
                    output.fortuneCount(),
                    output.chance(),
                    output.fortuneChance(),
                    output.maximumChance(),
                    output.requiresSilkTouch() ? ToolRequirement.SILK_TOUCH : ToolRequirement.NONE
            );
        }).toList();
        return new Option(input, cropBlock, FarmerCrop.NONE, SoilKind.FARMLAND, growthStyle,
                rules, supportBlock, renderSupport, definition.visualStages());
    }

    private Catalog discoverVillagerCatalog() {
        try {
            Set<Item> knownItems = new HashSet<>();
            vanillaVillagerOptions.forEach(option -> knownItems.add(option.item()));
            List<Option> additional = SafeDynamicCatalog.discover(
                    "villager crops",
                    () -> BuiltInRegistries.ITEM,
                    item -> dynamicVillagerOption(item, knownItems),
                    Comparator.comparing(option -> BuiltInRegistries.ITEM.getKey(option.item()).toString()),
                    item -> BuiltInRegistries.ITEM.getKey(item).toString()
            );
            if (additional.isEmpty()) {
                return vanillaVillagerCatalog;
            }
            ArrayList<Option> combined = new ArrayList<>(vanillaVillagerOptions);
            combined.addAll(additional);
            return Catalog.create(combined);
        } catch (RuntimeException | LinkageError exception) {
            TradingCells.LOGGER.warn(
                    "No se pudo ampliar la lista de cultivos de aldeano; se usará la lista vanilla.",
                    exception
            );
            return vanillaVillagerCatalog;
        }
    }

    private static Optional<Option> dynamicVillagerOption(Item item, Set<Item> knownItems) {
        if (knownItems.contains(item) || !(item instanceof BlockItem blockItem)) {
            return Optional.empty();
        }
        ItemStack stack = new ItemStack(item);
        boolean plantableSeed = stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS);
        boolean simplePlant = stack.is(VILLAGER_FARMER_PLANTS);
        if (!plantableSeed && !simplePlant) {
            return Optional.empty();
        }
        Block block = blockItem.getBlock();
        block.defaultBlockState();
        if (BuiltInRegistries.ITEM.getKey(item) == null) {
            throw new IllegalArgumentException("Villager crop has no registered item identifier");
        }
        return Optional.of(new Option(
                item,
                block,
                FarmerCrop.NONE,
                SoilKind.FARMLAND,
                GrowthStyle.SCALED,
                simplePlant && !plantableSeed
                        ? List.of(new HarvestRule(
                                item,
                                1,
                                1,
                                FarmerYield.CHANCE_SCALE,
                                0,
                                FarmerYield.CHANCE_SCALE
                        ))
                        : List.of()
        ));
    }

    Option option(FarmerKind kind, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return switch (kind) {
            case VILLAGER -> villagerCatalog().byItem().get(stack.getItem());
            case PIGLIN -> piglinSnapshot.get().byItem().get(stack.getItem());
        };
    }

    private record Catalog(List<Option> options, Map<Item, Option> byItem) {
        private static Catalog create(List<Option> options) {
            List<Option> immutableOptions = List.copyOf(options);
            Map<Item, Option> byItem = new HashMap<>();
            for (Option option : immutableOptions) {
                if (byItem.put(option.item(), option) != null) {
                    throw new IllegalArgumentException("Duplicate villager crop item");
                }
            }
            return new Catalog(immutableOptions, Map.copyOf(byItem));
        }
    }
}
