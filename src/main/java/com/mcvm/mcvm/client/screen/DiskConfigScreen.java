package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.network.UpdateHeldItemPayload;
import com.mcvm.mcvm.registry.McvmDataComponents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class DiskConfigScreen extends Screen {
    private static final int PANEL_W = 280;
    private static final int PANEL_H = 160;
    private static final int[] SIZES_GB = {10, 20, 40, 64, 120, 250};
    private static final String[] FORMATS = {"AUTO", "VDI", "VMDK"};

    private final InteractionHand hand;
    private int sizeIndex = 1;
    private int formatIndex = 0;
    private int left;
    private int top;

    public DiskConfigScreen(InteractionHand hand, ItemStack stack) {
        super(Component.translatable("screen.mcvm.disk_config"));
        this.hand = hand;
        McvmDataComponents.DiskData data = stack.get(McvmDataComponents.DISK_DATA.get());
        if (data != null) {
            for (int i = 0; i < SIZES_GB.length; i++) {
                if (SIZES_GB[i] == data.sizeGb()) {
                    sizeIndex = i;
                    break;
                }
            }
            for (int i = 0; i < FORMATS.length; i++) {
                if (FORMATS[i].equalsIgnoreCase(data.format())) {
                    formatIndex = i;
                    break;
                }
            }
        }
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        populateWidgets();
    }

    private void populateWidgets() {
        clearWidgets();

        String fmtLabel = switch (FORMATS[formatIndex]) {
            case "VDI" -> "Format: VDI (VirtualBox)";
            case "VMDK" -> "Format: VMDK (VMware)";
            default -> "Format: Auto (Match Backend)";
        };
        addRenderableWidget(Button.builder(Component.literal(fmtLabel), b -> {
            formatIndex = (formatIndex + 1) % FORMATS.length;
            populateWidgets();
        }).bounds(left + 16, top + 44, PANEL_W - 32, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Disk Size: " + SIZES_GB[sizeIndex] + " GB"), b -> {
            sizeIndex = (sizeIndex + 1) % SIZES_GB.length;
            populateWidgets();
        }).bounds(left + 16, top + 74, PANEL_W - 32, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Apply"), b -> {
            PacketDistributor.sendToServer(new UpdateHeldItemPayload(
                    hand == InteractionHand.MAIN_HAND,
                    "DISK",
                    FORMATS[formatIndex],
                    SIZES_GB[sizeIndex]
            ));
            onClose();
        }).bounds(left + 16, top + PANEL_H - 30, 110, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(left + PANEL_W - 126, top + PANEL_H - 30, 110, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        McvmUiTheme.drawPanel(g, font, left, top, PANEL_W, PANEL_H, "Virtual Hard Drive", FORMATS[formatIndex]);
        g.drawString(font, "Choose platform disk type & capacity:", left + 16, top + 31, McvmUiTheme.TEXT_MUTED, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
