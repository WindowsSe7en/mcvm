package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.McvmConfig;
import com.mcvm.mcvm.client.McvmKeybinds;
import com.mcvm.mcvm.vm.VmBackendType;
import com.mcvm.mcvm.vm.VmManager;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class OobeScreen extends Screen {
    private static final int PANEL_W = 360;
    private static final int PANEL_H = 236;
    private static final int[] FPS_OPTIONS = {10, 15, 20, 30};

    @Nullable
    private final Screen nextScreen;
    private int step = 0; // 0 = Hypervisor, 1 = Controls & Performance, 2 = ISOs & Ready

    private int left;
    private int top;

    // Async detection state
    private volatile boolean scanning = false;
    private volatile String vboxDetectedPath = null;
    private volatile String vmwareDetectedPath = null;
    private volatile int isoCount = 0;

    // Draft settings
    private VmBackendType selectedBackend;
    private String customVboxPath;
    private String customVmwarePath;
    private int fpsLimit;
    private boolean freeOrdering;
    private boolean listeningForRebind = false;

    private EditBox customPathBox;
    private Button rebindBtn;

    public OobeScreen(@Nullable Screen nextScreen) {
        super(Component.translatable("screen.mcvm.oobe"));
        this.nextScreen = nextScreen;
        this.selectedBackend = McvmConfig.CLIENT.defaultBackend.get();
        this.customVboxPath = McvmConfig.CLIENT.virtualBoxPath.get();
        this.customVmwarePath = McvmConfig.CLIENT.vmwarePath.get();
        this.fpsLimit = McvmConfig.CLIENT.frameRateLimit.get();
        this.freeOrdering = McvmConfig.CLIENT.freeOrderingInSurvival.get();
    }

    @Override
    protected void init() {
        this.left = (this.width - PANEL_W) / 2;
        this.top = (this.height - PANEL_H) / 2;

        if (vboxDetectedPath == null && vmwareDetectedPath == null && !scanning) {
            runDetectionAsync();
        }
        populateWidgets();
    }

    private void runDetectionAsync() {
        scanning = true;
        // Temporarily apply custom paths so driver detection checks them
        McvmConfig.CLIENT.virtualBoxPath.set(customVboxPath != null ? customVboxPath.trim() : "");
        McvmConfig.CLIENT.vmwarePath.set(customVmwarePath != null ? customVmwarePath.trim() : "");

        VmManager.get().runAsync(() -> {
            String vbox = VmManager.get().getBackendExecutablePath(VmBackendType.VIRTUALBOX);
            String vmware = VmManager.get().getBackendExecutablePath(VmBackendType.VMWARE);
            List<String> isos = VmManager.get().listAvailableIsos();

            this.vboxDetectedPath = vbox != null ? vbox : "";
            this.vmwareDetectedPath = vmware != null ? vmware : "";
            this.isoCount = isos.size();

            // Auto-select whichever hypervisor is actually installed
            if (vbox == null && vmware != null) {
                this.selectedBackend = VmBackendType.VMWARE;
            } else if (vbox != null && vmware == null) {
                this.selectedBackend = VmBackendType.VIRTUALBOX;
            }
            this.scanning = false;
        });
    }

    private void populateWidgets() {
        clearWidgets();
        customPathBox = null;
        rebindBtn = null;

        if (step == 0) {
            addRenderableWidget(Button.builder(
                    Component.literal("Default Hypervisor: " + selectedBackend.getDisplayName()),
                    b -> {
                        saveCustomPathBox();
                        selectedBackend = selectedBackend.next();
                        populateWidgets();
                    }
            ).bounds(left + 16, top + 114, 210, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal("Re-scan"),
                    b -> {
                        saveCustomPathBox();
                        runDetectionAsync();
                    }
            ).bounds(left + 232, top + 114, 112, 20).build());

            customPathBox = new EditBox(font, left + 16, top + 154, 328, 18, Component.literal("Custom Path"));
            customPathBox.setMaxLength(260);
            String currentCustom = selectedBackend == VmBackendType.VIRTUALBOX ? customVboxPath : customVmwarePath;
            customPathBox.setValue(currentCustom != null ? currentCustom : "");
            customPathBox.setHint(Component.literal("Optional: paste path to " +
                    (selectedBackend == VmBackendType.VIRTUALBOX ? "VBoxManage.exe" : "vmrun.exe")));
            addRenderableWidget(customPathBox);
        } else if (step == 1) {
            rebindBtn = addRenderableWidget(Button.builder(
                    Component.literal(listeningForRebind
                            ? "Press any key now..."
                            : "Unfocus Key: [" + McvmKeybinds.getUnfocusKeyDisplayName() + "] (Click to Change)"),
                    b -> {
                        listeningForRebind = true;
                        populateWidgets();
                    }
            ).bounds(left + 16, top + 64, 328, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal("VM Screen FPS: " + fpsLimit + " FPS"),
                    b -> {
                        int next = FPS_OPTIONS[0];
                        for (int i = 0; i < FPS_OPTIONS.length; i++) {
                            if (FPS_OPTIONS[i] == fpsLimit) {
                                next = FPS_OPTIONS[(i + 1) % FPS_OPTIONS.length];
                                break;
                            }
                        }
                        fpsLimit = next;
                        populateWidgets();
                    }
            ).bounds(left + 16, top + 104, 328, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal("Survival Ordering: " + (freeOrdering ? "Free Mode" : "Standard (Iron/Gold/Emerald)")),
                    b -> {
                        freeOrdering = !freeOrdering;
                        populateWidgets();
                    }
            ).bounds(left + 16, top + 144, 328, 20).build());
        } else if (step == 2) {
            addRenderableWidget(Button.builder(
                    Component.literal("Open ISO Folder (mcvm_isos)"),
                    b -> Util.getPlatform().openFile(VmManager.get().getIsoDir().toFile())
            ).bounds(left + 16, top + 104, 210, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal("Refresh ISOs"),
                    b -> runDetectionAsync()
            ).bounds(left + 232, top + 104, 112, 20).build());
        }

        // Bottom navigation bar
        int navY = top + PANEL_H - 28;
        if (step > 0) {
            addRenderableWidget(Button.builder(Component.literal("< Back"), b -> {
                listeningForRebind = false;
                step--;
                populateWidgets();
            }).bounds(left + 16, navY, 70, 20).build());
        } else {
            addRenderableWidget(Button.builder(Component.literal("Skip"), b -> finishSetup())
                    .bounds(left + 16, navY, 70, 20).build());
        }

        if (step < 2) {
            addRenderableWidget(Button.builder(Component.literal("Next >"), b -> {
                saveCustomPathBox();
                listeningForRebind = false;
                step++;
                populateWidgets();
            }).bounds(left + PANEL_W - 96, navY, 80, 20).build());
        } else {
            addRenderableWidget(Button.builder(Component.literal("Finish Setup"), b -> finishSetup())
                    .bounds(left + PANEL_W - 106, navY, 90, 20).build());
        }
    }

    private void saveCustomPathBox() {
        if (customPathBox != null) {
            String val = customPathBox.getValue().trim();
            if (selectedBackend == VmBackendType.VIRTUALBOX) {
                customVboxPath = val;
            } else {
                customVmwarePath = val;
            }
        }
    }

    private void finishSetup() {
        saveCustomPathBox();
        McvmConfig.CLIENT.defaultBackend.set(selectedBackend);
        McvmConfig.CLIENT.virtualBoxPath.set(customVboxPath != null ? customVboxPath.trim() : "");
        McvmConfig.CLIENT.vmwarePath.set(customVmwarePath != null ? customVmwarePath.trim() : "");
        McvmConfig.CLIENT.frameRateLimit.set(fpsLimit);
        McvmConfig.CLIENT.freeOrderingInSurvival.set(freeOrdering);
        McvmConfig.CLIENT.oobeCompleted.set(true);
        McvmConfig.CLIENT_SPEC.save();

        if (minecraft != null) {
            minecraft.setScreen(nextScreen);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningForRebind) {
            if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
                McvmKeybinds.rebindUnfocusKey(keyCode, scanCode);
            }
            listeningForRebind = false;
            populateWidgets();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        McvmUiTheme.drawPanel(g, font, left, top, PANEL_W, PANEL_H,
                "MCVM First-Time Setup", "Step " + (step + 1) + "/3");

        if (step == 0) {
            g.drawString(font, "1. Hypervisor Detection", left + 16, top + 34, 0xFFE2E8F0, false);

            // VirtualBox status card
            boolean vboxOk = vboxDetectedPath != null && !vboxDetectedPath.isEmpty();
            g.fill(left + 16, top + 48, left + PANEL_W - 16, top + 76, 0xFF1F2633);
            g.drawString(font, "VirtualBox (VBoxManage)", left + 22, top + 53, 0xFFFFFFFF, false);
            String vboxStatus = scanning ? "Scanning..." : (vboxOk ? "[Detected]" : "[Not Found]");
            int vboxColor = scanning ? 0xFFFFAA00 : (vboxOk ? 0xFF44DD55 : 0xFFFF5555);
            g.drawString(font, vboxStatus, left + PANEL_W - font.width(vboxStatus) - 22, top + 53, vboxColor, false);
            g.drawString(font, vboxOk ? truncate(vboxDetectedPath, 48) : "Install VirtualBox or set custom path below",
                    left + 22, top + 64, 0xFFB0BCD0, false);

            // VMware status card
            boolean vmwareOk = vmwareDetectedPath != null && !vmwareDetectedPath.isEmpty();
            g.fill(left + 16, top + 80, left + PANEL_W - 16, top + 108, 0xFF1F2633);
            g.drawString(font, "VMware (vmrun)", left + 22, top + 85, 0xFFFFFFFF, false);
            String vmwareStatus = scanning ? "Scanning..." : (vmwareOk ? "[Detected]" : "[Not Found]");
            int vmwareColor = scanning ? 0xFFFFAA00 : (vmwareOk ? 0xFF44DD55 : 0xFFFF5555);
            g.drawString(font, vmwareStatus, left + PANEL_W - font.width(vmwareStatus) - 22, top + 85, vmwareColor, false);
            g.drawString(font, vmwareOk ? truncate(vmwareDetectedPath, 48) : "Install VMware Workstation/Player or set custom path",
                    left + 22, top + 96, 0xFFB0BCD0, false);

            g.drawString(font, "Custom executable path for " + selectedBackend.getDisplayName() + ":",
                    left + 16, top + 142, 0xFFCBD5E1, false);
        } else if (step == 1) {
            g.drawString(font, "2. Controls & Performance", left + 16, top + 34, 0xFFE2E8F0, false);
            g.drawString(font, "Set your VM unfocus key (also editable in Options -> Key Binds):",
                    left + 16, top + 50, 0xFFB0BCD0, false);
            g.drawString(font, "Lower FPS uses less CPU while capturing VM screens:",
                    left + 16, top + 90, 0xFFB0BCD0, false);
            g.drawString(font, "Choose whether parts cost resources in Survival:",
                    left + 16, top + 130, 0xFFB0BCD0, false);
        } else if (step == 2) {
            g.drawString(font, "3. Bootable ISOs & Ready", left + 16, top + 34, 0xFFE2E8F0, false);
            g.drawString(font, "Drop any OS .iso files (e.g. Linux, Windows, TinyCore) into:",
                    left + 16, top + 52, 0xFFCBD5E1, false);
            String isoDir = VmManager.get().getIsoDir().toString();
            g.drawString(font, truncate(isoDir, 52), left + 16, top + 66, 0xFF38BDF8, false);
            g.drawString(font, "Detected ISOs: " + isoCount + " file(s)", left + 16, top + 84,
                    isoCount > 0 ? 0xFF44DD55 : 0xFFFFAA44, false);

            g.drawString(font, "Quick Start:", left + 16, top + 138, 0xFFFFFFFF, false);
            g.drawString(font, "1. Craft or open the Ordering Tablet to buy PC Case, Monitor & Parts", left + 16, top + 152, 0xFFB0BCD0, false);
            g.drawString(font, "2. Place PC Case + Monitor, insert CPU & RAM, and pick an ISO", left + 16, top + 164, 0xFFB0BCD0, false);
            g.drawString(font, "3. Right-click the Monitor and press Power On!", left + 16, top + 176, 0xFFB0BCD0, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : "..." + s.substring(s.length() - (max - 3));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
