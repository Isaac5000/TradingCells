package com.cosmocraft.trading_cells.performance;

import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineBlock;
import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineBlockEntity;
import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialRecipes;
import com.cosmocraft.trading_cells.feature.electronics.adapters.output.client.IndustrialMachineRenderer;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/** Development-only workload. Never packaged in Trading Cells. */
final class AssemblerBenchmarkFixture {
    private final int count, edge;
    private final boolean active;
    private final String view;
    private final BooleanSupplier positioned;
    private final IndustrialMachineBlockEntity[] machines;
    private volatile boolean ready;
    private volatile boolean measuring;
    private volatile int minRunning = Integer.MAX_VALUE, maxRunning, serverSamples;
    private int visibleMin = Integer.MAX_VALUE, visibleMax, nearbyMin = Integer.MAX_VALUE, nearbyMax, renderSamples;
    private int ticks;

    static AssemblerBenchmarkFixture create(String scenario, BooleanSupplier positioned) {
        if (!scenario.startsWith("assembler-")) return null;
        String[] tokens = scenario.split("-");
        if (tokens.length != 4) throw new IllegalArgumentException(scenario);
        return new AssemblerBenchmarkFixture(Integer.parseInt(tokens[1]), tokens[2], tokens[3], positioned);
    }

    private AssemblerBenchmarkFixture(int count, String state, String view, BooleanSupplier positioned) {
        if (count != 1 && count != 64 && count != 256 && count != 1024) throw new IllegalArgumentException("count");
        if (!state.equals("active") && !state.equals("idle")) throw new IllegalArgumentException("state");
        if (!List.of("visible", "away", "distant").contains(view)) throw new IllegalArgumentException("view");
        this.count = count;
        this.edge = (int) Math.sqrt(count);
        this.active = state.equals("active");
        this.view = view;
        this.positioned = positioned;
        this.machines = new IndustrialMachineBlockEntity[count];
        NeoForge.EVENT_BUS.addListener(this::serverTick);
        NeoForge.EVENT_BUS.addListener(this::renderSample);
    }

    boolean ready() { return ready; }
    void begin() { measuring = true; }

    private void serverTick(ServerTickEvent.Post event) {
        if (!positioned.getAsBoolean()) return;
        if (!ready) {
            var level = event.getServer().overworld();
            for (int i = 0; i < count; i++) {
                BlockPos pos = new BlockPos(64 + i % edge, 80 + i / edge, 64);
                if (level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false) == null) return;
                if (!(level.getBlockEntity(pos) instanceof IndustrialMachineBlockEntity machine)
                        || !(machine.getBlockState().getBlock() instanceof IndustrialMachineBlock block)
                        || block.kind() != IndustrialMachineKind.ASSEMBLER) return;
                machines[i] = machine;
            }
            if (active) {
                var recipes = IndustrialRecipes.recipes(IndustrialMachineKind.ASSEMBLER);
                for (int i = 0; i < count; i++) {
                    var machine = machines[i];
                    var recipe = recipes.get(i % recipes.size());
                    for (int slot = 0; slot < recipe.parts().size(); slot++) {
                        machine.setItem(slot, new ItemStack(recipe.parts().get(slot).item(), 64));
                    }
                    recharge(machine);
                }
            }
            ready = true;
            return;
        }

        // Replenish only in the disposable fixture, identically in both arms.
        if (++ticks % 5 == 0 && active) {
            for (var machine : machines) {
                recharge(machine);
                if (machine.getItem(3).getCount() >= 48) machine.removeItem(3, 48);
            }
        }
        if (measuring && ticks % 20 == 0) {
            int running = 0;
            for (var machine : machines) if (machine.motion().running()) running++;
            minRunning = Math.min(minRunning, running);
            maxRunning = Math.max(maxRunning, running);
            serverSamples++;
        }
    }

    private static void recharge(IndustrialMachineBlockEntity machine) {
        try (var transaction = Transaction.openRoot()) {
            var energy = machine.energyHandler();
            int remaining = 16000 - machine.storedFE();
            while (remaining > 0) {
                int accepted = energy.insert(Math.min(remaining, 1024), transaction);
                if (accepted == 0) break;
                remaining -= accepted;
            }
            transaction.commit();
        }
    }

    private void renderSample(ExtractLevelRenderStateEvent event) {
        if (!measuring) return;
        var level = event.getRenderState();
        int visible = 0, nearby = 0;
        for (var state : level.blockEntityRenderStates) {
            if (!(state instanceof IndustrialMachineRenderer.State)) continue;
            var pos = state.blockPos;
            if (pos.getZ() != 64 || pos.getX() < 64 || pos.getX() >= 64 + edge
                    || pos.getY() < 80 || pos.getY() >= 80 + edge) continue;
            visible++;
            if (pos.distToCenterSqr(level.cameraRenderState.pos.x, level.cameraRenderState.pos.y,
                    level.cameraRenderState.pos.z) < 32 * 32) nearby++;
        }
        visibleMin = Math.min(visibleMin, visible);
        visibleMax = Math.max(visibleMax, visible);
        nearbyMin = Math.min(nearbyMin, nearby);
        nearbyMax = Math.max(nearbyMax, nearby);
        renderSamples++;
    }

    void finish(Path output) throws IOException {
        measuring = false;
        if (!ready || serverSamples < 2 || renderSamples < 2) throw new IllegalStateException("Incomplete assembler workload");
        int expected = active ? count : 0;
        if (minRunning != expected || maxRunning != expected) throw new IllegalStateException("Unexpected assembler activity");
        if (view.equals("away") && visibleMax != 0) throw new IllegalStateException("Away workload extracted machines");
        if (view.equals("distant") && (nearbyMax != 0 || visibleMax == 0)) throw new IllegalStateException("Invalid distant workload");
        if (view.equals("visible") && nearbyMax == 0) throw new IllegalStateException("No nearby assembly render state");
        Files.writeString(output.resolve("assembler-observed.csv"),
                "machines,min_running,max_running,server_samples,min_visible,max_visible,min_nearby,max_nearby,render_samples\n"
                + String.format(Locale.ROOT,"%d,%d,%d,%d,%d,%d,%d,%d,%d%n", count,minRunning,maxRunning,
                serverSamples,visibleMin,visibleMax,nearbyMin,nearbyMax,renderSamples));
    }
}
