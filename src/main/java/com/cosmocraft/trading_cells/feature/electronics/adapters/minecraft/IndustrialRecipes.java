package com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jspecify.annotations.Nullable;

/** Built-in, positional three-input recipes; constructed only after registries are bound. */
public final class IndustrialRecipes {
    public record Part(Item item, int count) {}

    public record Recipe(String id, List<Part> parts, Item output, int count, int experience) {
        public Recipe {
            parts = List.copyOf(parts);
        }

        boolean matches(Container container) {
            for (int slot = 0; slot < 3; slot++) {
                ItemStack stack = container.getItem(slot);
                if (slot >= parts.size()) {
                    if (!stack.isEmpty()) { return false; }
                } else {
                    Part part = parts.get(slot);
                    if (!stack.is(part.item()) || !stack.getComponentsPatch().isEmpty()
                            || stack.getCount() < part.count()) { return false; }
                }
            }
            return true;
        }
    }

    private static final List<Recipe> PRESS = List.of(
            recipe(ElectronicsRegistrationAdapter.COPPER_PLATE, 2, 0, part(Items.COPPER_INGOT, 1)),
            recipe(ElectronicsRegistrationAdapter.IRON_PLATE, 2, 0, part(Items.IRON_INGOT, 1)),
            recipe(ElectronicsRegistrationAdapter.GOLD_PLATE, 2, 0, part(Items.GOLD_INGOT, 1)),
            recipe(ElectronicsRegistrationAdapter.CONDUCTIVE_WIRE, 4, 0,
                    part(ElectronicsRegistrationAdapter.COPPER_PLATE, 1)));
    private static final List<Recipe> REFINERY = List.of(
            recipe(ElectronicsRegistrationAdapter.SILICON_WAFER, 2, 0, part(Items.QUARTZ, 2)),
            recipe(ElectronicsRegistrationAdapter.INSULATING_MATERIAL, 2, 0,
                    part(Items.SLIME_BALL, 2)));
    private static final List<Recipe> LITHOGRAPHY = List.of(
            recipe(ElectronicsRegistrationAdapter.LOGIC_MICROCHIP, 2, 0,
                    part(ElectronicsRegistrationAdapter.SILICON_WAFER, 1),
                    part(ElectronicsRegistrationAdapter.GOLD_PLATE, 1), part(Items.REDSTONE, 2)),
            recipe(ElectronicsRegistrationAdapter.ANALOG_MICROCHIP, 2, 0,
                    part(ElectronicsRegistrationAdapter.SILICON_WAFER, 1),
                    part(ElectronicsRegistrationAdapter.GOLD_PLATE, 1),
                    part(Items.QUARTZ, 2)),
            recipe(ElectronicsRegistrationAdapter.POWER_SEMICONDUCTOR, 2, 0,
                    part(ElectronicsRegistrationAdapter.SILICON_WAFER, 1),
                    part(ElectronicsRegistrationAdapter.COPPER_PLATE, 1),
                    part(Items.REDSTONE, 2)));
    private static final List<Recipe> ASSEMBLER = List.of(
            recipe(ElectronicsRegistrationAdapter.CIRCUIT_BOARD, 2, 0,
                    part(ElectronicsRegistrationAdapter.COPPER_PLATE, 1),
                    part(ElectronicsRegistrationAdapter.SILICON_WAFER, 1), part(Items.REDSTONE, 1)),
            recipe(ElectronicsRegistrationAdapter.ELECTROMAGNETIC_COIL, 2, 0,
                    part(ElectronicsRegistrationAdapter.COPPER_PLATE, 2), part(ElectronicsRegistrationAdapter.IRON_PLATE, 1)),
            recipe(ElectronicsRegistrationAdapter.MICROCAPACITOR, 2, 0,
                    part(ElectronicsRegistrationAdapter.COPPER_PLATE, 1), part(Items.QUARTZ, 1), part(Items.REDSTONE, 1)),
            recipe(ElectronicsRegistrationAdapter.MEMORY_CRYSTAL, 2, 0,
                    part(Items.AMETHYST_SHARD, 2), part(Items.LAPIS_LAZULI, 2)),
            recipe(ElectronicsRegistrationAdapter.PROCESSING_UNIT, 1, 0,
                    part(ElectronicsRegistrationAdapter.CIRCUIT_BOARD, 1),
                    part(ElectronicsRegistrationAdapter.LOGIC_MICROCHIP, 2),
                    part(ElectronicsRegistrationAdapter.MICROCAPACITOR, 1)),
            recipe(ElectronicsRegistrationAdapter.MEMORY_MODULE, 1, 0,
                    part(ElectronicsRegistrationAdapter.CIRCUIT_BOARD, 1),
                    part(ElectronicsRegistrationAdapter.LOGIC_MICROCHIP, 1),
                    part(ElectronicsRegistrationAdapter.MEMORY_CRYSTAL, 2)),
            recipe(ElectronicsRegistrationAdapter.IO_INTERFACE, 1, 0,
                    part(ElectronicsRegistrationAdapter.CIRCUIT_BOARD, 1),
                    part(ElectronicsRegistrationAdapter.LOGIC_MICROCHIP, 1),
                    part(ElectronicsRegistrationAdapter.GOLD_PLATE, 1)),
            recipe(ElectronicsRegistrationAdapter.OSCILLATOR_CRYSTAL, 2, 0,
                    part(Items.QUARTZ, 2),
                    part(ElectronicsRegistrationAdapter.GOLD_PLATE, 1),
                    part(ElectronicsRegistrationAdapter.CONDUCTIVE_WIRE, 1)),
            recipe(ElectronicsRegistrationAdapter.OPTICAL_LENS, 2, 0,
                    part(Items.GLASS, 2),
                    part(Items.QUARTZ, 1)),
            recipe(ElectronicsRegistrationAdapter.CONTROL_UNIT, 1, 0,
                    part(ElectronicsRegistrationAdapter.CIRCUIT_BOARD, 1),
                    part(ElectronicsRegistrationAdapter.LOGIC_MICROCHIP, 1),
                    part(ElectronicsRegistrationAdapter.ANALOG_MICROCHIP, 1)),
            recipe(ElectronicsRegistrationAdapter.POWER_REGULATOR, 1, 0,
                    part(ElectronicsRegistrationAdapter.POWER_SEMICONDUCTOR, 1),
                    part(ElectronicsRegistrationAdapter.MICROCAPACITOR, 2),
                    part(ElectronicsRegistrationAdapter.ELECTROMAGNETIC_COIL, 1)),
            recipe(ElectronicsRegistrationAdapter.POWER_CONTROLLER, 1, 0,
                    part(ElectronicsRegistrationAdapter.POWER_REGULATOR, 1),
                    part(ElectronicsRegistrationAdapter.CONTROL_UNIT, 1),
                    part(ElectronicsRegistrationAdapter.POWER_SEMICONDUCTOR, 1)),
            recipe(ElectronicsRegistrationAdapter.ENERGY_CELL, 1, 0,
                    part(ElectronicsRegistrationAdapter.COPPER_PLATE, 2),
                    part(ElectronicsRegistrationAdapter.MICROCAPACITOR, 2),
                    part(ElectronicsRegistrationAdapter.INSULATING_MATERIAL, 1)),
            recipe(ElectronicsRegistrationAdapter.SENSOR_MODULE, 1, 0,
                    part(ElectronicsRegistrationAdapter.ANALOG_MICROCHIP, 1),
                    part(ElectronicsRegistrationAdapter.CIRCUIT_BOARD, 1),
                    part(ElectronicsRegistrationAdapter.OSCILLATOR_CRYSTAL, 1)),
            recipe(ElectronicsRegistrationAdapter.NAVIGATION_MODULE, 1, 0,
                    part(ElectronicsRegistrationAdapter.SENSOR_MODULE, 1),
                    part(ElectronicsRegistrationAdapter.CONTROL_UNIT, 1),
                    part(Items.COMPASS, 1)),
            recipe(ElectronicsRegistrationAdapter.COMMUNICATION_MODULE, 1, 0,
                    part(ElectronicsRegistrationAdapter.IO_INTERFACE, 1),
                    part(ElectronicsRegistrationAdapter.OSCILLATOR_CRYSTAL, 1),
                    part(ElectronicsRegistrationAdapter.ELECTROMAGNETIC_COIL, 1)),
            recipe(ElectronicsRegistrationAdapter.ELECTRIC_MOTOR, 1, 0,
                    part(ElectronicsRegistrationAdapter.ELECTROMAGNETIC_COIL, 2),
                    part(ElectronicsRegistrationAdapter.IRON_PLATE, 2),
                    part(ElectronicsRegistrationAdapter.CONDUCTIVE_WIRE, 1)),
            recipe(ElectronicsRegistrationAdapter.ELECTROMECHANICAL_ACTUATOR, 1, 0,
                    part(ElectronicsRegistrationAdapter.ELECTRIC_MOTOR, 1),
                    part(ElectronicsRegistrationAdapter.IRON_PLATE, 1),
                    part(ElectronicsRegistrationAdapter.CONTROL_UNIT, 1)),
            recipe(ElectronicsRegistrationAdapter.OPTOELECTRONIC_MODULE, 1, 0,
                    part(ElectronicsRegistrationAdapter.OPTICAL_LENS, 1),
                    part(ElectronicsRegistrationAdapter.ANALOG_MICROCHIP, 1),
                    part(ElectronicsRegistrationAdapter.CIRCUIT_BOARD, 1)),
            recipe(ElectronicsRegistrationAdapter.DISPLAY_MODULE, 1, 0,
                    part(ElectronicsRegistrationAdapter.IO_INTERFACE, 1),
                    part(Items.GLASS, 2),
                    part(Items.GLOWSTONE_DUST, 1)),
            recipe(ElectronicsRegistrationAdapter.ACOUSTIC_TRANSDUCER, 1, 0,
                    part(ElectronicsRegistrationAdapter.ELECTROMAGNETIC_COIL, 1),
                    part(ElectronicsRegistrationAdapter.IRON_PLATE, 1),
                    part(ElectronicsRegistrationAdapter.INSULATING_MATERIAL, 1)));
    private static final List<Recipe> SYNTHESIZER = List.of(
            recipe(ElectronicsRegistrationAdapter.QUANTUM_COPROCESSOR, 1, 1000,
                    part(ElectronicsRegistrationAdapter.PROCESSING_UNIT, 1),
                    part(Items.DIAMOND, 1), part(ElectronicsRegistrationAdapter.MEMORY_CRYSTAL, 2)),
            recipe(ElectronicsRegistrationAdapter.CONTAINMENT_MATRIX, 1, 1500,
                    part(ElectronicsRegistrationAdapter.ELECTROMAGNETIC_COIL, 2),
                    part(Items.CRYING_OBSIDIAN, 1), part(Items.AMETHYST_SHARD, 2)),
            recipe(ElectronicsRegistrationAdapter.VIRTUALIZATION_CORE, 1, 3000,
                    part(ElectronicsRegistrationAdapter.QUANTUM_COPROCESSOR, 1),
                    part(ElectronicsRegistrationAdapter.CONTAINMENT_MATRIX, 1),
                    part(ElectronicsRegistrationAdapter.MEMORY_MODULE, 1)),
            recipe(ElectronicsRegistrationAdapter.SUPERCONDUCTOR, 2, 1000,
                    part(ElectronicsRegistrationAdapter.CONDUCTIVE_WIRE, 4),
                    part(Items.DIAMOND, 1),
                    part(Items.AMETHYST_SHARD, 2)),
            recipe(ElectronicsRegistrationAdapter.FIELD_EMITTER, 1, 2000,
                    part(ElectronicsRegistrationAdapter.CONTAINMENT_MATRIX, 1),
                    part(ElectronicsRegistrationAdapter.SUPERCONDUCTOR, 2),
                    part(ElectronicsRegistrationAdapter.POWER_CONTROLLER, 1)),
            recipe(ElectronicsRegistrationAdapter.AI_CORE, 1, 3000,
                    part(ElectronicsRegistrationAdapter.QUANTUM_COPROCESSOR, 1),
                    part(ElectronicsRegistrationAdapter.MEMORY_MODULE, 2),
                    part(ElectronicsRegistrationAdapter.CONTROL_UNIT, 1)));

