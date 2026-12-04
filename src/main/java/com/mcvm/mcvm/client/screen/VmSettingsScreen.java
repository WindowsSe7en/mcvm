package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.network.PcCaseVmSettingsPayload;
import com.mcvm.mcvm.vm.VmManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.nio.file.Path;
import java.util.List;

public class VmSettingsScreen extends Screen {
    private static final int PANEL_W = 368;
    private static final int PANEL_H = 252;
    private static final String[] NET_MODES = {"NAT", "BRIDGED", "NONE"};
    private static final String[] OS_PRESETS = {"WINDOWS_7", "WINDOWS_10", "LINUX", "OTHER"};

    private final PcCaseBlockEntity pc;
    @Nullable
    private final Screen parent;

    private boolean audioEnabled;
    private String networkMode;
    private String importedVmRef;
    private String guestOsPreset;
    private boolean accel3d;
    private String customName;

    private volatile List<String> importableVms = List.of();
    private volatile boolean scanning = false;

    private EditBox nameBox;
    private EditBox importPathBox;
    private EditBox passwordBox;
    private String vmPassword;
    private int left;
    private int top;

    public VmSettingsScreen(PcCaseBlockEntity pc, @Nullable Screen parent) {
        super(Component.translatable("screen.mcvm.vm_settings"));
        this.pc = pc;
        this.parent = parent;
        this.audioEnabled = pc.isAudioEnabled();
        this.networkMode = pc.getNetworkMode();
        this.importedVmRef = pc.getImportedVmRef();
        this.guestOsPreset = pc.getGuestOsPreset();
        this.accel3d = pc.isAccel3d();
        this.customName = pc.getCustomName();
        this.vmPassword = VmManager.get().getVmPassword(pc.getOrCreateVmId());
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        if (!scanning && importableVms.isEmpty()) {
            scanImportableVms();
        }
        populateWidgets();
    }

    private void scanImportableVms() {
        scanning = true;
        VmManager.get().runAsync(() -> {
            List<String> found = VmManager.get().listImportableVms(pc.getBackendType());
            this.importableVms = found;
            this.scanning = false;
            if (minecraft != null) {
                minecraft.execute(this::populateWidgets);
            }
        });
    }

