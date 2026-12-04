package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.block.MonitorBlockEntity;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.client.McvmKeybinds;
import com.mcvm.mcvm.client.render.VmTextureCache;
import com.mcvm.mcvm.vm.VmInstance;
import com.mcvm.mcvm.vm.VmManager;
import com.mcvm.mcvm.vm.VmState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class VmMonitorScreen extends Screen {
    private static final int TOP_BAR_H = 28;

    private final MonitorBlockEntity monitor;
    private boolean focused = false;
    private boolean listeningForRebind = false;

    private Button powerBtn;
    private Button menuBtn;
    private Button focusBtn;
    private Button rebindBtn;
    private String bannerMessage = "";
    private long bannerExpireMs = 0L;

    private int screenX;
    private int screenY;
    private int screenW;
    private int screenH;
    private int drawX;
    private int drawY;
    private int drawW;
    private int drawH;
    private double lastMouseX = -1;
    private double lastMouseY = -1;
    private int activeMouseButtons = 0;
    private long lastMouseMoveMs = 0L;

    public VmMonitorScreen(MonitorBlockEntity monitor) {
        super(Component.translatable("screen.mcvm.monitor"));
        this.monitor = monitor;
    }

    @Override
    protected void init() {
        clearWidgets();
        int x = 8;
        int y = 4;

        powerBtn = addRenderableWidget(Button.builder(Component.literal("Power"), b -> {
            PcCaseBlockEntity pc = monitor.getLinkedPc();
            if (pc == null) {
                return;
            }
            String vmId = pc.getOrCreateVmId();
            VmInstance vm = VmManager.get().getIfPresent(vmId);
            VmState state = vm != null ? vm.getState() : VmState.STOPPED;
            if (state == VmState.RUNNING || state == VmState.STARTING || state == VmState.PAUSED) {
                VmManager.get().stopVmAsync(vmId, false);
            } else if (pc.hasMinimumHardware()) {
                VmManager.get().startVmAsync(VmManager.get().buildSpec(pc), pc.getBlockPos());
            }
        }).bounds(x, y, 56, 20).build());
        x += 60;

        menuBtn = addRenderableWidget(Button.builder(Component.literal("VM Menu"), b -> {
            PcCaseBlockEntity pc = monitor.getLinkedPc();
            if (pc != null && minecraft != null) {
                focused = false;
                minecraft.setScreen(new VmActionsScreen(pc, this));
            }
        }).bounds(x, y, 64, 20).build());
        x += 68;

        focusBtn = addRenderableWidget(Button.builder(Component.empty(), b -> {
            focused = !focused;
            listeningForRebind = false;
            if (focused) {
                setFocused(null);
            }
            updateHeaderButtons();
        }).bounds(x, y, 86, 20).build());
        x += 90;

        rebindBtn = addRenderableWidget(Button.builder(Component.empty(), b -> {
            listeningForRebind = true;
            focused = false;
            updateHeaderButtons();
        }).bounds(x, y, 126, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(this.width - 54, y, 46, 20).build());

        // Compute 16:9 viewport area below top bar
        int availW = this.width - 24;
        int availH = this.height - TOP_BAR_H - 16;
        if (availW * 9 > availH * 16) {
            screenH = Math.max(120, availH);
            screenW = (screenH * 16) / 9;
        } else {
            screenW = Math.max(160, availW);
            screenH = (screenW * 9) / 16;
        }
        screenX = (this.width - screenW) / 2;
        screenY = TOP_BAR_H + (this.height - TOP_BAR_H - screenH) / 2;
        drawX = screenX;
        drawY = screenY;
        drawW = screenW;
        drawH = screenH;

        updateHeaderButtons();
    }

    private boolean canControl() {
        PcCaseBlockEntity pc = monitor.getLinkedPc();
        return pc != null && minecraft != null && minecraft.player != null && pc.canInteract(minecraft.player);
    }

    private void updateHeaderButtons() {
        PcCaseBlockEntity pc = monitor.getLinkedPc();
        VmInstance vm = pc != null ? VmManager.get().getIfPresent(pc.getOrCreateVmId()) : null;
        VmState state = vm != null ? vm.getState() : VmState.STOPPED;
        boolean allowed = canControl();

        powerBtn.setMessage(Component.literal((state == VmState.RUNNING || state == VmState.STARTING || state == VmState.PAUSED) ? "Power Off" : "Power On"));
        powerBtn.active = allowed && (pc.hasMinimumHardware() || state == VmState.RUNNING || state == VmState.STARTING || state == VmState.PAUSED);
        menuBtn.active = allowed;
        focusBtn.active = allowed;

        if (!allowed) {
            focused = false;
            focusBtn.setMessage(Component.literal("View Only"));
        } else {
            focusBtn.setMessage(Component.literal(focused ? "Input: FOCUSED" : "Input: Free"));
        }
        if (listeningForRebind) {
            rebindBtn.setMessage(Component.literal("Press any key..."));
        } else {
            rebindBtn.setMessage(Component.literal("Unfocus: [" + McvmKeybinds.getUnfocusKeyDisplayName() + "]"));
        }
    }

    @Override
    public void tick() {
        super.tick();
        updateHeaderButtons();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xFF0E1117);
        g.fill(0, 0, this.width, TOP_BAR_H, 0xFF181E29);
        g.fill(0, TOP_BAR_H, this.width, TOP_BAR_H + 1, 0xFF334155);

        // Screen bezel
        g.fill(screenX - 2, screenY - 2, screenX + screenW + 2, screenY + screenH + 2,
                focused ? 0xFF38BDF8 : 0xFF334155);
        g.fill(screenX, screenY, screenX + screenW, screenY + screenH, 0xFF000000);

        PcCaseBlockEntity pc = monitor.getLinkedPc();
        if (pc == null) {
            g.drawCenteredString(font, "No PC Case linked! Place a PC Case nearby or use a Linking Cable.",
                    this.width / 2, screenY + screenH / 2 - 4, 0xFFFFAA44);
        } else {
            String vmId = pc.getOrCreateVmId();
            VmInstance vm = VmManager.get().getIfPresent(vmId);
            VmState state = vm != null ? vm.getState() : VmState.STOPPED;
            VmTextureCache.EntryHandle handle = VmTextureCache.getUpdatedTexture(vmId);

            if (handle != null && state == VmState.RUNNING) {
                int imgW = Math.max(1, handle.width());
                int imgH = Math.max(1, handle.height());
                if (screenW * imgH > screenH * imgW) {
                    drawH = screenH;
                    drawW = (drawH * imgW) / imgH;
                } else {
                    drawW = screenW;
                    drawH = (drawW * imgH) / imgW;
                }
                drawX = screenX + (screenW - drawW) / 2;
                drawY = screenY + (screenH - drawH) / 2;
                g.blit(handle.location(), drawX, drawY, drawW, drawH, 0, 0,
                        imgW, imgH, imgW, imgH);
            } else {
                String msg = switch (state) {
                    case STOPPED -> "VM is Powered Off (" + pc.getBackendType().getDisplayName() + "). Click 'Power On' above.";
                    case STARTING -> "Booting " + pc.getBackendType().getDisplayName() + " VM...";
                    case PAUSED -> "VM Paused — Open 'VM Menu' above to Resume.";
                    case STOPPING -> "Shutting down VM...";
                    case RUNNING -> "Waiting for video output...";
                    case ERROR -> "Error: " + (vm != null ? vm.getLastError() : "Unknown error");
                };
                int color = state == VmState.ERROR ? 0xFFFF5555 : 0xFFCBD5E1;
                g.drawCenteredString(font, msg, this.width / 2, screenY + screenH / 2 - 4, color);
                if (state == VmState.RUNNING && vm != null && !vm.getLastCaptureError().isBlank()) {
                    g.drawCenteredString(font, vm.getLastCaptureError(),
                            this.width / 2, screenY + screenH / 2 + 10, 0xFFFFAA44);
                }
            }
        }
        if (!bannerMessage.isBlank() && System.currentTimeMillis() < bannerExpireMs) {
            g.fill(screenX + 10, screenY + 8, screenX + screenW - 10, screenY + 24, 0xCC1E293B);
            g.drawCenteredString(font, bannerMessage, this.width / 2, screenY + 12, 0xFF38BDF8);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningForRebind) {
            if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
                McvmKeybinds.rebindUnfocusKey(keyCode, scanCode);
            }
            listeningForRebind = false;
            updateHeaderButtons();
            return true;
        }

        if (focused) {
            if (McvmKeybinds.matchesUnfocusKey(keyCode, scanCode)) {
                focused = false;
                updateHeaderButtons();
                return true;
            }
            PcCaseBlockEntity pc = monitor.getLinkedPc();
            if (pc != null) {
                VmManager.get().sendKeyAsync(pc.getOrCreateVmId(), keyCode, true);
            }
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (focused && !McvmKeybinds.matchesUnfocusKey(keyCode, scanCode)) {
            PcCaseBlockEntity pc = monitor.getLinkedPc();
            if (pc != null) {
                VmManager.get().sendKeyAsync(pc.getOrCreateVmId(), keyCode, false);
            }
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    private static int toVncButtonBit(int glfwButton) {
        return switch (glfwButton) {
            case 0 -> 1; // Left
            case 1 -> 4; // Right
            case 2 -> 2; // Middle
            default -> 0;
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (isInsideScreen(mouseX, mouseY) && canControl()) {
            if (!focused) {
                focused = true;
                setFocused(null);
                updateHeaderButtons();
            }
            activeMouseButtons |= toVncButtonBit(button);
            sendMouse(mouseX, mouseY, activeMouseButtons);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        activeMouseButtons &= ~toVncButtonBit(button);
        if (focused && isInsideScreen(mouseX, mouseY)) {
            sendMouse(mouseX, mouseY, activeMouseButtons);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (focused && isInsideScreen(mouseX, mouseY)) {
            long now = System.currentTimeMillis();
            if (now - lastMouseMoveMs >= 16L) {
                lastMouseMoveMs = now;
                sendMouse(mouseX, mouseY, activeMouseButtons);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (focused && isInsideScreen(mouseX, mouseY)) {
            long now = System.currentTimeMillis();
            if (now - lastMouseMoveMs >= 16L) {
                lastMouseMoveMs = now;
                sendMouse(mouseX, mouseY, activeMouseButtons);
            }
        }
        super.mouseMoved(mouseX, mouseY);
    }

    private boolean isInsideScreen(double mx, double my) {
        return mx >= screenX && mx <= screenX + screenW && my >= screenY && my <= screenY + screenH;
    }

    private void sendMouse(double mx, double my, int buttonsMask) {
        PcCaseBlockEntity pc = monitor.getLinkedPc();
        if (pc == null) {
            return;
        }
        int dx = lastMouseX < 0 ? 0 : (int) Math.round(mx - lastMouseX);
        int dy = lastMouseY < 0 ? 0 : (int) Math.round(my - lastMouseY);
        lastMouseX = mx;
        lastMouseY = my;

        int absX = (int) (Math.max(0.0, Math.min(1.0, (mx - drawX) / Math.max(1.0, drawW))) * 32767.0);
        int absY = (int) (Math.max(0.0, Math.min(1.0, (my - drawY) / Math.max(1.0, drawH))) * 32767.0);
        VmManager.get().sendMouseAsync(pc.getOrCreateVmId(), dx, dy, absX, absY, buttonsMask);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
