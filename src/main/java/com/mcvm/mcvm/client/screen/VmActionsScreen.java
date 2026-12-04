package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.network.PcCaseConfigPayload;
import com.mcvm.mcvm.registry.McvmDataComponents;
import com.mcvm.mcvm.vm.VmInstance;
import com.mcvm.mcvm.vm.VmManager;
import com.mcvm.mcvm.vm.VmState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class VmActionsScreen extends Screen {
    private static final int PANEL_W = 356;
    private static final int PANEL_H = 248;

    private final PcCaseBlockEntity pc;
    @Nullable
    private final Screen parent;
    private List<String> availableIsos = List.of();
    private String statusMessage = "";
    private Button pauseBtn;
    private Button forceOffBtn;
    private Button resetBtn;
    private Button cadBtn;
    private int left;
    private int top;

    public VmActionsScreen(PcCaseBlockEntity pc, @Nullable Screen parent) {
        super(Component.translatable("screen.mcvm.vm_actions"));
        this.pc = pc;
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        availableIsos = VmManager.get().listAvailableIsos();
        populateWidgets();
    }

    private void setStatus(String msg) {
        if (minecraft != null) {
            minecraft.execute(() -> {
                this.statusMessage = msg != null ? msg : "";
                populateWidgets();
            });
        }
    }

    private void populateWidgets() {
        clearWidgets();
        String vmId = pc.getOrCreateVmId();
        VmInstance vm = VmManager.get().getIfPresent(vmId);
        VmState state = vm != null ? vm.getState() : VmState.STOPPED;
        boolean runningOrPaused = state == VmState.RUNNING || state == VmState.PAUSED;

        int colW = (PANEL_W - 36) / 2;

        // Section 1: Power & Execution
        pauseBtn = addRenderableWidget(Button.builder(
                Component.literal(state == VmState.PAUSED ? "Resume VM" : "Pause VM"),
                b -> VmManager.get().pauseOrResumeVmAsync(vmId, this::setStatus)
        ).bounds(left + 14, top + 46, colW, 20).build());
        pauseBtn.active = runningOrPaused;

        resetBtn = addRenderableWidget(Button.builder(Component.literal("Soft Reset"), b -> {
            VmManager.get().resetVmAsync(vmId);
            setStatus("Sent soft reset");
        }).bounds(left + 22 + colW, top + 46, colW, 20).build());
        resetBtn.active = state == VmState.RUNNING;

        forceOffBtn = addRenderableWidget(Button.builder(Component.literal("Force Power Off"), b -> {
            VmManager.get().stopVmAsync(vmId, true);
            setStatus("Forcing VM power off...");
        }).bounds(left + 14, top + 70, colW, 20).build());
        forceOffBtn.active = runningOrPaused || state == VmState.STARTING;

        cadBtn = addRenderableWidget(Button.builder(Component.literal("Send Ctrl+Alt+Del"), b -> {
            VmManager.get().sendCtrlAltDelAsync(vmId);
            setStatus("Sent Ctrl+Alt+Del");
        }).bounds(left + 22 + colW, top + 70, colW, 20).build());
        cadBtn.active = state == VmState.RUNNING;

        // Section 2: Media & Disks
        String iso = pc.getSelectedIso();
        String isoLabel = (iso == null || iso.isBlank()) ? "ISO: None (Click to Cycle)" : "ISO: " + truncate(iso, 20);
        addRenderableWidget(Button.builder(Component.literal(isoLabel), b -> {
            availableIsos = VmManager.get().listAvailableIsos();
            String nextIso = "";
            if (!availableIsos.isEmpty()) {
                int idx = availableIsos.indexOf(pc.getSelectedIso());
                if (idx + 1 < availableIsos.size()) {
                    nextIso = availableIsos.get(idx + 1);
                }
            }
            pc.setSelectedIso(nextIso);
            PacketDistributor.sendToServer(new PcCaseConfigPayload(
                    pc.getBlockPos(), pc.getBackendType().name(), nextIso
            ));
            VmManager.get().swapIsoAsync(vmId, pc.getBackendType(), nextIso, this::setStatus);
            populateWidgets();
        }).bounds(left + 14, top + 114, PANEL_W - 108, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Eject ISO"), b -> {
            pc.setSelectedIso("");
            PacketDistributor.sendToServer(new PcCaseConfigPayload(
                    pc.getBlockPos(), pc.getBackendType().name(), ""
            ));
            VmManager.get().swapIsoAsync(vmId, pc.getBackendType(), "", this::setStatus);
            populateWidgets();
        }).bounds(left + PANEL_W - 88, top + 114, 74, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Insert / Eject Tools CD"), b ->
                VmManager.get().mountToolsIsoAsync(vmId, pc.getBackendType(), this::setStatus)
        ).bounds(left + 14, top + 138, colW, 20).build());

        addRenderableWidget(Button.builder(Component.literal("VM Hardware & Import"), b -> {
            if (minecraft != null) {
                minecraft.setScreen(new VmSettingsScreen(pc, this));
            }
        }).bounds(left + 22 + colW, top + 138, colW, 20).build());

        // Section 3: Resolution hints
        int resW = (PANEL_W - 40) / 3;
        addRenderableWidget(Button.builder(Component.literal("800x600"), b -> {
            VmManager.get().sendResolutionHintAsync(vmId, 800, 600);
            setStatus("Sent 800x600 hint");
        }).bounds(left + 14, top + 182, resW, 18).build());

        addRenderableWidget(Button.builder(Component.literal("1280x720"), b -> {
            VmManager.get().sendResolutionHintAsync(vmId, 1280, 720);
            setStatus("Sent 1280x720 hint");
        }).bounds(left + 20 + resW, top + 182, resW, 18).build());

        addRenderableWidget(Button.builder(Component.literal("1920x1080"), b -> {
            VmManager.get().sendResolutionHintAsync(vmId, 1920, 1080);
            setStatus("Sent 1920x1080 hint");
        }).bounds(left + 26 + resW * 2, top + 182, resW, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Back to Screen"), b -> {
            if (minecraft != null) {
                minecraft.setScreen(parent);
            }
        }).bounds(left + PANEL_W - 114, top + PANEL_H - 26, 100, 18).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        VmInstance vm = VmManager.get().getIfPresent(pc.getOrCreateVmId());
        VmState state = vm != null ? vm.getState() : VmState.STOPPED;
        McvmUiTheme.drawPanel(g, font, left, top, PANEL_W, PANEL_H,
                "VM Control Menu", state.getLabel());

        McvmUiTheme.drawCard(g, left + 10, top + 31, PANEL_W - 20, 65);
        g.drawString(font, "Execution & Power", left + 16, top + 35, McvmUiTheme.TEXT_MUTED, false);

        McvmUiTheme.drawCard(g, left + 10, top + 100, PANEL_W - 20, 64);
        String diskSummary = getDiskSummary();
        g.drawString(font, "Media & Storage (" + diskSummary + ")", left + 16, top + 104, McvmUiTheme.TEXT_MUTED, false);

        McvmUiTheme.drawCard(g, left + 10, top + 168, PANEL_W - 20, 38);
        g.drawString(font, "Display Resolution Hint (VirtualBox)", left + 16, top + 172, McvmUiTheme.TEXT_MUTED, false);

        if (!statusMessage.isBlank()) {
            g.drawString(font, truncate(statusMessage, 42), left + 14, top + PANEL_H - 21, 0xFF38BDF8, false);
        }
    }

    private String getDiskSummary() {
        if (!pc.getImportedVmRef().isBlank()) {
            return "Imported VM";
        }
        ItemStack hdd = pc.getInventory().getStackInSlot(PcCaseBlockEntity.SLOT_HDD);
        if (hdd.isEmpty()) {
            return "No HDD";
        }
        McvmDataComponents.DiskData data = hdd.get(McvmDataComponents.DISK_DATA.get());
        return data != null ? data.sizeGb() + " GB " + data.format() : "HDD";
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 2) + "..";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