    // Immutable index built once, after item registration. Preserve declaration order
    // within each bucket, including the original positional matching semantics.
    private static final Map<IndustrialMachineKind, Map<Item, List<Recipe>>> BY_FIRST_ITEM = indexRecipes();

    private IndustrialRecipes() {}

    private static Map<IndustrialMachineKind, Map<Item, List<Recipe>>> indexRecipes() {
        var result = new EnumMap<IndustrialMachineKind, Map<Item, List<Recipe>>>(IndustrialMachineKind.class);
        for (IndustrialMachineKind kind : IndustrialMachineKind.values()) {
            var groups = new HashMap<Item, List<Recipe>>();
            for (Recipe recipe : recipes(kind)) {
                groups.computeIfAbsent(recipe.parts().getFirst().item(), key -> new ArrayList<>()).add(recipe);
            }
            groups.replaceAll((item, group) -> List.copyOf(group));
            result.put(kind, Map.copyOf(groups));
        }
        return Map.copyOf(result);
    }

    /** Immutable recipe definitions shared by processing and recipe viewers. */
    public static List<Recipe> recipes(IndustrialMachineKind kind) {
        return switch (kind) {
            case PRESS -> PRESS;
            case REFINERY -> REFINERY;
            case LITHOGRAPHY -> LITHOGRAPHY;
            case ASSEMBLER -> ASSEMBLER;
            case SYNTHESIZER -> SYNTHESIZER;
        };
    }

