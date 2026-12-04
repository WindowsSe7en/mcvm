package com.mcvm.mcvm.client;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.client.render.MonitorBlockEntityRenderer;
import com.mcvm.mcvm.client.render.ProjectorBlockEntityRenderer;
import com.mcvm.mcvm.client.render.VmTextureCache;
import com.mcvm.mcvm.client.screen.PcCaseScreen;
import com.mcvm.mcvm.registry.McvmBlockEntities;
import com.mcvm.mcvm.registry.McvmMenus;
import com.mcvm.mcvm.vm.VmManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = McvmMod.MOD_ID, dist = Dist.CLIENT)
public class McvmClient {
    public McvmClient(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::registerKeyMappings);
        modEventBus.addListener(this::registerMenuScreens);
        modEventBus.addListener(this::registerRenderers);

        NeoForge.EVENT_BUS.addListener(this::onLoggingOut);
    }

    private void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(McvmKeybinds.UNFOCUS_VM);
    }

    private void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(McvmMenus.PC_CASE_MENU.get(), PcCaseScreen::new);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(McvmBlockEntities.MONITOR.get(), MonitorBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(McvmBlockEntities.PROJECTOR.get(), ProjectorBlockEntityRenderer::new);
    }

    private void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        VmManager.get().stopAllAsync();
        VmTextureCache.clearAll();
    }
}
