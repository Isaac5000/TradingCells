package com.cosmocraft.trading_cells.feature.energy.adapters.output.client;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigBlueprint;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MultiblockBlueprintScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Opens a purely informational screen; no packet or server permissions are needed. */
final class OilRigGuideInteraction {
    private OilRigGuideInteraction() {}

    static void open(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND
                || !event.getItemStack().isEmpty()
                || !event.getEntity().getOffhandItem().isEmpty()
                || !event.getLevel().getBlockState(event.getPos()).is(OilRegistration.DRILL.get())) {
            return;
        }
        Minecraft.getInstance().gui.setScreen(new MultiblockBlueprintScreen(OilRigBlueprint.create()));
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
