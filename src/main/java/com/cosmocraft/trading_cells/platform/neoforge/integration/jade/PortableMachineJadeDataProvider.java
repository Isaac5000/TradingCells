package com.cosmocraft.trading_cells.platform.neoforge.integration.jade;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilDrillBlockEntity;
import com.cosmocraft.trading_cells.feature.experience.adapters.input.ExperienceStorageBlockEntity;
import com.cosmocraft.trading_cells.feature.infusion.adapters.input.ArcaneInfuserBlockEntity;
import com.cosmocraft.trading_cells.feature.trader.adapters.input.AutotraderBlockEntity;
import com.cosmocraft.trading_cells.feature.trader.adapters.input.VillagerTradingCellBlockEntity;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.cosmocraft.trading_cells.platform.neoforge.machine.MachineDiagnosticSource;
import com.cosmocraft.trading_cells.shared.machines.domain.model.MachineDiagnosticSnapshot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/** Sends only the small machine values that Jade actually renders. */
public final class PortableMachineJadeDataProvider implements IServerDataProvider<BlockAccessor> {
    public static final PortableMachineJadeDataProvider INSTANCE = new PortableMachineJadeDataProvider();
    public static final Identifier UID = Identifier.fromNamespaceAndPath(
            TradingCells.MOD_ID,
            "machine_status"
    );
    static final String EXPERIENCE = "TradingCellsExperience";
    static final String RIG_FE = "TradingCellsRigFE";
    static final String RIG_FE_CAPACITY = "TradingCellsRigFECapacity";
    static final String RIG_DEPTH = "TradingCellsRigDepth";
    static final String OIL_AMOUNT = "TradingCellsOilAmount";
    static final String OIL_CAPACITY = "TradingCellsOilCapacity";
    static final String PROGRESS = "TradingCellsProgress";
    static final String PROGRESS_MAXIMUM = "TradingCellsProgressMaximum";
    static final String INTERACTION_ITEM = "TradingCellsInteractionItem", INTERACTION_TOOL = "TradingCellsInteractionTool";

    private PortableMachineJadeDataProvider() {
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        Object target = accessor.getBlockEntity();
        if (target instanceof com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.EntityInteractionFarmBlockEntity farm) {
            data.putString(INTERACTION_ITEM, farm.status(com.cosmocraft.trading_cells.feature.mobfarm.domain.model.InteractionSource.ITEM)
                    .name().toLowerCase(java.util.Locale.ROOT));
            data.putString(INTERACTION_TOOL, farm.status(com.cosmocraft.trading_cells.feature.mobfarm.domain.model.InteractionSource.TOOL)
                    .name().toLowerCase(java.util.Locale.ROOT));
        }
        int experience = storedExperience(target);
        if (experience >= 0) {
            data.putInt(EXPERIENCE, experience);
        }

        if (target instanceof OilDrillBlockEntity drill) {
            MachineDiagnosticSnapshot snapshot = drill.machineDiagnosticSnapshot();
            data.putInt(RIG_FE, drill.storedFE());
            data.putInt(RIG_FE_CAPACITY, OilDrillBlockEntity.ENERGY_CAPACITY);
            data.putInt(RIG_DEPTH, drill.structureValid() ? drill.depth() : -1);
            data.putInt(OIL_AMOUNT, snapshot.outputUsed());
            data.putInt(OIL_CAPACITY, snapshot.outputCapacity());
        }

        Progress progress = progress(target);
        if (progress.maximum() > 0) {
            data.putInt(PROGRESS, Math.clamp(progress.current(), 0, progress.maximum()));
            data.putInt(PROGRESS_MAXIMUM, progress.maximum());
        }
    }

    @Override
    public Identifier getUid() {
        return UID;
    }

    private static int storedExperience(Object target) {
        return switch (target) {
            case ExperienceStorageBlockEntity storage -> storage.storedExperience();
            case ArcaneInfuserBlockEntity infuser -> infuser.storedExperience();
            case AutotraderBlockEntity autotrader -> autotrader.storedExperience();
            case VillagerTradingCellBlockEntity trader -> trader.storedExperience();
            default -> -1;
        };
    }

    private static Progress progress(Object target) {
        if (!(target instanceof MachineDiagnosticSource source)) {
            return Progress.EMPTY;
        }
        MachineDiagnosticSnapshot snapshot = source.machineDiagnosticSnapshot();
        return new Progress(snapshot.progress(), snapshot.progressMaximum());
    }

    private record Progress(int current, int maximum) {
        private static final Progress EMPTY = new Progress(0, 0);
    }
}
