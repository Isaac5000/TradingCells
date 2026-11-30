package com.cosmocraft.trading_cells.platform.neoforge.integration.jade;

import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineScreenUtil;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.JadeIds;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.ui.ScreenDirection;

/** Client presentation for the compact machine snapshot supplied by the server. */
public final class PortableMachineJadeComponentProvider implements IBlockComponentProvider {
    private static final int OIL_BAR_COLOR = 0xFF251B17;
    private static final int OIL_BAR_WIDTH = 118;
    private static final int EXPERIENCE_TEXT_COLOR = 0x80FF20;
    private static final int PROGRESS_BAR_WIDTH = 69;
    private static final int BAR_HEIGHT = 10;
    private static final int BAR_Y_OFFSET = 0;
    public static final PortableMachineJadeComponentProvider INSTANCE =
            new PortableMachineJadeComponentProvider();

    private PortableMachineJadeComponentProvider() {
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        tooltip.remove(JadeIds.UNIVERSAL_FLUID_STORAGE);
        var data = accessor.getServerData();
        for (String channel : new String[]{"item", "tool"}) {
            String key = channel.equals("item") ? PortableMachineJadeDataProvider.INTERACTION_ITEM : PortableMachineJadeDataProvider.INTERACTION_TOOL;
            data.getString(key).ifPresent(status -> tooltip.add(Component.translatable("gui.trading_cells.interaction." + channel)
                    .append(": ").append(Component.translatable("gui.trading_cells.interaction.status." + status))));
        }
        data.getInt(PortableMachineJadeDataProvider.EXPERIENCE).ifPresent(experience -> {
            int line = tooltip.size();
            tooltip.add(new ExperienceOrbJadeElement());
            tooltip.append(JadeUI.spacer(3, 1));
            tooltip.append(JadeUI.text(Component.translatable(
                    "jade.trading_cells.experience",
                    experience
            ).withStyle(style -> style.withColor(EXPERIENCE_TEXT_COLOR))).alignSelfCenter());
            tooltip.setLineMargin(line, ScreenDirection.UP, 1);
            tooltip.setLineMargin(line, ScreenDirection.DOWN, 1);
        });

        int feCapacity = data.getIntOr(PortableMachineJadeDataProvider.RIG_FE_CAPACITY, 0);
        if (feCapacity > 0) {
            int fe = Math.clamp(data.getIntOr(PortableMachineJadeDataProvider.RIG_FE, 0), 0, feCapacity);
            tooltip.add(new OffsetTextJadeProgressElement(fe / (float) feCapacity, 0xFFAA2222,
                    Component.translatable("jade.trading_cells.oil_rig.energy", fe, feCapacity),
                    OIL_BAR_WIDTH, BAR_HEIGHT));
            int depth = data.getIntOr(PortableMachineJadeDataProvider.RIG_DEPTH, -1);
            tooltip.add(depth < 0 ? Component.translatable("jade.trading_cells.oil_rig.incomplete")
                    : Component.translatable("jade.trading_cells.oil_rig.depth", depth));
        }
        int oilCapacity = data.getIntOr(PortableMachineJadeDataProvider.OIL_CAPACITY, 0);
        if (oilCapacity > 0) {
            int amount = Math.clamp(data.getIntOr(PortableMachineJadeDataProvider.OIL_AMOUNT, 0), 0, oilCapacity);
            tooltip.add(new OffsetTextJadeProgressElement(
                    amount / (float) oilCapacity,
                    OIL_BAR_COLOR,
                    Component.translatable("jade.trading_cells.oil_storage", amount, oilCapacity),
                    OIL_BAR_WIDTH,
                    BAR_HEIGHT
            ));
        }

        int maximum = data.getIntOr(PortableMachineJadeDataProvider.PROGRESS_MAXIMUM, 0);
        if (maximum > 0) {
            int current = Math.clamp(
                    data.getIntOr(PortableMachineJadeDataProvider.PROGRESS, 0),
                    0,
                    maximum
            );
            float completion = current / (float) maximum;
            int color = progressColor(accessor);
            tooltip.add(new OffsetTextJadeProgressElement(
                    completion,
                    color,
                    Component.translatable(
                            "jade.trading_cells.remaining_time",
                            formatRemainingTime(maximum - current)
                    ).withStyle(style -> style.withColor(0xFFFFFFFF)),
                    PROGRESS_BAR_WIDTH,
                    BAR_HEIGHT
            ).offset(0, BAR_Y_OFFSET));
        }
    }

    @Override
    public int getDefaultPriority() {
        return 1_010;
    }

    @Override
    public Identifier getUid() {
        return PortableMachineJadeDataProvider.UID;
    }

    private static String formatRemainingTime(int ticks) {
        return MachineScreenUtil.formatDuration(ticks);
    }

    private static int progressColor(BlockAccessor accessor) {
        String path = BuiltInRegistries.BLOCK.getKey(accessor.getBlockState().getBlock()).getPath();
        if (path.equals("mob_farm") || path.equals("entity_interaction_farm") || path.equals("essence_stabilizer")) {
            return 0xFF26C6DA;
        }
        if (path.contains("iron_farm")) {
            return 0xFFD7D7D7;
        }
        if (path.contains("piglin")) {
            return 0xFFB64949;
        }
        if (path.contains("farmer")) {
            return 0xFF8BA247;
        }
        if (path.contains("quarry")) {
            return 0xFF8EABC1;
        }
        return 0xFFF0B64A;
    }
}
