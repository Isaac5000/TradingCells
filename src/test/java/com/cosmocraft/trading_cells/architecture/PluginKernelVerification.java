package com.cosmocraft.trading_cells.architecture;

import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.kernel.PluginPlan;
import java.util.ArrayList;
import java.util.List;

/** Loader-neutral executable tests for the exact production dependency resolver. */
public final class PluginKernelVerification {
    private PluginKernelVerification() {}

    private static PluginDescriptor plugin(String id, String... required) {
        return new PluginDescriptor(id, List.of(required), List.of());
    }

    private static void expect(List<String> actual, String... expected) {
        if (!actual.equals(List.of(expected))) throw new AssertionError(actual + " != " + List.of(expected));
    }

    private static void rejects(Runnable action, String diagnostic) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            if (!expected.getMessage().contains(diagnostic)) throw new AssertionError(expected);
            return;
        }
        throw new AssertionError("Accepted invalid plugin graph: " + diagnostic);
    }

    public static void verify() {
        expect(PluginPlan.resolve(List.of()));
        expect(PluginPlan.resolve(List.of(plugin("a"), plugin("b"))), "a", "b");
        expect(PluginPlan.resolve(List.of(plugin("consumer", "producer"), plugin("producer"))),
                "producer", "consumer");
        expect(PluginPlan.resolve(List.of(plugin("a", "b", "c"), plugin("b", "d"),
                plugin("c", "d"), plugin("d"))), "d", "b", "c", "a");
        var optional = new PluginDescriptor("consumer", List.of(), List.of("provider"));
        expect(PluginPlan.resolve(List.of(optional)), "consumer");
        expect(PluginPlan.resolve(List.of(optional, plugin("provider"))), "provider", "consumer");
        rejects(() -> PluginPlan.resolve(List.of(plugin("a", "missing"))), "Missing required");
        rejects(() -> PluginPlan.resolve(List.of(plugin("a"), plugin("a"))), "Duplicate plugin");
        rejects(() -> plugin("a", "a"), "Invalid dependency");
        rejects(() -> plugin("a", "b", "b"), "Invalid dependency");
        rejects(() -> new PluginDescriptor("a", List.of("b"), List.of("b")), "Invalid optional");
        rejects(() -> PluginPlan.resolve(List.of(plugin("a", "b"), plugin("b", "a"))), "cycle");
        rejects(() -> PluginPlan.resolve(List.of(plugin("a", "b"), plugin("b", "c"),
                plugin("c", "a"))), "cycle");
        rejects(() -> PluginPlan.resolve(List.of(optional, plugin("provider", "consumer"))), "cycle");
        rejects(() -> plugin("Invalid"), "Invalid plugin id");
        rejects(() -> plugin("valid", "bad-id"), "Invalid plugin id");
        rejects(() -> new PluginDescriptor("valid", List.of(), List.of("bad-id")), "Invalid plugin id");
        rejects(() -> PluginPlan.resolve(List.of(plugin("prefix", "a"),
                plugin("a", "b"), plugin("b", "a"))), "a -> b -> a");
        verifyImmutableSnapshots();
    }

    private static void verifyImmutableSnapshots() {
        var required = new ArrayList<>(List.of("provider"));
        var optional = new ArrayList<String>();
        var descriptor = new PluginDescriptor("consumer", required, optional);
        required.clear();
        optional.add("unexpected");
        expect(descriptor.required(), "provider");
        expect(descriptor.optional());
        var order = PluginPlan.resolve(List.of(descriptor, plugin("provider")));
        expect(order, "provider", "consumer");
        try {
            order.add("unexpected");
            throw new AssertionError("The resolved plan must be immutable");
        } catch (UnsupportedOperationException expected) {
            // The plan cannot be modified by a caller.
        }
    }
}
