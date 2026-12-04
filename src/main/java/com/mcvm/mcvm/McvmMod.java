package com.mcvm.mcvm;

import com.mcvm.mcvm.network.OrderItemPayload;
import com.mcvm.mcvm.network.PcCaseConfigPayload;
import com.mcvm.mcvm.network.PcCaseVmSettingsPayload;
import com.mcvm.mcvm.network.ProjectorConfigPayload;
import com.mcvm.mcvm.network.ScreenFrameBroadcastPayload;
import com.mcvm.mcvm.network.ScreenFrameUploadPayload;
import com.mcvm.mcvm.network.UpdateHeldItemPayload;
import com.mcvm.mcvm.network.VmStatusPayload;
import com.mcvm.mcvm.registry.McvmBlockEntities;
import com.mcvm.mcvm.registry.McvmBlocks;
import com.mcvm.mcvm.registry.McvmCreativeTabs;
import com.mcvm.mcvm.registry.McvmDataComponents;
import com.mcvm.mcvm.registry.McvmItems;
import com.mcvm.mcvm.registry.McvmMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(McvmMod.MOD_ID)
public class McvmMod {
    public static final String MOD_ID = "mcvm";
    public static final Logger LOGGER = LoggerFactory.getLogger(McvmMod.class);

    public McvmMod(IEventBus modEventBus, ModContainer modContainer) {
        McvmDataComponents.DATA_COMPONENTS.register(modEventBus);
        McvmBlocks.BLOCKS.register(modEventBus);
        McvmItems.ITEMS.register(modEventBus);
        McvmBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        McvmMenus.MENUS.register(modEventBus);
        McvmCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerPayloads);
        modContainer.registerConfig(ModConfig.Type.CLIENT, McvmConfig.CLIENT_SPEC);

        LOGGER.info("MCVM initialized");
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                OrderItemPayload.TYPE,
                OrderItemPayload.STREAM_CODEC,
                OrderItemPayload::handle
        );
        registrar.playToServer(
                PcCaseConfigPayload.TYPE,
                PcCaseConfigPayload.STREAM_CODEC,
                PcCaseConfigPayload::handle
        );
        registrar.playToServer(
                PcCaseVmSettingsPayload.TYPE,
                PcCaseVmSettingsPayload.STREAM_CODEC,
                PcCaseVmSettingsPayload::handle
        );
        registrar.playToServer(
                ProjectorConfigPayload.TYPE,
                ProjectorConfigPayload.STREAM_CODEC,
                ProjectorConfigPayload::handle
        );
        registrar.playToServer(
                ScreenFrameUploadPayload.TYPE,
                ScreenFrameUploadPayload.STREAM_CODEC,
                ScreenFrameUploadPayload::handle
        );
        registrar.playToServer(
                VmStatusPayload.TYPE,
                VmStatusPayload.STREAM_CODEC,
                VmStatusPayload::handle
        );
        registrar.playToServer(
                UpdateHeldItemPayload.TYPE,
                UpdateHeldItemPayload.STREAM_CODEC,
                UpdateHeldItemPayload::handle
        );
        registrar.playToClient(
                ScreenFrameBroadcastPayload.TYPE,
                ScreenFrameBroadcastPayload.STREAM_CODEC,
                ScreenFrameBroadcastPayload::handle
        );
    }
}
