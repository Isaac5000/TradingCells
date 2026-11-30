package com.cosmocraft.trading_cells.platform.neoforge.bootstrap;

import com.cosmocraft.trading_cells.feature.logistics.adapters.output.client.LogisticsClientPlugin;
import com.cosmocraft.trading_cells.platform.neoforge.client.network.TradingCellClientPayloadRegistration;
import com.cosmocraft.trading_cells.platform.neoforge.client.ExperienceFluidClientRegistration;
import com.cosmocraft.trading_cells.platform.neoforge.client.render.BlockEntityItemRenderSupport;
import com.cosmocraft.trading_cells.platform.neoforge.client.particle.BlockBreakParticleExtensions;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MultiblockSceneRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = TradingCells.MOD_ID, dist = Dist.CLIENT)
public class TradingCellsClient {
    public TradingCellsClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        LogisticsClientPlugin.registerGameEvents();
        var modBus = container.getEventBus();
        if (modBus != null) {
            modBus.addListener(TradingCellClientPayloadRegistration::onRegisterClientPayloads);
            modBus.addListener(ExperienceFluidClientRegistration::onRegisterFluidModels);
            modBus.addListener((net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent event) ->
                    event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, "block_entity_item"),
                            BlockEntityItemRenderSupport.Unbaked.MAP_CODEC));
            ClientPluginCatalog.register(modBus);
            modBus.addListener(BlockBreakParticleExtensions::register);
            modBus.addListener(MultiblockSceneRenderer::register);
        }
    }
}
