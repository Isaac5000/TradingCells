package com.cosmocraft.trading_cells.feature.farmer.adapters.input;

import com.cosmocraft.trading_cells.platform.neoforge.diagnostics.BoundedFailureLog;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerCrop;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerCycle;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerKind;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerProduct;
import com.cosmocraft.trading_cells.feature.farmer.domain.model.FarmerYield;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FarmerCropStackAdapter {
    private static final BoundedFailureLog<Identifier> SHAPE_FAILURES = new BoundedFailureLog<>(64);
    private static final TagKey<Item> FARMER_WALL_PLANTS = farmerPlantTag("farmer_wall_plants");
    private static final TagKey<Item> FARMER_WATER_PLANTS = farmerPlantTag("farmer_water_plants");
    private static final TagKey<Item> FARMER_CEILING_PLANTS = farmerPlantTag("farmer_ceiling_plants");
    private static final TagKey<Item> FARMER_JUNGLE_SUPPORT = farmerPlantTag("farmer_jungle_support");
    private static final TagKey<Item> FARMER_ROOTED_DIRT_SUPPORT = farmerPlantTag("farmer_rooted_dirt_support");
    private static final TagKey<Item> FARMER_PALE_MOSS_SUPPORT = farmerPlantTag("farmer_pale_moss_support");
    private static final int VISUAL_GROWTH_STAGES = 8;
    private static final int PIGLIN_VISUAL_GROWTH_STAGES = 4;
    private static final FarmerCropCatalog CATALOG = new FarmerCropCatalog();
    private static final Set<Item> REPORTED_HARVEST_FAILURES = ConcurrentHashMap.newKeySet();

    private FarmerCropStackAdapter() {
    }

    public static FarmerCrop from(FarmerKind kind, ItemStack stack) {
        FarmerCrop crop = switch (kind) {
            case VILLAGER -> villagerCrop(stack);
            case PIGLIN -> piglinCrop(stack);
        };
        return crop.isSupportedBy(kind) ? crop : FarmerCrop.NONE;
    }

    public static boolean isSupported(FarmerKind kind, ItemStack stack) {
        return option(kind, stack) != null || from(kind, stack) != FarmerCrop.NONE;
    }

    public static boolean isDynamicVillagerCrop(ItemStack stack) {
        Option option = option(FarmerKind.VILLAGER, stack);
        return option != null && option.crop() == FarmerCrop.NONE;
    }

    public static boolean isDynamicCrop(FarmerKind kind, ItemStack stack) {
        Option option = option(kind, stack);
        return option != null && option.crop() == FarmerCrop.NONE;
    }

    public static List<Option> villagerOptions() {
        return CATALOG.villagerOptions();
    }

    public static int catalogRevision() {
        return CATALOG.revision();
    }

    public static ItemStack previewOutput(Option option) {
        if (option.item() == Items.PITCHER_POD) {
            return new ItemStack(Items.PITCHER_PLANT);
        }
        return new ItemStack(option.item());
    }

    public static List<PreviewYield> previewYields(Option option) {
        if (option.harvestRules().isEmpty()) {
            return List.of();
        }
        return option.harvestRules().stream()
                .map(rule -> new PreviewYield(
                        new ItemStack(rule.item(), rule.count(0)),
                        rule.chance(0),
                        rule.requirement() == ToolRequirement.SILK_TOUCH
                ))
                .toList();
    }

    public static float visualGrowthScale(
            FarmerKind kind,
            ItemStack cropStack,
            int growthTicks,
            int maxGrowthTicks
    ) {
        FarmerCrop crop = from(kind, cropStack);
        if (crop == FarmerCrop.PUMPKIN || crop == FarmerCrop.MELON) {
            return continuousGrowthScale(growthTicks, maxGrowthTicks);
        }
        if (kind == FarmerKind.PIGLIN && crop != FarmerCrop.NONE && crop != FarmerCrop.NETHER_WART) {
            return stagedGrowthScale(
                    growthTicks,
                    maxGrowthTicks,
                    PIGLIN_VISUAL_GROWTH_STAGES
            );
        }
        Option option = option(kind, cropStack);
        if (option == null || option.growthStyle() != GrowthStyle.SCALED) {
            return 1.0F;
        }
        return stagedGrowthScale(growthTicks, maxGrowthTicks, option.visualStages());
    }

    public static ItemStack input(FarmerCrop crop) {
        return new ItemStack(switch (crop) {
            case WHEAT -> Items.WHEAT_SEEDS;
            case CARROT -> Items.CARROT;
            case POTATO -> Items.POTATO;
            case BEETROOT -> Items.BEETROOT_SEEDS;
            case PUMPKIN -> Items.PUMPKIN_SEEDS;
            case MELON -> Items.MELON_SEEDS;
            case SUGAR_CANE -> Items.SUGAR_CANE;
            case COCOA -> Items.COCOA_BEANS;
            case TORCHFLOWER -> Items.TORCHFLOWER_SEEDS;
            case PITCHER_PLANT -> Items.PITCHER_POD;
            case CRIMSON_FUNGUS -> Items.CRIMSON_FUNGUS;
            case WARPED_FUNGUS -> Items.WARPED_FUNGUS;
            case CRIMSON_ROOTS -> Items.CRIMSON_ROOTS;
            case NETHER_WART -> Items.NETHER_WART;
            case WEEPING_VINES -> Items.WEEPING_VINES;
            case NETHER_SPROUTS -> Items.NETHER_SPROUTS;
            case WARPED_ROOTS -> Items.WARPED_ROOTS;
            case TWISTING_VINES -> Items.TWISTING_VINES;
            case NONE -> Items.AIR;
        });
    }

    public static ItemStack output(FarmerYield yield) {
        return output(yield.product(), yield.count());
    }

    public static ItemStack output(FarmerProduct product, int count) {
        return new ItemStack(switch (product) {
            case WHEAT -> Items.WHEAT;
            case WHEAT_SEEDS -> Items.WHEAT_SEEDS;
            case CARROT -> Items.CARROT;
            case POTATO -> Items.POTATO;
            case BEETROOT -> Items.BEETROOT;
            case BEETROOT_SEEDS -> Items.BEETROOT_SEEDS;
            case PUMPKIN -> Items.PUMPKIN;
            case MELON -> Items.MELON;
            case MELON_SLICE -> Items.MELON_SLICE;
            case SUGAR_CANE -> Items.SUGAR_CANE;
            case COCOA_BEANS -> Items.COCOA_BEANS;
            case TORCHFLOWER -> Items.TORCHFLOWER;
            case TORCHFLOWER_SEEDS -> Items.TORCHFLOWER_SEEDS;
            case PITCHER_PLANT -> Items.PITCHER_PLANT;
            case PITCHER_POD -> Items.PITCHER_POD;
            case CRIMSON_FUNGUS -> Items.CRIMSON_FUNGUS;
            case WARPED_FUNGUS -> Items.WARPED_FUNGUS;
            case CRIMSON_ROOTS -> Items.CRIMSON_ROOTS;
            case NETHER_WART -> Items.NETHER_WART;
            case WEEPING_VINES -> Items.WEEPING_VINES;
            case NETHER_WART_BLOCK -> Items.NETHER_WART_BLOCK;
            case CRIMSON_STEM -> Items.CRIMSON_STEM;
            case NETHER_SPROUTS -> Items.NETHER_SPROUTS;
            case WARPED_ROOTS -> Items.WARPED_ROOTS;
            case TWISTING_VINES -> Items.TWISTING_VINES;
            case WARPED_WART_BLOCK -> Items.WARPED_WART_BLOCK;
            case WARPED_STEM -> Items.WARPED_STEM;
            case SHROOMLIGHT -> Items.SHROOMLIGHT;
        }, count);
    }

    public static BlockState cropState(FarmerCrop crop, int growthTicks, int maxGrowthTicks) {
        int duration = Math.max(0, maxGrowthTicks);
        int clampedTicks = Math.clamp(growthTicks, 0, duration);
        return switch (crop) {
            case WHEAT -> Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, FarmerCycle.growthStage(clampedTicks, duration, 7));
            case CARROT -> Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE, FarmerCycle.growthStage(clampedTicks, duration, 7));
            case POTATO -> Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, FarmerCycle.growthStage(clampedTicks, duration, 7));
            case BEETROOT -> Blocks.BEETROOTS.defaultBlockState().setValue(BeetrootBlock.AGE, FarmerCycle.growthStage(clampedTicks, duration, 3));
            case PUMPKIN -> Blocks.PUMPKIN.defaultBlockState();
            case MELON -> Blocks.MELON.defaultBlockState();
            case SUGAR_CANE -> Blocks.SUGAR_CANE.defaultBlockState();
            case COCOA -> Blocks.COCOA.defaultBlockState().setValue(
                    CocoaBlock.AGE,
                    FarmerCycle.growthStage(clampedTicks, duration, 2)
            );
            case TORCHFLOWER -> stateAtProgress(Blocks.TORCHFLOWER_CROP, clampedTicks, duration);
            case PITCHER_PLANT -> stateAtProgress(Blocks.PITCHER_CROP, clampedTicks, duration);
            case CRIMSON_FUNGUS -> Blocks.CRIMSON_FUNGUS.defaultBlockState();
            case WARPED_FUNGUS -> Blocks.WARPED_FUNGUS.defaultBlockState();
            case CRIMSON_ROOTS -> Blocks.CRIMSON_ROOTS.defaultBlockState();
            case NETHER_WART -> Blocks.NETHER_WART.defaultBlockState().setValue(
                    NetherWartBlock.AGE,
                    FarmerCycle.growthStage(clampedTicks, duration, 3)
            );
            case WEEPING_VINES -> Blocks.WEEPING_VINES.defaultBlockState();
            case NETHER_SPROUTS -> Blocks.NETHER_SPROUTS.defaultBlockState();
            case WARPED_ROOTS -> Blocks.WARPED_ROOTS.defaultBlockState();
            case TWISTING_VINES -> Blocks.TWISTING_VINES.defaultBlockState();
            case NONE -> Blocks.AIR.defaultBlockState();
        };
    }

    public static BlockState cropState(
            FarmerKind kind,
            ItemStack cropStack,
            int growthTicks,
            int maxGrowthTicks
    ) {
        FarmerCrop crop = from(kind, cropStack);
        if (crop != FarmerCrop.NONE) {
            return cropState(crop, growthTicks, maxGrowthTicks);
        }
        Option option = option(kind, cropStack);
        return option == null
                ? Blocks.AIR.defaultBlockState()
                : stateAtProgress(option.block(), growthTicks, maxGrowthTicks);
    }

    public static List<ItemStack> dynamicHarvest(
            ServerLevel level,
            BlockPos pos,
            FarmerKind kind,
            ItemStack cropStack,
            ItemStack hoe,
            int fortuneLevel,
            boolean silkTouch
    ) {
        Option option = option(kind, cropStack);
        if (option == null || option.crop() != FarmerCrop.NONE) {
            return List.of();
        }
        if (!option.harvestRules().isEmpty()) {
            return customHarvest(level, option, fortuneLevel, silkTouch);
        }
        try {
            ItemStack lootTool = hoe.copy();
            net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(lootTool,
                    enchantments -> enchantments.removeIf(enchantment ->
                            enchantment.is(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY)));
            List<ItemStack> drops = Block.getDrops(
                    matureState(option.block()),
                    level,
                    pos,
                    null,
                    null,
                    lootTool
            ).stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
            return drops.isEmpty() ? fallbackDynamicHarvest(cropStack, fortuneLevel) : drops;
        } catch (RuntimeException exception) {
            if (REPORTED_HARVEST_FAILURES.add(option.item())) {
                TradingCells.LOGGER.warn(
                        "No se pudo obtener el botín del cultivo dinámico {}; se usará su semilla como salida.",
                        BuiltInRegistries.ITEM.getKey(option.item()),
                        exception
                );
            }
            return fallbackDynamicHarvest(cropStack, fortuneLevel);
        }
    }

    public static List<ItemStack> dynamicVillagerHarvest(
            ServerLevel level,
            BlockPos pos,
            ItemStack cropStack,
            ItemStack hoe,
            int fortuneLevel,
            boolean silkTouch
    ) {
        return dynamicHarvest(level, pos, FarmerKind.VILLAGER, cropStack, hoe, fortuneLevel, silkTouch);
    }

    public static BlockState soilState(FarmerKind kind, ItemStack cropStack) {
        FarmerCrop crop = from(kind, cropStack);
        if (kind == FarmerKind.VILLAGER && crop == FarmerCrop.NONE) {
            Option option = option(kind, cropStack);
            if (option != null) {
                return option.supportBlock() == null
                        ? option.soil().state()
                        : option.supportBlock().defaultBlockState();
            }
        }
        if (kind == FarmerKind.PIGLIN && crop == FarmerCrop.NONE) {
            Option option = option(kind, cropStack);
            if (option != null) {
                return option.supportBlock().defaultBlockState();
            }
        }
        return soilState(kind, crop);
    }

    public static RenderSupport renderSupport(FarmerKind kind, ItemStack cropStack) {
        if (cropStack.isEmpty()) {
            return RenderSupport.FLOOR;
        }
        if (cropStack.is(FARMER_WATER_PLANTS) || hasFluidMedium(kind, cropStack)) {
            return RenderSupport.WATER;
        }
        if (cropStack.is(FARMER_WALL_PLANTS)) {
            return RenderSupport.WALL;
        }
        if (cropStack.is(FARMER_CEILING_PLANTS)) {
            return RenderSupport.CEILING;
        }
        Option option = option(kind, cropStack);
        if (option != null && option.renderSupport() != null) {
            return option.renderSupport();
        }
        if (option != null && option.wallSupported()) {
            return RenderSupport.WALL;
        }
        String path = BuiltInRegistries.ITEM.getKey(cropStack.getItem()).getPath();
        if (path.endsWith("_coral_block")
                || path.endsWith("_coral")
                || path.endsWith("_coral_fan")
                || path.equals("kelp")
                || path.equals("seagrass")
                || path.equals("sea_pickle")
                || path.equals("lily_pad")
                || path.equals("small_dripleaf")) {
            return RenderSupport.WATER;
        }
        if (path.equals("vine") || path.equals("glow_lichen")) {
            return RenderSupport.WALL;
        }
        if (path.equals("glow_berries")
                || path.equals("hanging_roots")
                || path.equals("pale_hanging_moss")
                || path.equals("spore_blossom")) {
            return RenderSupport.CEILING;
        }
        return RenderSupport.FLOOR;
    }

    private static boolean inferWallSupport(Block block) {
        BlockState state = block.defaultBlockState();
        if (block instanceof VineBlock || block instanceof MultifaceBlock) {
            return true;
        }

        Direction facing;
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        } else if (state.hasProperty(BlockStateProperties.FACING)) {
            facing = state.getValue(BlockStateProperties.FACING);
        } else {
            return false;
        }
        if (facing.getAxis() == Direction.Axis.Y) {
            return false;
        }

        try {
            VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            if (shape.isEmpty()) {
                return true;
            }
            Direction.Axis axis = facing.getAxis();
            return shape.max(axis) - shape.min(axis) < 0.75D;
        } catch (RuntimeException | LinkageError failure) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            SHAPE_FAILURES.report(id, "Crop support shape unavailable for " + id
                    + "; using the existing support fallback.", failure);
            return true;
        }
    }

    public static BlockState renderSupportState(
            FarmerKind kind,
            ItemStack cropStack,
            RenderSupport support
    ) {
        if (support == RenderSupport.WALL) {
            return cropStack.is(FARMER_JUNGLE_SUPPORT)
                    ? Blocks.JUNGLE_LOG.defaultBlockState()
                    : Blocks.OAK_LOG.defaultBlockState();
        }
        if (support == RenderSupport.CEILING) {
            if (kind == FarmerKind.PIGLIN) {
                return Blocks.CRIMSON_NYLIUM.defaultBlockState();
            }
            if (cropStack.is(FARMER_ROOTED_DIRT_SUPPORT)) {
                return Blocks.ROOTED_DIRT.defaultBlockState();
            }
            return cropStack.is(FARMER_PALE_MOSS_SUPPORT)
                    ? Blocks.PALE_MOSS_BLOCK.defaultBlockState()
                    : Blocks.OAK_LOG.defaultBlockState();
        }
        return soilState(kind, cropStack);
    }

    public static BlockState renderFluidVisualState(
            FarmerKind kind,
            ItemStack cropStack,
            RenderSupport support
    ) {
        if (support != RenderSupport.WATER) {
            return Blocks.AIR.defaultBlockState();
        }
        FluidState fluidState = cropFluidState(kind, cropStack);
        if (fluidState.isEmpty()) {
            fluidState = Fluids.WATER.defaultFluidState();
        }
        if (fluidState.is(FluidTags.WATER)) {
            return Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE).defaultBlockState();
        }
        if (fluidState.is(FluidTags.LAVA)) {
            return Blocks.STAINED_GLASS.pick(DyeColor.ORANGE).defaultBlockState();
        }
        DyeColor nearestColor = nearestDyeColor(
                fluidState.createLegacyBlock().getBlock().defaultMapColor().col
        );
        return Blocks.STAINED_GLASS.pick(nearestColor).defaultBlockState();
    }

    private static boolean hasFluidMedium(FarmerKind kind, ItemStack cropStack) {
        return !cropFluidState(kind, cropStack).isEmpty();
    }

    private static FluidState cropFluidState(FarmerKind kind, ItemStack cropStack) {
        FarmerCrop crop = from(kind, cropStack);
        if (crop != FarmerCrop.NONE) {
            return cropState(crop, 0, 1).getFluidState();
        }
        Option option = option(kind, cropStack);
        return option == null
                ? Fluids.EMPTY.defaultFluidState()
                : option.block().defaultBlockState().getFluidState();
    }

    private static DyeColor nearestDyeColor(int rgb) {
        int red = rgb >> 16 & 255;
        int green = rgb >> 8 & 255;
        int blue = rgb & 255;
        DyeColor nearest = DyeColor.LIGHT_BLUE;
        int nearestDistance = Integer.MAX_VALUE;
        for (DyeColor color : DyeColor.values()) {
            int candidate = color.getTextureDiffuseColor();
            int redDifference = red - (candidate >> 16 & 255);
            int greenDifference = green - (candidate >> 8 & 255);
            int blueDifference = blue - (candidate & 255);
            int distance = redDifference * redDifference
                    + greenDifference * greenDifference
                    + blueDifference * blueDifference;
            if (distance < nearestDistance) {
                nearest = color;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private static TagKey<Item> farmerPlantTag(String path) {
        return TagKey.create(
                Registries.ITEM,
                Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, path)
        );
    }

    public static BlockState soilState(FarmerKind kind, FarmerCrop crop) {
        if (kind == FarmerKind.VILLAGER) {
            if (crop == FarmerCrop.SUGAR_CANE) {
                return Blocks.SAND.defaultBlockState();
            }
            if (crop == FarmerCrop.COCOA) {
                return Blocks.JUNGLE_LOG.defaultBlockState();
            }
            return Blocks.FARMLAND.defaultBlockState().setValue(
                    FarmlandBlock.MOISTURE,
                    FarmlandBlock.MAX_MOISTURE
            );
        }
        return switch (crop) {
            case WARPED_FUNGUS, NETHER_SPROUTS, WARPED_ROOTS, TWISTING_VINES ->
                    Blocks.WARPED_NYLIUM.defaultBlockState();
            case NETHER_WART -> Blocks.SOUL_SAND.defaultBlockState();
            default -> Blocks.CRIMSON_NYLIUM.defaultBlockState();
        };
    }

    private static List<ItemStack> customHarvest(
            ServerLevel level,
            Option option,
            int fortuneLevel,
            boolean silkTouch
    ) {
        int fortune = Math.max(0, fortuneLevel);
        ArrayList<ItemStack> drops = new ArrayList<>(option.harvestRules().size());
        for (HarvestRule rule : option.harvestRules()) {
            if (!rule.requirement().allows(silkTouch)) {
                continue;
            }
            int chance = rule.chance(fortune);
            if (chance == FarmerYield.CHANCE_SCALE
                    || level.getRandom().nextInt(FarmerYield.CHANCE_SCALE) < chance) {
                drops.add(new ItemStack(rule.item(), rule.count(fortune)));
            }
        }
        return List.copyOf(drops);
    }

    private static FarmerCrop villagerCrop(ItemStack stack) {
        if (stack.is(Items.WHEAT_SEEDS)) {
            return FarmerCrop.WHEAT;
        }
        if (stack.is(Items.CARROT)) {
            return FarmerCrop.CARROT;
        }
        if (stack.is(Items.POTATO)) {
            return FarmerCrop.POTATO;
        }
        if (stack.is(Items.BEETROOT_SEEDS)) {
            return FarmerCrop.BEETROOT;
        }
        if (stack.is(Items.PUMPKIN_SEEDS)) {
            return FarmerCrop.PUMPKIN;
        }
        if (stack.is(Items.MELON_SEEDS)) {
            return FarmerCrop.MELON;
        }
        if (stack.is(Items.SUGAR_CANE)) {
            return FarmerCrop.SUGAR_CANE;
        }
        if (stack.is(Items.COCOA_BEANS)) {
            return FarmerCrop.COCOA;
        }
        if (stack.is(Items.TORCHFLOWER_SEEDS)) {
            return FarmerCrop.TORCHFLOWER;
        }
        return stack.is(Items.PITCHER_POD) ? FarmerCrop.PITCHER_PLANT : FarmerCrop.NONE;
    }

    /** Rebuilds the crop snapshots after the registry tags and datapack definitions are available. */
    public static void refreshCatalogs() {
        CATALOG.refresh();
    }

    private static Option option(FarmerKind kind, ItemStack stack) {
        return CATALOG.option(kind, stack);
    }

    private static BlockState stateAtProgress(Block block, int growthTicks, int maxGrowthTicks) {
        BlockState state = block.defaultBlockState();
        IntegerProperty age = ageProperty(state);
        if (age == null) {
            return state;
        }
        int maximumAge = age.getPossibleValues().getLast();
        int currentAge = FarmerCycle.growthStage(Math.max(0, growthTicks), Math.max(0, maxGrowthTicks), maximumAge);
        return state.setValue(age, currentAge);
    }

    private static BlockState matureState(Block block) {
        BlockState state = block.defaultBlockState();
        IntegerProperty age = ageProperty(state);
        return age == null ? state : state.setValue(age, age.getPossibleValues().getLast());
    }

    private static IntegerProperty ageProperty(BlockState state) {
        return state.getProperties().stream()
                .filter(property -> property instanceof IntegerProperty)
                .map(property -> (IntegerProperty) property)
                .filter(property -> "age".equals(property.getName()))
                .findFirst()
                .orElse(null);
    }

    private static List<ItemStack> fallbackDynamicHarvest(ItemStack cropStack, int fortuneLevel) {
        ItemStack result = cropStack.copyWithCount(Math.max(1, 1 + fortuneLevel));
        return List.of(result);
    }

    private static FarmerCrop piglinCrop(ItemStack stack) {
        if (stack.is(Items.CRIMSON_FUNGUS)) {
            return FarmerCrop.CRIMSON_FUNGUS;
        }
        if (stack.is(Items.WARPED_FUNGUS)) {
            return FarmerCrop.WARPED_FUNGUS;
        }
        if (stack.is(Items.CRIMSON_ROOTS)) {
            return FarmerCrop.CRIMSON_ROOTS;
        }
        if (stack.is(Items.NETHER_WART)) {
            return FarmerCrop.NETHER_WART;
        }
        if (stack.is(Items.WEEPING_VINES)) {
            return FarmerCrop.WEEPING_VINES;
        }
        if (stack.is(Items.NETHER_SPROUTS)) {
            return FarmerCrop.NETHER_SPROUTS;
        }
        if (stack.is(Items.WARPED_ROOTS)) {
            return FarmerCrop.WARPED_ROOTS;
        }
        return stack.is(Items.TWISTING_VINES) ? FarmerCrop.TWISTING_VINES : FarmerCrop.NONE;
    }

    private static float continuousGrowthScale(int growthTicks, int maxGrowthTicks) {
        if (maxGrowthTicks <= 0) {
            return 1.0F;
        }
        float progress = Math.clamp(growthTicks / (float) maxGrowthTicks, 0.0F, 1.0F);
        return 0.20F + 0.80F * progress;
    }

    private static float stagedGrowthScale(int growthTicks, int maxGrowthTicks, int stages) {
        int maximumStage = Math.max(1, stages - 1);
        int currentStage = FarmerCycle.growthStage(
                Math.max(0, growthTicks),
                Math.max(0, maxGrowthTicks),
                maximumStage
        );
        float progress = currentStage / (float) maximumStage;
        return 0.20F + 0.80F * progress;
    }

    public record PreviewYield(ItemStack stack, int chanceBasisPoints, boolean requiresSilkTouch) {
        public PreviewYield {
            stack = stack.copy();
            if (stack.isEmpty()) {
                throw new IllegalArgumentException("A preview yield cannot be empty");
            }
            if (chanceBasisPoints < 1 || chanceBasisPoints > FarmerYield.CHANCE_SCALE) {
                throw new IllegalArgumentException("Invalid preview yield chance");
            }
        }

        public boolean isGuaranteed() {
            return chanceBasisPoints == FarmerYield.CHANCE_SCALE;
        }

        @Override
        public ItemStack stack() {
            return stack.copy();
        }
    }

    public enum RenderSupport {
        FLOOR,
        WALL,
        WATER,
        CEILING
    }

    public static final class Option {
        private final Item item;
        private final Block block;
        private final FarmerCrop crop;
        private final SoilKind soil;
        private final GrowthStyle growthStyle;
        private final List<HarvestRule> harvestRules;
        private final boolean wallSupported;
        private final Block supportBlock;
        private final RenderSupport renderSupport;
        private final int visualStages;

        Option(Item item, Block block, FarmerCrop crop) {
            this(
                    item,
                    block,
                    crop,
                    SoilKind.FARMLAND,
                    GrowthStyle.NATURAL,
                    List.of(),
                    null,
                    null,
                    VISUAL_GROWTH_STAGES
            );
        }

        Option(
                Item item,
                Block block,
                FarmerCrop crop,
                SoilKind soil,
                GrowthStyle growthStyle,
                List<HarvestRule> harvestRules
        ) {
            this(item, block, crop, soil, growthStyle, harvestRules, null, null,
                    VISUAL_GROWTH_STAGES);
        }

        Option(
                Item item,
                Block block,
                FarmerCrop crop,
                SoilKind soil,
                GrowthStyle growthStyle,
                List<HarvestRule> harvestRules,
                Block supportBlock,
                RenderSupport renderSupport,
                int visualStages
        ) {
            this.item = java.util.Objects.requireNonNull(item);
            this.block = java.util.Objects.requireNonNull(block);
            this.crop = java.util.Objects.requireNonNull(crop);
            this.soil = java.util.Objects.requireNonNull(soil);
            this.growthStyle = java.util.Objects.requireNonNull(growthStyle);
            this.harvestRules = List.copyOf(harvestRules);
            this.wallSupported = inferWallSupport(block);
            this.supportBlock = supportBlock;
            this.renderSupport = renderSupport;
            this.visualStages = Math.clamp(visualStages, 2, 64);
        }

        public Item item() {
            return item;
        }

        public Block block() {
            return block;
        }

        public FarmerCrop crop() {
            return crop;
        }

        private SoilKind soil() {
            return soil;
        }

        private GrowthStyle growthStyle() {
            return growthStyle;
        }

        private List<HarvestRule> harvestRules() {
            return harvestRules;
        }

        private boolean wallSupported() {
            return wallSupported;
        }

        private Block supportBlock() {
            return supportBlock;
        }

        private RenderSupport renderSupport() {
            return renderSupport;
        }

        private int visualStages() {
            return visualStages;
        }
    }

    enum SoilKind {
        FARMLAND,
        DIRT,
        GRASS,
        SAND,
        PODZOL,
        STONE,
        END_STONE;

        private BlockState state() {
            return switch (this) {
                case FARMLAND -> Blocks.FARMLAND.defaultBlockState().setValue(
                        FarmlandBlock.MOISTURE,
                        FarmlandBlock.MAX_MOISTURE
                );
                case DIRT -> Blocks.DIRT.defaultBlockState();
                case GRASS -> Blocks.GRASS_BLOCK.defaultBlockState();
                case SAND -> Blocks.SAND.defaultBlockState();
                case PODZOL -> Blocks.PODZOL.defaultBlockState();
                case STONE -> Blocks.STONE.defaultBlockState();
                case END_STONE -> Blocks.END_STONE.defaultBlockState();
            };
        }
    }

    enum GrowthStyle {
        NATURAL,
        SCALED
    }

    enum ToolRequirement {
        NONE,
        SILK_TOUCH;

        private boolean allows(boolean silkTouch) {
            return this == NONE || silkTouch;
        }
    }

    record HarvestRule(
            Item item,
            int baseCount,
            int fortuneCount,
            int baseChance,
            int fortuneChance,
            int maximumChance,
            ToolRequirement requirement
    ) {
        HarvestRule(
                Item item,
                int baseCount,
                int fortuneCount,
                int baseChance,
                int fortuneChance,
                int maximumChance
        ) {
            this(
                    item,
                    baseCount,
                    fortuneCount,
                    baseChance,
                    fortuneChance,
                    maximumChance,
                    ToolRequirement.NONE
            );
        }

        HarvestRule {
            java.util.Objects.requireNonNull(item);
            java.util.Objects.requireNonNull(requirement);
            if (baseCount < 1 || fortuneCount < 0) {
                throw new IllegalArgumentException("Invalid villager crop output count");
            }
            if (baseChance < 1
                    || baseChance > FarmerYield.CHANCE_SCALE
                    || fortuneChance < 0
                    || maximumChance < baseChance
                    || maximumChance > FarmerYield.CHANCE_SCALE) {
                throw new IllegalArgumentException("Invalid villager crop output chance");
            }
        }

        private int count(int fortuneLevel) {
            long count = baseCount + (long) Math.max(0, fortuneLevel) * fortuneCount;
            return (int) Math.min(Integer.MAX_VALUE, count);
        }

        private int chance(int fortuneLevel) {
            long chance = baseChance + (long) Math.max(0, fortuneLevel) * fortuneChance;
            return (int) Math.min(maximumChance, chance);
        }
    }
}
