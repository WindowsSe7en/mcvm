package com.mcvm.mcvm.client;

import com.mcvm.mcvm.McvmConfig;
import com.mcvm.mcvm.block.MonitorBlockEntity;
import com.mcvm.mcvm.block.ProjectorBlockEntity;
import com.mcvm.mcvm.client.render.VmTextureCache;
import com.mcvm.mcvm.client.screen.DiskConfigScreen;
import com.mcvm.mcvm.client.screen.IsoSelectorScreen;
import com.mcvm.mcvm.client.screen.OobeScreen;
import com.mcvm.mcvm.client.screen.OrderingTabletScreen;
import com.mcvm.mcvm.client.screen.ProjectorConfigScreen;
import com.mcvm.mcvm.client.screen.RemoteControlScreen;
import com.mcvm.mcvm.client.screen.VmMonitorScreen;
import com.mcvm.mcvm.vm.VmInstance;
import com.mcvm.mcvm.vm.VmManager;
import com.mcvm.mcvm.vm.VmState;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

public final class McvmClientHooks {
    public static void openOrderingTablet() {
        openWithOobeIfNeeded(new OrderingTabletScreen());
    }

    public static void openMonitorScreen(BlockPos monitorPos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getBlockEntity(monitorPos) instanceof MonitorBlockEntity monitor) {
            openWithOobeIfNeeded(new VmMonitorScreen(monitor));
        }
    }

    public static void openDiskConfig(InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            ItemStack stack = mc.player.getItemInHand(hand);
            mc.setScreen(new DiskConfigScreen(hand, stack));
        }
    }

    public static void openIsoSelector(InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            ItemStack stack = mc.player.getItemInHand(hand);
            mc.setScreen(new IsoSelectorScreen(hand, stack));
        }
    }

    public static void openRemoteControl(BlockPos pcPos) {
        Minecraft.getInstance().setScreen(new RemoteControlScreen(pcPos));
    }

    public static void openProjectorConfig(BlockPos projectorPos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getBlockEntity(projectorPos) instanceof ProjectorBlockEntity proj) {
            mc.setScreen(new ProjectorConfigScreen(proj));
        }
    }

    public static void handleRemoteScreenFrame(String vmId, byte[] jpegBytes) {
        if (vmId == null || jpegBytes == null || jpegBytes.length == 0) {
            return;
        }
        VmInstance local = VmManager.get().getIfPresent(vmId);
        if (local != null && local.getState() == VmState.RUNNING) {
            return; // Owner already has local high-res feed
        }
        VmManager.get().runAsync(() -> {
            try {
                BufferedImage bi = ImageIO.read(new ByteArrayInputStream(jpegBytes));
                if (bi == null) {
                    return;
                }
                int w = bi.getWidth();
                int h = bi.getHeight();
                NativeImage img = new NativeImage(NativeImage.Format.RGBA, w, h, false);
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int argb = bi.getRGB(x, y);
                        int r = (argb >> 16) & 0xFF;
                        int g = (argb >> 8) & 0xFF;
                        int b = argb & 0xFF;
                        img.setPixelRGBA(x, y, (0xFF << 24) | (b << 16) | (g << 8) | r);
                    }
                }
                VmTextureCache.putRemoteFrame(vmId, img);
            } catch (Exception ignored) {
            }
        });
    }

    private static void openWithOobeIfNeeded(Screen target) {
        Minecraft mc = Minecraft.getInstance();
        if (!McvmConfig.CLIENT.oobeCompleted.get()) {
            mc.setScreen(new OobeScreen(target));
        } else {
            mc.setScreen(target);
        }
    }

    private McvmClientHooks() {
    }
}
