package com.cosmocraft.trading_cells.feature.energy.adapters.output;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilDepositFeature;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.CrudeOilBlock;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.BurningOilBlock;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilFluidType;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilDrillBlock;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilDrillBlockEntity;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigPattern;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigFrameBlock;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigPortBlock;
import com.cosmocraft.trading_cells.platform.neoforge.registration.Registration;
import com.cosmocraft.trading_cells.platform.neoforge.machine.MachineBlockProperties;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** Persistent oil identifiers owned by the energy feature. */
public final class OilRegistration {
    public static final DeferredHolder<FluidType, FluidType> TYPE = Registration.FLUID_TYPES.register(
            "crude_oil", () -> new OilFluidType(FluidType.Properties.create()
                    .descriptionId("fluid.trading_cells.crude_oil").density(900).viscosity(1800)
                    .motionScale(.010).canSwim(true).canConvertToSource(false).canHydrate(false)
                    .canExtinguish(false).isWaterLike(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE = Registration.FLUIDS.register(
            "crude_oil", () -> new BaseFlowingFluid.Source(fluidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = Registration.FLUIDS.register(
            "flowing_crude_oil", () -> new BaseFlowingFluid.Flowing(fluidProperties()));
    public static final DeferredBlock<LiquidBlock> OIL = Registration.BLOCKS.register("crude_oil",
            () -> new CrudeOilBlock(SOURCE.get(), blockProperties("crude_oil", Blocks.WATER).noLootTable()));
    public static final DeferredBlock<BurningOilBlock> BURNING_OIL = Registration.BLOCKS.register("burning_oil",
            () -> new BurningOilBlock(blockProperties("burning_oil", Blocks.FIRE).noLootTable()));
    public static final DeferredItem<BucketItem> BUCKET = Registration.ITEMS.register("crude_oil_bucket",
            () -> new BucketItem(SOURCE.get(), itemProperties("crude_oil_bucket").stacksTo(1)
                    .craftRemainder(Items.BUCKET)));
    public static final DeferredBlock<Block> DEPOSIT = Registration.BLOCKS.register("oil_bedrock",
            () -> new Block(blockProperties("oil_bedrock", Blocks.BEDROCK)
                    .strength(-1, 3600000).pushReaction(PushReaction.IMMOVEABLE).noLootTable()));
    public static final DeferredItem<BlockItem> DEPOSIT_ITEM = Registration.ITEMS.register("oil_bedrock",
            () -> new BlockItem(DEPOSIT.get(), itemProperties("oil_bedrock").useBlockDescriptionPrefix()));
    public static final DeferredBlock<OilDrillBlock> DRILL = Registration.BLOCKS.register("oil_drill",
            () -> new OilDrillBlock(MachineBlockProperties.villagerShadowed("oil_drill")));
    public static final DeferredItem<BlockItem> DRILL_ITEM = Registration.ITEMS.register("oil_drill",
            () -> new BlockItem(DRILL.get(), itemProperties("oil_drill").useBlockDescriptionPrefix()));
    public static final DeferredBlock<Block> FRAME = Registration.BLOCKS.register("oil_rig_frame",
            () -> new OilRigFrameBlock(MachineBlockProperties.villager("oil_rig_frame")));
    public static final DeferredBlock<Block> MOTOR = Registration.BLOCKS.register("oil_rig_motor",
            () -> new Block(MachineBlockProperties.villager("oil_rig_motor")));
    public static final DeferredBlock<OilRigPortBlock> ENERGY_PORT = Registration.BLOCKS.register("oil_rig_energy_port",
            () -> new OilRigPortBlock(MachineBlockProperties.villager("oil_rig_energy_port"), OilRigPattern.Role.ENERGY));
    public static final DeferredBlock<OilRigPortBlock> OUTPUT_PORT = Registration.BLOCKS.register("oil_rig_output_port",
            () -> new OilRigPortBlock(MachineBlockProperties.villager("oil_rig_output_port"), OilRigPattern.Role.OUTPUT));
    public static final DeferredItem<BlockItem> FRAME_ITEM = partItem("oil_rig_frame", FRAME);
    public static final DeferredItem<BlockItem> MOTOR_ITEM = partItem("oil_rig_motor", MOTOR);
    public static final DeferredItem<BlockItem> ENERGY_PORT_ITEM = partItem("oil_rig_energy_port", ENERGY_PORT);
    public static final DeferredItem<BlockItem> OUTPUT_PORT_ITEM = partItem("oil_rig_output_port", OUTPUT_PORT);

    private static DeferredItem<BlockItem> partItem(String id, DeferredBlock<? extends Block> block) {
        return Registration.ITEMS.register(id, () -> new BlockItem(block.get(), itemProperties(id).useBlockDescriptionPrefix()));
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OilDrillBlockEntity>> DRILL_ENTITY =
            Registration.BLOCK_ENTITY_TYPES.register("oil_drill",
                    () -> new BlockEntityType<>(OilDrillBlockEntity::new, DRILL.get()));
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<OilDepositFeature>> WORLDGEN =
            Registration.FEATURE_TYPES.register("oil_deposit", () -> OilDepositFeature.CODEC);

    private OilRegistration() {}
    public static void load() {}
    private static BaseFlowingFluid.Properties fluidProperties() {
        return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING).block(OIL).bucket(BUCKET)
                .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(20);
    }
    private static BlockBehaviour.Properties blockProperties(String id, Block source) {
        return BlockBehaviour.Properties.ofFullCopy(source)
                .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("trading_cells", id)));
    }
    private static Item.Properties itemProperties(String id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("trading_cells", id)));
    }
}
