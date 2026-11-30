package com.cosmocraft.trading_cells.kernel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Validates the complete graph and returns its deterministic topological order. */
public final class PluginPlan {
    private PluginPlan() {
    }

    public static List<String> resolve(List<PluginDescriptor> descriptors) {
        Map<String, PluginDescriptor> plugins = index(descriptors);
        validateRequiredDependencies(plugins);
        return new Traversal(plugins).resolve();
    }

    private static Map<String, PluginDescriptor> index(List<PluginDescriptor> descriptors) {
        Map<String, PluginDescriptor> plugins = new LinkedHashMap<>();
        for (PluginDescriptor plugin : descriptors) {
            if (plugins.putIfAbsent(plugin.id(), plugin) != null) {
                throw new IllegalArgumentException("Duplicate plugin: " + plugin.id());
            }
        }
        return plugins;
    }

    private static void validateRequiredDependencies(Map<String, PluginDescriptor> plugins) {
        for (PluginDescriptor plugin : plugins.values()) {
            for (String dependency : plugin.required()) {
                if (!plugins.containsKey(dependency)) {
                    throw new IllegalArgumentException(
                            "Missing required plugin: " + plugin.id() + " -> " + dependency
                    );
                }
            }
        }
    }

    /** Owns the mutable state of exactly one depth-first traversal. */
    private static final class Traversal {
        private final Map<String, PluginDescriptor> plugins;
        private final List<String> order = new ArrayList<>();
        private final Set<String> complete = new HashSet<>();
        private final Set<String> visiting = new LinkedHashSet<>();

        private Traversal(Map<String, PluginDescriptor> plugins) {
            this.plugins = plugins;
        }

        private List<String> resolve() {
            for (String id : plugins.keySet()) {
                visit(id);
            }
            return List.copyOf(order);
        }

        private void visit(String id) {
            if (complete.contains(id)) {
                return;
            }
            if (!visiting.add(id)) {
                throw cycle(id);
            }

            PluginDescriptor plugin = plugins.get(id);
            for (String dependency : plugin.required()) {
                visit(dependency);
            }
            for (String dependency : plugin.optional()) {
                if (plugins.containsKey(dependency)) {
                    visit(dependency);
                }
            }
            visiting.remove(id);
            complete.add(id);
            order.add(id);
        }

        private IllegalArgumentException cycle(String repeatedId) {
            List<String> path = new ArrayList<>(visiting);
            int start = path.indexOf(repeatedId);
            List<String> cycle = new ArrayList<>(path.subList(start, path.size()));
            cycle.add(repeatedId);
            return new IllegalArgumentException("Plugin dependency cycle: " + String.join(" -> ", cycle));
        }
    }
}
