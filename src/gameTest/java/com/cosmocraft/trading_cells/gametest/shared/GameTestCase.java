package com.cosmocraft.trading_cells.gametest.shared;

import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

/** Stable registration contract shared by feature-oriented GameTest suites. */
public record GameTestCase(String name, int maxTicks, Consumer<GameTestHelper> function, Identifier structure) {
    public GameTestCase(String name, int maxTicks, Consumer<GameTestHelper> function) {
        this(name, maxTicks, function, Identifier.fromNamespaceAndPath("minecraft", "empty"));
    }
}