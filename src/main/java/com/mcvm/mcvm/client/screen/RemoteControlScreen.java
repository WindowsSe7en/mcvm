package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.vm.VmInstance;
import com.mcvm.mcvm.vm.VmManager;
import com.mcvm.mcvm.vm.VmState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public class RemoteControlScreen extends Screen {
    private static final int PANEL_W = 180;
    private static final int PANEL_H = 210;

    @Nullable
    private final BlockPos pcPos;
    private int left;
    private int top;

    public RemoteControlScreen(@Nullable BlockPos pcPos) {
        super(Component.translatable("screen.mcvm.remote_control"));
        this.pcPos = pcPos;
    }

    @Nullable
    private PcCaseBlockEntity resolvePc() {
        if (pcPos == null || minecraft == null || minecraft.level == null) {
            return null;
        }
        if (minecraft.level.getBlockEntity(pcPos) instanceof PcCaseBlockEntity pc) {
            return pc;
        }
        return null;
    }

    private void sendTapKey(int glfwKey) {
        PcCaseBlockEntity pc = resolvePc();
        if (pc == null) {
            return;
        }
        String vmId = pc.getOrCreateVmId();
        VmManager.get().sendKeyAsync(vmId, glfwKey, true);
        VmManager.get().sendKeyAsync(vmId, glfwKey, false);
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        clearWidgets();

        PcCaseBlockEntity pc = resolvePc();
        boolean canCtrl = pc != null && minecraft != null && minecraft.player != null && pc.canInteract(minecraft.player);

        Button powerBtn = addRenderableWidget(Button.builder(Component.literal("Power Toggle"), b -> {
            PcCaseBlockEntity target = resolvePc();
            if (target == null) {
                return;
            }
            String vmId = target.getOrCreateVmId();
            VmInstance vm = VmManager.get().getIfPresent(vmId);
            VmState st = vm != null ? vm.getState() : VmState.STOPPED;
            if (st == VmState.RUNNING || st == VmState.STARTING) {
                VmManager.get().stopVmAsync(vmId, false);
            } else if (target.hasMinimumHardware()) {
                VmManager.get().startVmAsync(VmManager.get().buildSpec(target), target.getBlockPos());
            }
        }).bounds(left + 20, top + 38, PANEL_W - 40, 20).build());
        powerBtn.active = canCtrl;

        Button playPauseBtn = addRenderableWidget(Button.builder(Component.literal("Play / Pause (Space)"), b ->
                sendTapKey(GLFW.GLFW_KEY_SPACE)
        ).bounds(left + 20, top + 64, PANEL_W - 40, 20).build());
        playPauseBtn.active = canCtrl;

        // D-Pad
        int cx = left + PANEL_W / 2;
        Button up = addRenderableWidget(Button.builder(Component.literal("▲"), b -> sendTapKey(GLFW.GLFW_KEY_UP))
                .bounds(cx - 16, top + 92, 32, 20).build());
        Button leftBtn = addRenderableWidget(Button.builder(Component.literal("◄"), b -> sendTapKey(GLFW.GLFW_KEY_LEFT))
                .bounds(cx - 52, top + 114, 32, 20).build());
        Button okBtn = addRenderableWidget(Button.builder(Component.literal("OK"), b -> sendTapKey(GLFW.GLFW_KEY_ENTER))
                .bounds(cx - 16, top + 114, 32, 20).build());
        Button rightBtn = addRenderableWidget(Button.builder(Component.literal("►"), b -> sendTapKey(GLFW.GLFW_KEY_RIGHT))
                .bounds(cx + 20, top + 114, 32, 20).build());
        Button down = addRenderableWidget(Button.builder(Component.literal("▼"), b -> sendTapKey(GLFW.GLFW_KEY_DOWN))
                .bounds(cx - 16, top + 136, 32, 20).build());

        up.active = canCtrl;
        leftBtn.active = canCtrl;
        okBtn.active = canCtrl;
        rightBtn.active = canCtrl;
        down.active = canCtrl;

        Button escBtn = addRenderableWidget(Button.builder(Component.literal("Back (Esc)"), b -> sendTapKey(GLFW.GLFW_KEY_ESCAPE))
                .bounds(left + 20, top + 162, 82, 18).build());
        escBtn.active = canCtrl;

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(left + PANEL_W - 72, top + 162, 52, 18).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        PcCaseBlockEntity pc = resolvePc();
        McvmUiTheme.drawPanel(g, font, left, top, PANEL_W, PANEL_H, "TV Remote", pc != null ? "Paired" : "Unpaired");
        String status = pc == null ? "Right-click TV to pair" : pc.getBlockPos().toShortString();
        g.drawCenteredString(font, status, left + PANEL_W / 2, top + 28, pc == null ? 0xFFFFAA44 : 0xFF44DD55);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
