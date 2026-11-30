package com.cosmocraft.trading_cells.feature.electronics.adapters.output;

import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineBlock;
import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineBlockEntity;
import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineMenu;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.cosmocraft.trading_cells.platform.neoforge.machine.MachineBlockProperties;
import com.cosmocraft.trading_cells.platform.neoforge.registration.Registration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** All additive electronics registry IDs are owned by this feature. */
public final class ElectronicsRegistrationAdapter {
    public static final DeferredItem<Item> COPPER_PLATE = component("copper_plate");
    public static final DeferredItem<Item> IRON_PLATE = component("iron_plate");
    public static final DeferredItem<Item> GOLD_PLATE = component("gold_plate");
    public static final DeferredItem<Item> SILICON_WAFER = component("silicon_wafer");
    public static final DeferredItem<Item> CIRCUIT_BOARD = component("circuit_board");
    public static final DeferredItem<Item> LOGIC_MICROCHIP = component("logic_microchip");
    public static final DeferredItem<Item> ELECTROMAGNETIC_COIL = component("electromagnetic_coil");
    public static final DeferredItem<Item> MICROCAPACITOR = component("microcapacitor");
    public static final DeferredItem<Item> MEMORY_CRYSTAL = component("memory_crystal");
    public static final DeferredItem<Item> PROCESSING_UNIT = component("processing_unit");
    public static final DeferredItem<Item> MEMORY_MODULE = component("memory_module");
    public static final DeferredItem<Item> IO_INTERFACE = component("io_interface");
    public static final DeferredItem<Item> QUANTUM_COPROCESSOR = component("quantum_coprocessor");
    public static final DeferredItem<Item> CONTAINMENT_MATRIX = component("containment_matrix");
    public static final DeferredItem<Item> VIRTUALIZATION_CORE = component("virtualization_core");

    public static final DeferredItem<Item> CONDUCTIVE_WIRE = component("conductive_wire");
    public static final DeferredItem<Item> INSULATING_MATERIAL = component("insulating_material");
    public static final DeferredItem<Item> ANALOG_MICROCHIP = component("analog_microchip");
    public static final DeferredItem<Item> POWER_SEMICONDUCTOR = component("power_semiconductor");
    public static final DeferredItem<Item> OSCILLATOR_CRYSTAL = component("oscillator_crystal");
    public static final DeferredItem<Item> OPTICAL_LENS = component("optical_lens");
    public static final DeferredItem<Item> CONTROL_UNIT = component("control_unit");
    public static final DeferredItem<Item> POWER_REGULATOR = component("power_regulator");
    public static final DeferredItem<Item> POWER_CONTROLLER = component("power_controller");
    public static final DeferredItem<Item> ENERGY_CELL = component("energy_cell");
    public static final DeferredItem<Item> SENSOR_MODULE = component("sensor_module");
    public static final DeferredItem<Item> NAVIGATION_MODULE = component("navigation_module");
    public static final DeferredItem<Item> COMMUNICATION_MODULE = component("communication_module");
    public static final DeferredItem<Item> ELECTRIC_MOTOR = component("electric_motor");
    public static final DeferredItem<Item> ELECTROMECHANICAL_ACTUATOR = component("electromechanical_actuator");
    public static final DeferredItem<Item> OPTOELECTRONIC_MODULE = component("optoelectronic_module");
    public static final DeferredItem<Item> DISPLAY_MODULE = component("display_module");
    public static final DeferredItem<Item> ACOUSTIC_TRANSDUCER = component("acoustic_transducer");
    public static final DeferredItem<Item> SUPERCONDUCTOR = component("superconductor");
    public static final DeferredItem<Item> FIELD_EMITTER = component("field_emitter");
    public static final DeferredItem<Item> AI_CORE = component("ai_core");

    private static final List<DeferredItem<Item>> COMPONENTS = List.of(
            COPPER_PLATE, IRON_PLATE, GOLD_PLATE,
            SILICON_WAFER, CONDUCTIVE_WIRE, INSULATING_MATERIAL,
            CIRCUIT_BOARD, LOGIC_MICROCHIP, ELECTROMAGNETIC_COIL,
            MICROCAPACITOR, MEMORY_CRYSTAL, ANALOG_MICROCHIP,
            POWER_SEMICONDUCTOR, OSCILLATOR_CRYSTAL, OPTICAL_LENS,
            PROCESSING_UNIT, MEMORY_MODULE, IO_INTERFACE,
            CONTROL_UNIT, POWER_REGULATOR, POWER_CONTROLLER,
            ENERGY_CELL, SENSOR_MODULE, NAVIGATION_MODULE,
            COMMUNICATION_MODULE, ELECTRIC_MOTOR, ELECTROMECHANICAL_ACTUATOR,
            OPTOELECTRONIC_MODULE, DISPLAY_MODULE, ACOUSTIC_TRANSDUCER,
            QUANTUM_COPROCESSOR, CONTAINMENT_MATRIX, VIRTUALIZATION_CORE,
            SUPERCONDUCTOR, FIELD_EMITTER, AI_CORE);

    private static final Map<IndustrialMachineKind, DeferredBlock<IndustrialMachineBlock>> BLOCKS =
            new EnumMap<>(IndustrialMachineKind.class);
    private static final Map<IndustrialMachineKind, DeferredItem<BlockItem>> MACHINE_ITEMS =
            new EnumMap<>(IndustrialMachineKind.class);

    static {
        for (IndustrialMachineKind kind : IndustrialMachineKind.values()) {
            var block = Registration.BLOCKS.register(kind.id(), () ->
                    new IndustrialMachineBlock(kind, MachineBlockProperties.villagerShadowed(kind.id())));
            BLOCKS.put(kind, block);
            MACHINE_ITEMS.put(kind, Registration.ITEMS.register(kind.id(), () ->
                    new BlockItem(block.get(), properties(kind.id()).useBlockDescriptionPrefix())));
        }
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IndustrialMachineBlockEntity>> ENTITY =
            Registration.BLOCK_ENTITY_TYPES.register("industrial_machine", () ->
                    new BlockEntityType<>(IndustrialMachineBlockEntity::new,
                            BLOCKS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)));
    public static final DeferredHolder<MenuType<?>, MenuType<IndustrialMachineMenu>> MENU =
            Registration.MENU_TYPES.register("industrial_machine", () ->
                    new MenuType<>(IndustrialMachineMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<IndustrialMachineMenu>> COMPACT_MENU =
            Registration.MENU_TYPES.register("industrial_machine_compact", () ->
                    new MenuType<>(IndustrialMachineMenu::compact, FeatureFlags.VANILLA_SET));

    private ElectronicsRegistrationAdapter() {}

    public static List<DeferredItem<Item>> components() { return COMPONENTS; }
    public static List<DeferredItem<BlockItem>> machineItems() { return List.copyOf(MACHINE_ITEMS.values()); }
    public static DeferredBlock<IndustrialMachineBlock> block(IndustrialMachineKind kind) { return BLOCKS.get(kind); }

    private static DeferredItem<Item> component(String id) {
        return Registration.ITEMS.register(id, () -> new Item(properties(id)));
    }

    private static Item.Properties properties(String id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, id)));
    }

    public static void load() {
        // Force declarations before the shared registries are connected.
    }
}
