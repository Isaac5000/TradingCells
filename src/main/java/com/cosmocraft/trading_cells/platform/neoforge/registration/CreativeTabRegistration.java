package com.cosmocraft.trading_cells.platform.neoforge.registration;

import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;

import com.cosmocraft.trading_cells.feature.trader.adapters.output.AutotraderRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.breeders.adapters.output.BreederRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.captures.adapters.output.CaptureRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.converter.adapters.output.ConverterRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerEnchantments;
import com.cosmocraft.trading_cells.feature.farmer.adapters.output.FarmerRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.incubators.adapters.output.IncubatorRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.infusion.adapters.output.ArcaneInfuserRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.experience.adapters.output.ExperienceStorageRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.ironfarm.adapters.output.IronFarmRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryEnchantments;
import com.cosmocraft.trading_cells.feature.quarry.adapters.output.QuarryRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.combat.adapters.api.CombatEnchantments;
import com.cosmocraft.trading_cells.feature.combat.adapters.output.CombatRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.MobFarmRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.trader.adapters.output.TraderRegistrationAdapter;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.cosmocraft.trading_cells.feature.logistics.adapters.output.LogisticsRegistrationAdapter;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class CreativeTabRegistration {
    // Declaration order determines the order in Minecraft's creative tab strip.
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ITEMS_TAB =
            Registration.CREATIVE_MODE_TABS.register("trading_cells_items", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + TradingCells.MOD_ID + ".items"))
                    .icon(() -> CaptureRegistrationAdapter.VILLAGER_CAPTURER_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ExperienceStorageRegistrationAdapter.ITEM.get());
                        output.accept(ArcaneInfuserRegistrationAdapter.ITEM.get());
                        LogisticsRegistrationAdapter.pipeItems().forEach(item -> output.accept(item.get()));
                        output.accept(LogisticsRegistrationAdapter.WRENCH_ITEM.get());
                        output.accept(LogisticsRegistrationAdapter.TARGET_SELECTOR_ITEM.get());
                        output.accept(LogisticsRegistrationAdapter.TERMINAL_ITEM.get());
                        output.accept(LogisticsRegistrationAdapter.CRAFTING_TERMINAL_ITEM.get());
                        output.accept(CombatRegistrationAdapter.STORM_SHARD_ITEM.get());
                        output.accept(CombatRegistrationAdapter.BATON.get());
                        output.accept(CombatRegistrationAdapter.WELDER.get());
                        parameters.holders().lookup(Registries.ENCHANTMENT)
                                .flatMap(enchantments -> enchantments.get(FarmerEnchantments.FARMER_TOUCH))
                                .ifPresent(enchantment -> output.accept(EnchantmentHelper.createBook(
                                        new EnchantmentInstance(enchantment, 1)
                                )));
                        parameters.holders().lookup(Registries.ENCHANTMENT)
                                .flatMap(enchantments -> enchantments.get(QuarryEnchantments.MINER_TOUCH))
                                .ifPresent(enchantment -> output.accept(EnchantmentHelper.createBook(
                                        new EnchantmentInstance(enchantment, 1)
                                )));
                        parameters.holders().lookup(Registries.ENCHANTMENT)
                                .flatMap(enchantments -> enchantments.get(Enchantments.SILK_TOUCH))
                                .ifPresent(enchantment -> output.accept(EnchantmentHelper.createBook(
                                        new EnchantmentInstance(enchantment, 2)
                                )));
                        parameters.holders().lookup(Registries.ENCHANTMENT)
                                .flatMap(enchantments -> enchantments.get(CombatEnchantments.WARRIOR_TOUCH))
                                .ifPresent(enchantment -> output.accept(EnchantmentHelper.createBook(
                                        new EnchantmentInstance(enchantment, 1)
                                )));
                        parameters.holders().lookup(Registries.ENCHANTMENT)
                                .flatMap(enchantments -> enchantments.get(CombatEnchantments.DECAPITATION))
                                .ifPresent(enchantment -> output.accept(EnchantmentHelper.createBook(
                                        new EnchantmentInstance(enchantment, 1)
                                )));
                        output.accept(CaptureRegistrationAdapter.VILLAGER_CAPTURER_ITEM.get());
                        output.accept(CaptureRegistrationAdapter.PIGLIN_CAPTURER_ITEM.get());
                        output.accept(CaptureRegistrationAdapter.UNBREAKABLE_VILLAGER_CAPTURER_ITEM.get());
                        output.accept(CaptureRegistrationAdapter.UNBREAKABLE_PIGLIN_CAPTURER_ITEM.get());
                        LogisticsRegistrationAdapter.upgradeItems().forEach(item -> output.accept(item.get()));
                        output.accept(TraderRegistrationAdapter.PIGLIN_BARTER_COPPER_UPGRADE_ITEM.get());
                        output.accept(TraderRegistrationAdapter.PIGLIN_BARTER_IRON_UPGRADE_ITEM.get());
                        output.accept(TraderRegistrationAdapter.PIGLIN_BARTER_GOLD_UPGRADE_ITEM.get());
                        output.accept(TraderRegistrationAdapter.PIGLIN_BARTER_DIAMOND_UPGRADE_ITEM.get());
                        output.accept(TraderRegistrationAdapter.PIGLIN_BARTER_NETHERITE_UPGRADE_ITEM.get());
                        output.accept(QuarryRegistrationAdapter.QUARRY_COPPER_UPGRADE_ITEM.get());
                        output.accept(QuarryRegistrationAdapter.QUARRY_IRON_UPGRADE_ITEM.get());
                        output.accept(QuarryRegistrationAdapter.QUARRY_GOLD_UPGRADE_ITEM.get());
                        output.accept(QuarryRegistrationAdapter.QUARRY_DIAMOND_UPGRADE_ITEM.get());
                        output.accept(QuarryRegistrationAdapter.QUARRY_NETHERITE_UPGRADE_ITEM.get());
                        MobFarmRegistrationAdapter.UPGRADES.forEach(item -> output.accept(item.get()));
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            Registration.CREATIVE_MODE_TABS.register("villager_trader_cage_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + TradingCells.MOD_ID))
                    .icon(() -> TraderRegistrationAdapter.VILLAGER_TRADER_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(TraderRegistrationAdapter.VILLAGER_TRADER_ITEM.get());
                        output.accept(BreederRegistrationAdapter.VILLAGER_BREEDER_ITEM.get());
                        output.accept(IncubatorRegistrationAdapter.VILLAGER_INCUBATOR_ITEM.get());
                        output.accept(FarmerRegistrationAdapter.FARMER_ITEM.get());
                        output.accept(QuarryRegistrationAdapter.QUARRY_ITEM.get());
                        output.accept(AutotraderRegistrationAdapter.AUTOTRADER_ITEM.get());
                        output.accept(IronFarmRegistrationAdapter.IRON_FARM_ITEM.get());
                        output.accept(ConverterRegistrationAdapter.CONVERTER_ITEM.get());
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PIGLIN_MACHINES_TAB =
            Registration.CREATIVE_MODE_TABS.register("piglin_machines_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + TradingCells.MOD_ID + ".piglin_machines"))
                    .icon(() -> TraderRegistrationAdapter.NETHERITE_PIGLIN_BARTERING_CELL_ITEM.get()
                            .getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(TraderRegistrationAdapter.PIGLIN_BARTERING_CELL_ITEM.get());
                        output.accept(TraderRegistrationAdapter.NETHERITE_PIGLIN_BARTERING_CELL_ITEM.get());
                        output.accept(BreederRegistrationAdapter.PIGLIN_BREEDER_ITEM.get());
                        output.accept(IncubatorRegistrationAdapter.PIGLIN_INCUBATOR_ITEM.get());
                        output.accept(FarmerRegistrationAdapter.PIGLIN_FARMER_ITEM.get());
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FARMS_TAB =
            Registration.CREATIVE_MODE_TABS.register("farms_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + TradingCells.MOD_ID + ".farms"))
                    .icon(() -> MobFarmRegistrationAdapter.ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(MobFarmRegistrationAdapter.ITEM.get());
                        output.accept(MobFarmRegistrationAdapter.INTERACTION_ITEM.get());
                        output.accept(MobFarmRegistrationAdapter.WORKBENCH_ITEM.get());
                        output.accept(MobFarmRegistrationAdapter.CREATURE_GENERATOR_ITEM.get());
                        output.accept(MobFarmRegistrationAdapter.STABILIZER_ITEM.get());
                        output.accept(MobFarmRegistrationAdapter.DISPLAY_PEDESTAL_ITEM.get());
                        output.accept(MobFarmRegistrationAdapter.ESSENCE_EXTRACTOR.get());
                        output.accept(MobFarmRegistrationAdapter.EMPTY_VIAL.get());
                        MobFarmRegistrationAdapter.MODEL_BASES.forEach(item -> output.accept(item.get()));
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ELECTRONICS_TAB =
            Registration.CREATIVE_MODE_TABS.register("electronics_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + TradingCells.MOD_ID + ".electronics"))
                    .icon(() -> ElectronicsRegistrationAdapter.CIRCUIT_BOARD.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(EnergyRegistrationAdapter.GENERATOR_ITEM.get());
                        output.accept(EnergyRegistrationAdapter.STATION_ITEM.get());
                        output.accept(EnergyRegistrationAdapter.CAPACITOR.get());
                        output.accept(OilRegistration.DEPOSIT_ITEM.get());
                        output.accept(OilRegistration.DRILL_ITEM.get());
                        output.accept(OilRegistration.FRAME_ITEM.get());
                        output.accept(OilRegistration.MOTOR_ITEM.get());
                        output.accept(OilRegistration.ENERGY_PORT_ITEM.get());
                        output.accept(OilRegistration.OUTPUT_PORT_ITEM.get());
                        output.accept(OilRegistration.BUCKET.get());
                        ElectronicsRegistrationAdapter.machineItems().forEach(item -> output.accept(item.get()));
                        ElectronicsRegistrationAdapter.components().forEach(item -> output.accept(item.get()));
                    })
                    .build());

    private CreativeTabRegistration() {
    }

    public static void load() {
        // Forces class loading so the DeferredRegister entries are created.
    }
}