    private void browseVmxFile() {
        VmManager.get().runAsync(() -> {
            String chosen = null;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(1);
                filters.put(stack.UTF8("*.vmx"));
                filters.flip();
                String defaultDir = Path.of(System.getProperty("user.home", ""), "Documents", "Virtual Machines").toString();
                chosen = TinyFileDialogs.tinyfd_openFileDialog(
                        "Select VMware .vmx File",
                        defaultDir,
                        filters,
                        "VMware Virtual Machine (*.vmx)",
                        false
                );
            } catch (Throwable ignored) {
            }
            if (chosen != null && !chosen.isBlank()) {
                String finalChosen = chosen.trim();
                if (minecraft != null) {
                    minecraft.execute(() -> {
                        importedVmRef = finalChosen;
                        if (importPathBox != null) {
                            importPathBox.setValue(finalChosen);
                        }
                        populateWidgets();
                    });
                }
            }
        });
    }

    private void saveBoxes() {
        if (nameBox != null) {
            customName = nameBox.getValue().trim();
        }
        if (importPathBox != null) {
            importedVmRef = importPathBox.getValue().trim();
        }
        if (passwordBox != null) {
            vmPassword = passwordBox.getValue();
        }
    }

    private void populateWidgets() {
        saveBoxes();
        clearWidgets();

        // Name box
        nameBox = new EditBox(font, left + 96, top + 35, PANEL_W - 112, 16, Component.literal("VM Name"));
        nameBox.setMaxLength(32);
        nameBox.setValue(customName != null ? customName : "");
        nameBox.setHint(Component.literal("e.g. Gaming PC, Windows 7..."));
        addRenderableWidget(nameBox);

        // Hardware customization grid (2x2)
        int halfW = (PANEL_W - 38) / 2;
        addRenderableWidget(Button.builder(
                Component.literal("OS: " + formatOsPreset(guestOsPreset)),
                b -> {
                    saveBoxes();
                    guestOsPreset = nextIn(OS_PRESETS, guestOsPreset);
                    populateWidgets();
                }
        ).bounds(left + 14, top + 60, halfW, 18).build());

        addRenderableWidget(Button.builder(
                Component.literal("3D Accel: " + (accel3d ? "ON" : "OFF")),
                b -> {
                    saveBoxes();
                    accel3d = !accel3d;
                    populateWidgets();
                }
        ).bounds(left + 20 + halfW, top + 60, halfW, 18).build());

        addRenderableWidget(Button.builder(
                Component.literal("Sound: " + (audioEnabled ? "HD Audio" : "OFF")),
                b -> {
                    saveBoxes();
                    audioEnabled = !audioEnabled;
                    populateWidgets();
                }
        ).bounds(left + 14, top + 82, halfW, 18).build());

        addRenderableWidget(Button.builder(
                Component.literal("Network: " + networkMode),
                b -> {
                    saveBoxes();
                    networkMode = nextIn(NET_MODES, networkMode);
                    populateWidgets();
                }
        ).bounds(left + 20 + halfW, top + 82, halfW, 18).build());

        // Import .vmx / existing VM section
        importPathBox = new EditBox(font, left + 14, top + 124, PANEL_W - 122, 18, Component.literal("Import VM Path"));
        importPathBox.setMaxLength(320);
        importPathBox.setValue(importedVmRef != null ? importedVmRef : "");
        importPathBox.setHint(Component.literal("Paste .vmx path or VBox VM name..."));
        addRenderableWidget(importPathBox);

        addRenderableWidget(Button.builder(Component.literal("Import .vmx..."), b -> browseVmxFile())
                .bounds(left + PANEL_W - 102, top + 124, 88, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Rescan"), b -> {
            saveBoxes();
            scanImportableVms();
        }).bounds(left + 14, top + 146, 70, 16).build());

        addRenderableWidget(Button.builder(Component.literal("Clear Import (Use PC Parts)"), b -> {
            importedVmRef = "";
            if (importPathBox != null) {
                importPathBox.setValue("");
            }
            populateWidgets();
        }).bounds(left + 90, top + 146, 150, 16).build());

        passwordBox = new EditBox(font, left + 244, top + 146, PANEL_W - 258, 16, Component.literal("TPM Password"));
        passwordBox.setMaxLength(64);
        passwordBox.setValue(vmPassword != null ? vmPassword : "");
        passwordBox.setHint(Component.literal("TPM/Enc PW"));
        addRenderableWidget(passwordBox);

        // Quick-pick list (up to 2 discovered VMs)
        int y = top + 168;
        for (int i = 0; i < Math.min(2, importableVms.size()); i++) {
            String vmRef = importableVms.get(i);
            String displayName = vmRef;
            try {
                Path p = Path.of(vmRef);
                if (p.getFileName() != null) {
                    displayName = p.getFileName().toString();
                }
            } catch (Exception ignored) {
            }
            boolean selected = vmRef.equals(importedVmRef);
            String label = (selected ? "[Active] " : "Use: ") + truncate(displayName, 38);
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                importedVmRef = vmRef;
                if (importPathBox != null) {
                    importPathBox.setValue(vmRef);
                }
                populateWidgets();
            }).bounds(left + 14, y, PANEL_W - 28, 18).build());
            y += 20;
        }

        // Bottom actions
        addRenderableWidget(Button.builder(Component.literal("Save & Apply"), b -> {
            saveBoxes();
            VmManager.get().setVmPassword(pc.getOrCreateVmId(), vmPassword);
            pc.setAudioEnabled(audioEnabled);
            pc.setNetworkMode(networkMode);
            pc.setImportedVmRef(importedVmRef);
            pc.setGuestOsPreset(guestOsPreset);
            pc.setAccel3d(accel3d);
            pc.setCustomName(customName);
            PacketDistributor.sendToServer(new PcCaseVmSettingsPayload(
                    pc.getBlockPos(), audioEnabled, networkMode, importedVmRef, guestOsPreset, accel3d, customName
            ));
            if (minecraft != null) {
                minecraft.setScreen(parent);
            }
        }).bounds(left + 14, top + PANEL_H - 26, 120, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> {
            if (minecraft != null) {
                minecraft.setScreen(parent);
            }
        }).bounds(left + PANEL_W - 94, top + PANEL_H - 26, 80, 18).build());
    }

    private static String nextIn(String[] arr, String current) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i].equalsIgnoreCase(current)) {
                return arr[(i + 1) % arr.length];
            }
        }
        return arr[0];
    }

    private static String formatOsPreset(String preset) {
        return switch (preset != null ? preset.toUpperCase() : "WINDOWS_7") {
            case "WINDOWS_7" -> "Windows 7";
            case "WINDOWS_10" -> "Windows 10/11";
            case "LINUX" -> "Linux 64-bit";
            default -> "Other 64-bit";
        };
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        McvmUiTheme.drawPanel(g, font, left, top, PANEL_W, PANEL_H,
                "VM Customization & Import", pc.getBackendType().getDisplayName());

        // Hardware card
        McvmUiTheme.drawCard(g, left + 10, top + 31, PANEL_W - 20, 74);
        g.drawString(font, "Display Name:", left + 16, top + 39, McvmUiTheme.TEXT_MUTED, false);

        // Import card
        McvmUiTheme.drawCard(g, left + 10, top + 110, PANEL_W - 20, 106);
        String importHeader = importedVmRef.isBlank()
                ? "Import Existing VM (Currently using PC Case Parts)"
                : "Imported VM Active";
        g.drawString(font, importHeader, left + 14, top + 113,
                importedVmRef.isBlank() ? McvmUiTheme.TEXT_MUTED : 0xFF44DD55, false);

        if (scanning) {
            g.drawCenteredString(font, "Scanning for existing VMs...", left + PANEL_W / 2, top + 180, 0xFFFFAA00);
        } else if (importableVms.isEmpty()) {
            g.drawCenteredString(font, "Click 'Import .vmx...' to pick any VMware file on your PC.",
                    left + PANEL_W / 2, top + 180, McvmUiTheme.TEXT_MUTED);
        }
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : "..." + s.substring(s.length() - (max - 3));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