    /** Maximum positional input count across the recipes of this machine. */
    public static int inputSlotCount(IndustrialMachineKind kind) {
        return recipes(kind).stream().mapToInt(recipe -> recipe.parts().size()).max().orElseThrow();
    }

    static @Nullable Recipe match(IndustrialMachineKind kind, Container container) {
        ItemStack first = container.getItem(0);
        if (first.isEmpty() || !first.getComponentsPatch().isEmpty()) {
            return null;
        }
        List<Recipe> candidates = BY_FIRST_ITEM.get(kind).get(first.getItem());
        if (candidates == null) {
            return null;
        }
        for (int i = 0; i < candidates.size(); i++) {
            Recipe recipe = candidates.get(i);
            if (recipe.matches(container)) {
                return recipe;
            }
        }
        return null;
    }

    static boolean accepts(IndustrialMachineKind kind, int slot, ItemStack stack) {
        if (slot < 0 || slot >= 3 || stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) { return false; }
        for (Recipe recipe : recipes(kind)) {
            if (slot < recipe.parts().size() && stack.is(recipe.parts().get(slot).item())) {
                return true;
            }
        }
        return false;
    }

    private static Part part(Item item, int count) { return new Part(item, count); }
    private static Part part(DeferredItem<Item> item, int count) { return part(item.get(), count); }

    private static Recipe recipe(DeferredItem<Item> output, int count, int experience, Part... parts) {
        return new Recipe(output.getId().getPath(), List.of(parts), output.get(), count, experience);
    }
}
