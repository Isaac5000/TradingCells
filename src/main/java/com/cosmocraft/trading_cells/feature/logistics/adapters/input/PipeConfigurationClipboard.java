package com.cosmocraft.trading_cells.feature.logistics.adapters.input;

import com.cosmocraft.trading_cells.feature.logistics.adapters.api.LogisticsFailureDiagnostics;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.LogisticsResourceType;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.PipeFilterRule;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.PipeResourceProfile;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.PipeRoutingMode;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.PipeRuleTarget;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

/** User-editable clipboard data excludes physical upgrades and tolerates invalid individual fields. */
public final class PipeConfigurationClipboard {
    private PipeConfigurationClipboard() { }

    public static String copy(PipeFaceConfiguration configuration) {
        JsonObject root = new JsonObject();
        root.addProperty("schema_version", 1);
        root.addProperty("priority", configuration.priority());
        for (LogisticsResourceType type : LogisticsResourceType.values()) {
            var profile = configuration.profile(type);
            JsonObject data = new JsonObject();
            data.addProperty("enabled", profile.enabled());
            data.addProperty("channel", profile.channel());
            data.addProperty("mode", profile.filterMode().name());
            data.addProperty("routing", profile.routingMode().name());
            JsonArray rules = new JsonArray();
            for (PipeFilterRule rule : profile.filters()) {
                if (!known(type, rule)) { continue; }
                JsonObject entry = new JsonObject();
                entry.addProperty("kind", rule.matchKind().name());
                entry.addProperty("id", rule.key());
                entry.addProperty("action", rule.action().name());
                entry.addProperty("components", rule.componentFingerprint());
                entry.addProperty("component_match", rule.componentMatch().name());
                entry.addProperty("channel", rule.routeChannel());
                entry.addProperty("inverted", rule.inverted());
                if (rule.target() != null) {
                    JsonObject target = new JsonObject();
                    target.addProperty("dimension", rule.target().dimension());
                    target.addProperty("x", rule.target().x());
                    target.addProperty("y", rule.target().y());
                    target.addProperty("z", rule.target().z());
                    entry.add("target", target);
                }
                rules.add(entry);
            }
            data.add("rules", rules);
            root.add(type.serializedName(), data);
        }
        return root.toString();
    }

    public static PipeFaceConfiguration paste(String text, PipeFaceConfiguration current) {
        PipeFaceConfiguration result = current.copy();
        JsonObject root = parseRoot(text);
        if (root == null) { return result; }
        Integer priority = integerField(root, "priority");
        if (priority != null) { result.setPriority(priority); }
        for (LogisticsResourceType type : LogisticsResourceType.values()) {
            JsonElement value = root.get(type.serializedName());
            if (value == null || !value.isJsonObject()) { continue; }
            result.setProfile(type, readProfile(type, value.getAsJsonObject(), result.profile(type)));
        }
        return result;
    }

