package com.cosmocraft.trading_cells.feature.mobfarm.adapters.output;

import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EntityEssenceItem;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EntityInteractionFarmBlock;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EntityInteractionFarmBlockEntity;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EntityInteractionFarmMenu;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.interaction.InteractionHarvestDispatcher;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureModelBaseItem;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceStabilizerBlock;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceStabilizerBlockEntity;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceStabilizerMenu;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceStabilizationRecipe;
import com.cosmocraft.trading_cells.feature.mobfarm.domain.model.EssenceTier;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceExtractorItem;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceWorkbenchBlock;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceWorkbenchBlockEntity;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EssenceWorkbenchMenu;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.MobFarmBlock;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.MobFarmBlockEntity;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.MobFarmMenu;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.MobFarmUpgradeItem;
import com.cosmocraft.trading_cells.platform.neoforge.machine.MachineBlockProperties;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import com.cosmocraft.trading_cells.platform.neoforge.registration.Registration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class MobFarmRegistrationAdapter {
    public static final DeferredBlock<com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureDisplayPedestalBlock>
            DISPLAY_PEDESTAL = Registration.BLOCKS.register("creature_display_pedestal",
                    () -> new com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureDisplayPedestalBlock(
                            MachineBlockProperties.villager("creature_display_pedestal")
                                    .lightLevel(state -> state.getValue(com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureDisplayPedestalBlock.HALF)
                                            == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER ? 4 : 0)));
    public static final DeferredItem<BlockItem> DISPLAY_PEDESTAL_ITEM = Registration.ITEMS.register("creature_display_pedestal",
            () -> new BlockItem(DISPLAY_PEDESTAL.get(), properties("creature_display_pedestal").useBlockDescriptionPrefix()));
    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureDisplayPedestalBlockEntity>>
            DISPLAY_PEDESTAL_BLOCK_ENTITY = Registration.BLOCK_ENTITY_TYPES.register("creature_display_pedestal",
                    () -> new BlockEntityType<>(
                            com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureDisplayPedestalBlockEntity::new,
                            DISPLAY_PEDESTAL.get()));
    public static final DeferredBlock<com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureGeneratorBlock> CREATURE_GENERATOR = Registration.BLOCKS.register("creature_generator",
            () -> new com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureGeneratorBlock(MachineBlockProperties.villager("creature_generator")));
    public static final DeferredItem<BlockItem> CREATURE_GENERATOR_ITEM = Registration.ITEMS.register("creature_generator",
            () -> new BlockItem(CREATURE_GENERATOR.get(), properties("creature_generator").useBlockDescriptionPrefix()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureGeneratorBlockEntity>> CREATURE_GENERATOR_BLOCK_ENTITY =
            Registration.BLOCK_ENTITY_TYPES.register("creature_generator", () -> new BlockEntityType<>(com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.CreatureGeneratorBlockEntity::new, CREATURE_GENERATOR.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<EssenceWorkbenchMenu>> CREATURE_GENERATOR_MENU = Registration.MENU_TYPES.register("creature_generator",
            () -> new MenuType<>(EssenceWorkbenchMenu::creatureGenerator, FeatureFlags.VANILLA_SET));
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> GENERIC_SPAWN_EGG = Registration.ITEMS.register("generic_spawn_egg",
            () -> new net.minecraft.world.item.SpawnEggItem(properties("generic_spawn_egg")));
    public static final DeferredBlock<EntityInteractionFarmBlock> INTERACTION_BLOCK = Registration.BLOCKS.register("entity_interaction_farm",
            () -> new EntityInteractionFarmBlock(MachineBlockProperties.villager("entity_interaction_farm")));
    public static final DeferredItem<BlockItem> INTERACTION_ITEM = Registration.ITEMS.register("entity_interaction_farm",
            () -> new BlockItem(INTERACTION_BLOCK.get(), properties("entity_interaction_farm").useBlockDescriptionPrefix()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EntityInteractionFarmBlockEntity>> INTERACTION_BLOCK_ENTITY =
            Registration.BLOCK_ENTITY_TYPES.register("entity_interaction_farm", () -> new BlockEntityType<>(EntityInteractionFarmBlockEntity::new, INTERACTION_BLOCK.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<EntityInteractionFarmMenu>> INTERACTION_MENU =
            Registration.MENU_TYPES.register("entity_interaction_farm", () -> new MenuType<>(EntityInteractionFarmMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredBlock<MobFarmBlock> BLOCK = Registration.BLOCKS.register("mob_farm",
            () -> new MobFarmBlock(MachineBlockProperties.villager("mob_farm")));
    public static final DeferredItem<BlockItem> ITEM = Registration.ITEMS.register("mob_farm",
            () -> new BlockItem(BLOCK.get(), properties("mob_farm").useBlockDescriptionPrefix()));
    public static final DeferredBlock<EssenceWorkbenchBlock> ESSENCE_WORKBENCH = Registration.BLOCKS.register("essence_workbench",
            () -> new EssenceWorkbenchBlock(MachineBlockProperties.villager("essence_workbench")));
    public static final DeferredItem<BlockItem> WORKBENCH_ITEM = Registration.ITEMS.register("essence_workbench",
            () -> new BlockItem(ESSENCE_WORKBENCH.get(), properties("essence_workbench").useBlockDescriptionPrefix()));
    public static final DeferredItem<EntityEssenceItem> ENTITY_ESSENCE = Registration.ITEMS.register("entity_essence",
            () -> new EntityEssenceItem(properties("entity_essence").stacksTo(1), false));
    public static final DeferredItem<EntityEssenceItem> ENTITY_MODULE = Registration.ITEMS.register("entity_module",
            () -> new EntityEssenceItem(properties("entity_module").stacksTo(1), true));
    public static final DeferredItem<Item> EMPTY_VIAL = Registration.ITEMS.register("empty_essence_vial",
            () -> new Item(properties("empty_essence_vial")));
    public static final DeferredItem<EntityEssenceItem> RAW_ESSENCE = Registration.ITEMS.register("raw_creature_essence_vial",
            () -> new EntityEssenceItem(properties("raw_creature_essence_vial").stacksTo(1), false));
    public static final List<DeferredItem<CreatureModelBaseItem>> MODEL_BASES = registerBases();
    public static final DeferredItem<EssenceExtractorItem> ESSENCE_EXTRACTOR = Registration.ITEMS.register("essence_extractor",
            () -> new EssenceExtractorItem(properties("essence_extractor").durability(256)));
    public static final List<DeferredItem<MobFarmUpgradeItem>> UPGRADES = registerUpgrades();
    public static final DeferredBlock<EssenceStabilizerBlock> STABILIZER = Registration.BLOCKS.register("essence_stabilizer",
            () -> new EssenceStabilizerBlock(MachineBlockProperties.villager("essence_stabilizer")));
    public static final DeferredItem<BlockItem> STABILIZER_ITEM = Registration.ITEMS.register("essence_stabilizer",
            () -> new BlockItem(STABILIZER.get(), properties("essence_stabilizer").useBlockDescriptionPrefix()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EssenceStabilizerBlockEntity>> STABILIZER_BLOCK_ENTITY =
            Registration.BLOCK_ENTITY_TYPES.register("essence_stabilizer",
                    () -> new BlockEntityType<>(EssenceStabilizerBlockEntity::new, STABILIZER.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<EssenceStabilizerMenu>> STABILIZER_MENU =
            Registration.MENU_TYPES.register("essence_stabilizer", () -> new MenuType<>(EssenceStabilizerMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<EssenceStabilizationRecipe>> STABILIZATION_SERIALIZER =
            Registration.RECIPE_SERIALIZERS.register("essence_stabilization", () -> EssenceStabilizationRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeType<?>, RecipeType<EssenceStabilizationRecipe>> STABILIZATION_TYPE =
            Registration.RECIPE_TYPES.register("essence_stabilization",
                    () -> RecipeType.simple(Identifier.fromNamespaceAndPath("trading_cells", "essence_stabilization")));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MobFarmBlockEntity>> BLOCK_ENTITY =
            Registration.BLOCK_ENTITY_TYPES.register("mob_farm", () -> new BlockEntityType<>(MobFarmBlockEntity::new, BLOCK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EssenceWorkbenchBlockEntity>> WORKBENCH_BLOCK_ENTITY =
            Registration.BLOCK_ENTITY_TYPES.register("essence_workbench",
                    () -> new BlockEntityType<>(EssenceWorkbenchBlockEntity::new, ESSENCE_WORKBENCH.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<MobFarmMenu>> MENU = Registration.MENU_TYPES.register("mob_farm",
            () -> new MenuType<>(MobFarmMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<EssenceWorkbenchMenu>> WORKBENCH_MENU = Registration.MENU_TYPES.register("essence_workbench",
            () -> new MenuType<>(EssenceWorkbenchMenu::new, FeatureFlags.VANILLA_SET));

    private MobFarmRegistrationAdapter() { }
    private static List<DeferredItem<CreatureModelBaseItem>> registerBases() {
        List<DeferredItem<CreatureModelBaseItem>> result = new ArrayList<>();
        String[] names = {"tier_i", "tier_ii", "tier_iii", "tier_iv"};
        for (EssenceTier tier : EssenceTier.values()) {
            String id = names[tier.id() - 1] + "_creature_model_base";
            result.add(Registration.ITEMS.register(id, () -> new CreatureModelBaseItem(properties(id), tier)));
        }
        return List.copyOf(result);
    }
    private static Item.Properties properties(String id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("trading_cells", id)));
    }
    private static List<DeferredItem<MobFarmUpgradeItem>> registerUpgrades() {
        List<DeferredItem<MobFarmUpgradeItem>> upgrades = new ArrayList<>();
        String[] materials = {"copper", "iron", "gold", "diamond", "netherite"};
        for (MobFarmUpgradeItem.Kind kind : MobFarmUpgradeItem.Kind.values()) {
            for (int index = 0; index < materials.length; index++) {
                String id = (kind == MobFarmUpgradeItem.Kind.SPEED ? "speed_" : "quantity_")
                        + materials[index] + "_upgrade";
                Identifier canonical = Identifier.fromNamespaceAndPath("trading_cells", id);
                if (kind == MobFarmUpgradeItem.Kind.CAPACITY) {
                    // Preserve existing inventory / block-entity stacks after the canonical rename.
                    Registration.ITEMS.addAlias(
                            Identifier.fromNamespaceAndPath("trading_cells", "capacity_" + materials[index] + "_upgrade"),
                            canonical);
                    Registration.ITEMS.addAlias(
                            Identifier.fromNamespaceAndPath("trading_cells", "mob_farm_capacity_" + materials[index] + "_upgrade"),
                            canonical);
                } else {
                    Registration.ITEMS.addAlias(
                            Identifier.fromNamespaceAndPath("trading_cells", "mob_farm_" + id), canonical);
                }
                int tier = index + 1;
                upgrades.add(Registration.ITEMS.register(id, () -> new MobFarmUpgradeItem(properties(id).stacksTo(1), kind, tier)));
            }
        }
        return List.copyOf(upgrades);
    }

    public static void load(IEventBus bus) {
        bus.addListener(MobFarmRegistrationAdapter::registerCapabilities);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStoppedEvent event) ->
                        InteractionHarvestDispatcher.close(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.OnDatapackSyncEvent event) -> event.sendRecipes(STABILIZATION_TYPE.get()));
    }
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, CREATURE_GENERATOR_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, CREATURE_GENERATOR_BLOCK_ENTITY.get(), (bench, side) -> bench.fluidHandler());
        event.registerBlockEntity(Capabilities.Item.BLOCK, INTERACTION_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK, BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK, WORKBENCH_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK, STABILIZER_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, WORKBENCH_BLOCK_ENTITY.get(), (bench, side) -> bench.fluidHandler());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, BLOCK_ENTITY.get(), (farm, side) -> farm.experienceFluidHandler());
    }
}