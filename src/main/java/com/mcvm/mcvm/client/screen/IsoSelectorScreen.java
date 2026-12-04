package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.network.UpdateHeldItemPayload;
import com.mcvm.mcvm.registry.McvmDataComponents;
import com.mcvm.mcvm.vm.VmManager;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class IsoSelectorScreen extends Screen {
    private static final int PANEL_W = 320;
    private static final int PANEL_H = 210;

    private final InteractionHand hand;
    private String currentIso;
    private List<String> isos = List.of();
    private int left;
    private int top;

    public IsoSelectorScreen(InteractionHand hand, ItemStack stack) {
        super(Component.translatable("screen.mcvm.iso_selector"));
        this.hand = hand;
        String iso = stack.get(McvmDataComponents.ISO_NAME.get());
        this.currentIso = iso != null ? iso : "";
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        isos = VmManager.get().listAvailableIsos();
        populateWidgets();
    }

    private void populateWidgets() {
        clearWidgets();

        int y = top + 42;
        int maxRows = 5;
        for (int i = 0; i < Math.min(isos.size(), maxRows); i++) {
            String isoName = isos.get(i);
            boolean selected = isoName.equals(currentIso);
            String label = (selected ? "[Selected] " : "") + isoName;
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                currentIso = isoName;
                PacketDistributor.sendToServer(new UpdateHeldItemPayload(
                        hand == InteractionHand.MAIN_HAND, "ISO", isoName, 0
                ));
                onClose();
            }).bounds(left + 16, y, PANEL_W - 32, 20).build());
            y += 24;
        }

        addRenderableWidget(Button.builder(Component.literal("Open ISO Folder"), b ->
                Util.getPlatform().openFile(VmManager.get().getIsoDir().toFile())
        ).bounds(left + 16, top + PANEL_H - 30, 120, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Refresh"), b -> {
            isos = VmManager.get().listAvailableIsos();
            populateWidgets();
        }).bounds(left + 142, top + PANEL_H - 30, 80, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(left + PANEL_W - 76, top + PANEL_H - 30, 60, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        McvmUiTheme.drawPanel(g, font, left, top, PANEL_W, PANEL_H, "Select Bootable ISO", isos.size() + " ISOs");
        g.drawString(font, "Folder: mcvm_isos", left + 16, top + 30, McvmUiTheme.TEXT_MUTED, false);

        if (isos.isEmpty()) {
            g.drawCenteredString(font, "No .iso files found in mcvm_isos.", left + PANEL_W / 2, top + 90, 0xFFFFAA44);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
