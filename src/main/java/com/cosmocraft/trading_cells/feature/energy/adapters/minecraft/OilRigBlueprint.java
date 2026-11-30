package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.platform.neoforge.machine.MultiblockBlueprint;
import java.util.ArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;

/** Projects the authoritative rig pattern, rather than maintaining a second set of coordinates. */
public final class OilRigBlueprint {
    private OilRigBlueprint() {}

    public static MultiblockBlueprint create() {
        var placements = new ArrayList<MultiblockBlueprint.Placement>();
        placements.add(new MultiblockBlueprint.Placement(1, 0, 1, OilRegistration.DRILL_ITEM.get(), false,
                OilRegistration.DRILL.get().defaultBlockState().setValue(AbstractPortableMachineBlock.FACING, Direction.NORTH)));
        for (var cell : OilRigPattern.cells()) {
            var state = OilRigPattern.block(cell.role()).defaultBlockState();
            if (cell.role() == OilRigPattern.Role.FRAME) {
                state = OilRigFrameBlock.withConnections(state, side -> {
                    int x = cell.x() + side.getStepX(), z = cell.z() + side.getStepZ();
                    return (x == 0 && z == 0 && cell.y() == 0) || OilRigPattern.cells().stream()
                            .anyMatch(other -> other.x() == x && other.z() == z && other.y() == cell.y()
                                    && other.role() != OilRigPattern.Role.CLEAR);
                }).setValue(OilRigFrameBlock.UP, OilRigPattern.cells().stream().anyMatch(other ->
                        other.x() == cell.x() && other.z() == cell.z() && other.y() == cell.y() + 1
                                && other.role() == OilRigPattern.Role.FRAME));
            }
            placements.add(new MultiblockBlueprint.Placement(cell.x() + 1, cell.y(), cell.z() + 1,
                    OilRigPattern.block(cell.role()).asItem(), cell.role() == OilRigPattern.Role.CLEAR, state));
        }
        return new MultiblockBlueprint(Component.translatable("gui.trading_cells.multiblock.oil_rig"),
                3, 3, OilRigPattern.MOTOR_LEVEL + 1, placements);
    }
}
