package com.cosmocraft.trading_cells.feature.quarry.adapters.input;

import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryKind;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Explicit profiles for third-party dimension/biome geology; never infer drops from IDs. */
final class QuarryBiomeProfileReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    private static final Codec<JsonElement> JSON_CODEC = Codec.PASSTHROUGH.xmap(
            dynamic -> dynamic.convert(JsonOps.INSTANCE).getValue(),
            element -> new Dynamic<>(JsonOps.INSTANCE, element)
    );

    QuarryBiomeProfileReloadListener() {
        super(JSON_CODEC, new FileToIdConverter("quarry_biomes", ".json"));
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> resources,
                         ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<QuarryBiomeProfiles.Key, QuarryBiomeProfiles.Profile> profiles = new HashMap<>();
        resources.forEach((file, json) -> {
            try {
                JsonObject object = json.getAsJsonObject();
                Identifier dimension = Identifier.parse(object.get("dimension").getAsString());
                Identifier biome = Identifier.parse(object.get("biome").getAsString());
                QuarryKind sourceKind = switch (object.get("source_kind").getAsString()) {
                    case "overworld" -> QuarryKind.OVERWORLD;
                    case "nether" -> QuarryKind.NETHER;
                    default -> throw new IllegalArgumentException("source_kind must be overworld or nether");
                };
                JsonObject materials = object.getAsJsonObject("materials");
                if (materials == null || materials.size() > 256) {
                    throw new IllegalArgumentException("materials must have at most 256 entries");
                }
                Map<String, Integer> weights = new HashMap<>();
                for (var entry : materials.entrySet()) {
                    Identifier id = Identifier.parse(entry.getKey());
                    int weight = entry.getValue().getAsInt();
                    if (weight < 0 || weight > 1_000_000) {
                        throw new IllegalArgumentException("Invalid material weight " + weight);
                    }
                    weights.put(id.toString(), weight);
                }
                var key = new QuarryBiomeProfiles.Key(dimension, biome);
                if (profiles.putIfAbsent(key,
                        new QuarryBiomeProfiles.Profile(sourceKind, weights, Map.of(), true)) != null) {
                    throw new IllegalArgumentException("Duplicate dimension/biome profile");
                }
            } catch (RuntimeException e) {
                TradingCells.LOGGER.warn("Discarding invalid quarry biome profile '{}'.", file, e);
            }
        });
        QuarryBiomeProfiles.replaceDatapackProfiles(profiles);
        com.cosmocraft.trading_cells.shared.machines.domain.model.MachineActivityController.wakeAll();
    }
}
