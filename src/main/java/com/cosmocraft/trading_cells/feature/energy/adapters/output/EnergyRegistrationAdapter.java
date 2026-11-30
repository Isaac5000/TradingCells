package com.cosmocraft.trading_cells.feature.energy.adapters.output;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.FuelGeneratorBlock;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.FuelGeneratorBlockEntity;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.FuelGeneratorMenu;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.StormStationBlock;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.StormStationBlockEntity;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.StormStationMenu;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.VoltaicCapacitorItem;
import com.cosmocraft.trading_cells.feature.energy.domain.model.StormChargeRules;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.cosmocraft.trading_cells.platform.neoforge.machine.MachineBlockProperties;
import com.cosmocraft.trading_cells.platform.neoforge.registration.Registration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** Owns all persistent FE item and machine identifiers. */
public final class EnergyRegistrationAdapter {
    public static final DeferredItem<VoltaicCapacitorItem> CAPACITOR =
            Registration.ITEMS.register("voltaic_capacitor", () -> new VoltaicCapacitorItem(
                    properties("voltaic_capacitor").stacksTo(1), StormChargeRules.CAPACITY));

    public static final DeferredBlock<StormStationBlock> STATION =
            Registration.BLOCKS.register("storm_station",
                    () -> new StormStationBlock(MachineBlockProperties.villagerShadowed("storm_station")));

    public static final DeferredBlock<FuelGeneratorBlock> GENERATOR =
            Registration.BLOCKS.register("fuel_generator",
                    () -> new FuelGeneratorBlock(MachineBlockProperties.villagerShadowed("fuel_generator")));

    public static final DeferredItem<BlockItem> GENERATOR_ITEM =
            Registration.ITEMS.register("fuel_generator", () -> new BlockItem(
                    GENERATOR.get(), properties("fuel_generator").useBlockDescriptionPrefix()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelGeneratorBlockEntity>>
            GENERATOR_ENTITY = Registration.BLOCK_ENTITY_TYPES.register("fuel_generator",
                    () -> new BlockEntityType<>(FuelGeneratorBlockEntity::new, GENERATOR.get()));

    public static final DeferredHolder<MenuType<?>, MenuType<FuelGeneratorMenu>> GENERATOR_MENU =
            Registration.MENU_TYPES.register("fuel_generator",
                    () -> new MenuType<>(FuelGeneratorMenu::new, FeatureFlags.VANILLA_SET));

    public static final DeferredItem<BlockItem> STATION_ITEM =
            Registration.ITEMS.register("storm_station", () -> new BlockItem(
                    STATION.get(), properties("storm_station").useBlockDescriptionPrefix()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StormStationBlockEntity>>
            STATION_ENTITY = Registration.BLOCK_ENTITY_TYPES.register("storm_station",
                    () -> new BlockEntityType<>(StormStationBlockEntity::new, STATION.get()));

    public static final DeferredHolder<MenuType<?>, MenuType<StormStationMenu>> STATION_MENU =
            Registration.MENU_TYPES.register("storm_station",
                    () -> new MenuType<>(StormStationMenu::new, FeatureFlags.VANILLA_SET));

    private EnergyRegistrationAdapter() {
    }

    private static Item.Properties properties(String id) {
        return new Item.Properties().setId(ResourceKey.create(
                Registries.ITEM, Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, id)));
    }

    public static void load() {
        Registration.ITEMS.addAlias(
                Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, "advanced_voltaic_capacitor"),
                CAPACITOR.getId());
    }
}
