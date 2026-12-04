package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.McvmConfig;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.block.ScreenPermission;
import com.mcvm.mcvm.menu.PcCaseMenu;
import com.mcvm.mcvm.network.PcCaseConfigPayload;
import com.mcvm.mcvm.vm.VmBackendType;
import com.mcvm.mcvm.vm.VmInstance;
import com.mcvm.mcvm.vm.VmManager;
import com.mcvm.mcvm.vm.VmState;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class PcCaseScreen extends AbstractContainerScreen<PcCaseMenu> {
    private static final String[] SLOT_LABELS = {"CPU", "RAM", "GPU", "HDD", "ISO"};

    private List<String> availableIsos = List.of();
    private Button powerButton;
    private Button backendButton;
    private Button isoButton;
    private Button permButton;

    public PcCaseScreen(PcCaseMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 230;
        this.imageHeight = 224;
        this.inventoryLabelY = 128;
    }

    @Override
    protected void init() {
        super.init();
        availableIsos = VmManager.get().listAvailableIsos();
        PcCaseBlockEntity pc = menu.getBlockEntity();

        VmBackendType preferred = McvmConfig.CLIENT.defaultBackend.get();
        if (pc.getBackendType() != preferred
                && !VmManager.get().isBackendAvailable(pc.getBackendType())
                && VmManager.get().isBackendAvailable(preferred)) {
            pc.setBackendType(preferred);
            PacketDistributor.sendToServer(new PcCaseConfigPayload(pc.getBlockPos(), preferred.name(), pc.getSelectedIso()));
        }

        int rightX = leftPos + 82;
        int btnW = 136;

        backendButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            VmBackendType next = pc.getBackendType().next();
            pc.setBackendType(next);
            PacketDistributor.sendToServer(new PcCaseConfigPayload(pc.getBlockPos(), next.name(), pc.getSelectedIso()));
            updateButtonLabels();
        }).bounds(rightX, topPos + 22, btnW, 20).build());

        isoButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            availableIsos = VmManager.get().listAvailableIsos();
            String nextIso = "";
            if (!availableIsos.isEmpty()) {
                int idx = availableIsos.indexOf(pc.getSelectedIso());
                if (idx + 1 < availableIsos.size()) {
                    nextIso = availableIsos.get(idx + 1);
                }
            }
            pc.setSelectedIso(nextIso);
            PacketDistributor.sendToServer(new PcCaseConfigPayload(pc.getBlockPos(), pc.getBackendType().name(), nextIso));
            updateButtonLabels();
        }).bounds(rightX, topPos + 46, btnW, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Open ISO Folder"), b ->
                Util.getPlatform().openFile(VmManager.get().getIsoDir().toFile())
        ).bounds(rightX, topPos + 70, 74, 18).build());

        addRenderableWidget(Button.builder(Component.literal("VM Settings"), b -> {
            if (minecraft != null) {
                minecraft.setScreen(new VmSettingsScreen(pc, this));
            }
        }).bounds(rightX + 78, topPos + 70, 58, 18).build());

        powerButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            String vmId = pc.getOrCreateVmId();
            VmInstance vm = VmManager.get().getIfPresent(vmId);
            VmState state = vm != null ? vm.getState() : VmState.STOPPED;
            if (state == VmState.RUNNING || state == VmState.STARTING) {
                VmManager.get().stopVmAsync(vmId, false);
            } else {
                if (pc.hasMinimumHardware()) {
                    VmManager.get().startVmAsync(VmManager.get().buildSpec(pc), pc.getBlockPos());
                }
            }
            updateButtonLabels();
        }).bounds(rightX, topPos + 96, 86, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Reset"), b ->
                VmManager.get().resetVmAsync(pc.getOrCreateVmId())
        ).bounds(rightX + 90, topPos + 96, 46, 20).build());

        permButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            ScreenPermission next = pc.getPermission().next();
            pc.setPermission(next);
            PacketDistributor.sendToServer(new PcCaseConfigPayload(
                    pc.getBlockPos(), pc.getBackendType().name(), pc.getSelectedIso(), next.name(), pc.getTrustedFriends()
            ));
            updateButtonLabels();
        }).bounds(rightX, topPos + 142, btnW, 18).build());

        updateButtonLabels();
    }

    private void updateButtonLabels() {
        PcCaseBlockEntity pc = menu.getBlockEntity();
        VmBackendType backend = pc.getBackendType();
        boolean avail = VmManager.get().isBackendAvailable(backend);
        backendButton.setMessage(Component.literal(backend.getDisplayName() + (avail ? " [OK]" : " [Missing]")));

        String iso = pc.getSelectedIso();
        String isoLabel = (iso == null || iso.isBlank()) ? "ISO: None" : "ISO: " + truncate(iso, 14);
        isoButton.setMessage(Component.literal(isoLabel));

        VmInstance vm = VmManager.get().getIfPresent(pc.getOrCreateVmId());
        VmState state = vm != null ? vm.getState() : VmState.STOPPED;
        if (state == VmState.RUNNING || state == VmState.STARTING) {
            powerButton.setMessage(Component.literal("Power Off"));
        } else {
            powerButton.setMessage(Component.literal("Power On"));
        }
        powerButton.active = pc.hasMinimumHardware() || state == VmState.RUNNING || state == VmState.STARTING;
        if (permButton != null) {
            permButton.setMessage(Component.literal("Access: " + pc.getPermission().getLabel()));
            permButton.active = minecraft != null && minecraft.player != null
                    && (pc.getOwnerUuid() == null || minecraft.player.getUUID().equals(pc.getOwnerUuid()));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtonLabels();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        PcCaseBlockEntity pc = menu.getBlockEntity();
        String headerTitle = !pc.getCustomName().isBlank() ? pc.getCustomName() : title.getString();
        McvmUiTheme.drawPanel(g, font, leftPos, topPos, imageWidth, imageHeight, headerTitle, pc.getBackendType().getDisplayName());

        // Draw crisp slot boxes for all menu slots
        for (Slot slot : menu.slots) {
            int sx = leftPos + slot.x - 1;
            int sy = topPos + slot.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, McvmUiTheme.CARD_BG);
            g.renderOutline(sx, sy, 18, 18, McvmUiTheme.CARD_BORDER);
        }

        // Slot labels next to PC slots
        for (int i = 0; i < SLOT_LABELS.length; i++) {
            g.drawString(font, SLOT_LABELS[i], leftPos + 48, topPos + 24 + i * 22, McvmUiTheme.TEXT_MUTED, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, McvmUiTheme.TEXT_MUTED, false);

        PcCaseBlockEntity pc = menu.getBlockEntity();
        VmInstance vm = VmManager.get().getIfPresent(pc.getOrCreateVmId());
        VmState state = vm != null ? vm.getState() : VmState.STOPPED;

        String statusText = "Status: " + state.getLabel();
        g.drawString(font, statusText, 82, 120, state.getColor(), false);

        if (!pc.hasMinimumHardware()) {
            g.drawString(font, "Insert CPU & RAM", 82, 130, 0xFFFFAA44, false);
        } else if (vm != null && state == VmState.ERROR && !vm.getLastError().isBlank()) {
            g.drawString(font, truncate(vm.getLastError(), 24), 82, 130, 0xFFFF5555, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 2) + "..";
    }
}