    private static JsonObject parseRoot(String text) {
        if (text == null || text.length() > 262144) { return null; }
        try {
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonObject()) { return null; }
            JsonObject root = parsed.getAsJsonObject();
            JsonElement schema = root.get("schema_version");
            return schema != null && schema.getAsInt() == 1 ? root : null;
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException | NumberFormatException ignored) {
            return null;
        }
    }

    private static PipeResourceProfile readProfile(LogisticsResourceType type, JsonObject data, PipeResourceProfile previous) {
        boolean enabled = booleanField(data, "enabled", previous.enabled());
        String channel = rawString(data, "channel");
        if (channel == null || channel.length() > PipeFilterRule.MAX_CHANNEL_LENGTH) { channel = previous.channel(); }
        var mode = enumField(data, "mode", PipeResourceProfile.FilterMode.class, previous.filterMode());
        var routing = enumField(data, "routing", PipeRoutingMode.class, previous.routingMode());
        JsonElement rules = data.get("rules");
        return new PipeResourceProfile(enabled, channel,
                rules != null && rules.isJsonArray() ? readRules(type, rules.getAsJsonArray()) : previous.filters(),
                mode, routing);
    }

    private static List<PipeFilterRule> readRules(LogisticsResourceType type, JsonArray data) {
        var rules = new ArrayList<PipeFilterRule>();
        for (JsonElement value : data) {
            if (rules.size() >= PipeResourceProfile.MAX_FILTERS) { break; }
            if (!value.isJsonObject()) { continue; }
            PipeFilterRule rule = readRule(value.getAsJsonObject());
            if (rule == null) { continue; }
            try {
                if (known(type, rule)) { rules.add(rule); }
            } catch (RuntimeException failure) {
                // An unavailable external registry/adapter must not discard the rest of the clipboard.
                LogisticsFailureDiagnostics.report(PipeConfigurationClipboard.class,
                        LogisticsFailureDiagnostics.Operation.CLIPBOARD_REGISTRY, failure);
            }
        }
        return rules;
    }

    private static PipeFilterRule readRule(JsonObject entry) {
        var kind = enumField(entry, "kind", PipeFilterRule.MatchKind.class, null);
        if (kind == null) { return null; }
        var action = enumField(entry, "action", PipeFilterRule.Action.class, PipeFilterRule.Action.ALLOW);
        var match = enumField(entry, "component_match", PipeFilterRule.ComponentMatch.class, PipeFilterRule.ComponentMatch.IGNORE);
        String components = stringField(entry, "components", 2048);
        if (!components.isEmpty()) {
            try { net.minecraft.nbt.TagParser.parseCompoundFully(components); }
            catch (com.mojang.brigadier.exceptions.CommandSyntaxException ignored) {
                components = "";
                match = PipeFilterRule.ComponentMatch.IGNORE;
            }
        }
        return new PipeFilterRule(action, kind,
                stringField(entry, "id", PipeFilterRule.MAX_KEY_LENGTH), match, components,
                stringField(entry, "channel", PipeFilterRule.MAX_CHANNEL_LENGTH),
                booleanField(entry, "inverted", false), targetField(entry));
    }

    private static String rawString(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) { return null; }
        try { return value.getAsString(); }
        catch (IllegalStateException | UnsupportedOperationException ignored) { return null; }
    }

    private static String stringField(JsonObject object, String key, int maximum) {
        String text = rawString(object, key);
        return text != null && text.length() <= maximum ? text : "";
    }

    private static Integer integerField(JsonObject object, String key) {
        String value = rawString(object, key);
        if (value == null) { return null; }
        try { return Integer.parseInt(value); }
        catch (NumberFormatException ignored) { return null; }
    }

    private static boolean booleanField(JsonObject object, String key, boolean fallback) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()
                ? value.getAsBoolean() : fallback;
    }

    private static <T extends Enum<T>> T enumField(JsonObject object, String key, Class<T> type, T fallback) {
        String value = rawString(object, key);
        if (value == null) { return fallback; }
        try { return Enum.valueOf(type, value); }
        catch (IllegalArgumentException ignored) { return fallback; }
    }

    private static PipeRuleTarget targetField(JsonObject entry) {
        JsonElement value = entry.get("target");
        if (value == null || !value.isJsonObject()) { return null; }
        JsonObject target = value.getAsJsonObject();
        String dimension = rawString(target, "dimension");
        Integer x = integerField(target, "x");
        Integer y = integerField(target, "y");
        Integer z = integerField(target, "z");
        if (dimension == null || Identifier.tryParse(dimension) == null || x == null || y == null || z == null) {
            return null;
        }
        try { return new PipeRuleTarget(dimension, x, y, z); }
        catch (IllegalArgumentException ignored) { return null; }
    }

    public static boolean known(LogisticsResourceType type, PipeFilterRule rule) {
        String[] parts = rule.key().split("\\|", -1);
        if (parts.length > 2) { return false; }
        Identifier id = Identifier.tryParse(parts[parts.length - 1]);
        if (id == null) { return false; }
        if (parts.length == 2) {
            var adapter = com.cosmocraft.trading_cells.feature.logistics.adapters.api.LogisticsResourceAdapters.byId(Identifier.tryParse(parts[0]));
            if (adapter == null || adapter.type() != type) { return false; }
        }
        return switch (type) {
            case ITEM -> rule.matchKind() == PipeFilterRule.MatchKind.ID ? BuiltInRegistries.ITEM.containsKey(id)
                    : BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, id)).isPresent();
            case FLUID, GAS -> rule.matchKind() == PipeFilterRule.MatchKind.ID ? BuiltInRegistries.FLUID.containsKey(id)
                    : BuiltInRegistries.FLUID.get(TagKey.create(Registries.FLUID, id)).isPresent();
            case ENERGY -> rule.matchKind() == PipeFilterRule.MatchKind.ID && id.toString().equals("neoforge:energy");
        };
    }
}
