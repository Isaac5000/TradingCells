package com.cosmocraft.trading_cells.kernel;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** Immutable plugin identity and ordered, disjoint dependency declarations. */
public record PluginDescriptor(String id, List<String> required, List<String> optional) {
    private static final Pattern VALID_ID = Pattern.compile("[a-z][a-z0-9_]*");

    public PluginDescriptor {
        validateId(id);
        required = List.copyOf(required);
        optional = List.copyOf(optional);

        Set<String> declared = new HashSet<>();
        validateDependencies(id, required, declared, "dependency");
        validateDependencies(id, optional, declared, "optional dependency");
    }

    private static void validateId(String id) {
        Objects.requireNonNull(id, "Plugin id");
        if (!VALID_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid plugin id: " + id);
        }
    }

    private static void validateDependencies(
            String owner, List<String> dependencies, Set<String> declared, String kind
    ) {
        for (String dependency : dependencies) {
            validateId(dependency);
            if (owner.equals(dependency) || !declared.add(dependency)) {
                throw new IllegalArgumentException("Invalid " + kind + ": " + owner + " -> " + dependency);
            }
        }
    }
}
