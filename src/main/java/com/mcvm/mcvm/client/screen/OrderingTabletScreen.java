package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.McvmConfig;
import com.mcvm.mcvm.network.OrderItemPayload;
import com.mcvm.mcvm.shop.ShopCatalog;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class OrderingTabletScreen extends Screen {
    private static final int PANEL_W = 340;
    private static final int PANEL_H = 220;
    private static final int[] DISK_SIZES_GB = {10, 20, 40, 64, 120, 250};

    private ShopCatalog.Category activeCategory = ShopCatalog.Category.HARDWARE;
    private int selectedDiskSizeIndex = 1; // 20 GB default
    private int left;
    private int top;

    public OrderingTabletScreen() {
        super(Component.translatable("screen.mcvm.ordering_tablet"));
    }

    @Override
    protected void init() {
        this.left = (this.width - PANEL_W) / 2;
        this.top = (this.height - PANEL_H) / 2;
        populateWidgets();
    }

    private void populateWidgets() {
        clearWidgets();

        // Category tabs across the top
        ShopCatalog.Category[] categories = ShopCatalog.Category.values();
        int tabW = (PANEL_W - 24) / categories.length;
        for (int i = 0; i < categories.length; i++) {
            ShopCatalog.Category cat = categories[i];
            boolean selected = cat == activeCategory;
            String label = selected ? "[ " + cat.getLabel() + " ]" : cat.getLabel();
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                activeCategory = cat;
                populateWidgets();
            }).bounds(left + 12 + i * tabW, top + 28, tabW - 4, 20).build());
        }

        // Shop rows
        List<ShopCatalog.Entry> entries = ShopCatalog.byCategory(activeCategory);
        boolean free = (minecraft != null && minecraft.player != null && minecraft.player.isCreative())
                || McvmConfig.CLIENT.freeOrderingInSurvival.get();

        int rowY = top + 56;
        int rowH = 22;
        for (ShopCatalog.Entry entry : entries) {
            if (rowY + rowH > top + PANEL_H - 28) {
                break;
            }
            if (entry.id().equals("hard_drive")) {
                int diskGb = DISK_SIZES_GB[selectedDiskSizeIndex];
                addRenderableWidget(Button.builder(Component.literal(diskGb + " GB"), b -> {
                    selectedDiskSizeIndex = (selectedDiskSizeIndex + 1) % DISK_SIZES_GB.length;
                    populateWidgets();
                }).bounds(left + PANEL_W - 114, rowY + 1, 46, 18).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Order"), b ->
                    PacketDistributor.sendToServer(new OrderItemPayload(
                            entry.id(),
                            McvmConfig.CLIENT.freeOrderingInSurvival.get(),
                            DISK_SIZES_GB[selectedDiskSizeIndex]
                    ))
            ).bounds(left + PANEL_W - 64, rowY + 1, 52, 18).build());
            rowY += rowH;
        }

        addRenderableWidget(Button.builder(Component.literal("Setup"), b -> {
            if (minecraft != null) {
                minecraft.setScreen(new OobeScreen(this));
            }
        }).bounds(left + 12, top + PANEL_H - 24, 52, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Settings"), b -> {
            if (minecraft != null) {
                minecraft.setScreen(new ModSettingsScreen(this));
            }
        }).bounds(left + 68, top + PANEL_H - 24, 62, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(left + PANEL_W - 64, top + PANEL_H - 24, 52, 18).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);

        boolean isFree = (minecraft != null && minecraft.player != null && minecraft.player.isCreative())
                || McvmConfig.CLIENT.freeOrderingInSurvival.get();
        McvmUiTheme.drawPanel(g, font, left, top, PANEL_W, PANEL_H,
                "MCVM Hardware Store", isFree ? "Free Mode" : "Survival");

        // Entries
        List<ShopCatalog.Entry> entries = ShopCatalog.byCategory(activeCategory);
        int rowY = top + 56;
        int rowH = 22;
        for (ShopCatalog.Entry entry : entries) {
            if (rowY + rowH > top + PANEL_H - 28) {
                break;
            }
            McvmUiTheme.drawCard(g, left + 12, rowY, PANEL_W - 82, 20);
            ItemStack icon = new ItemStack(entry.item().get());
            g.renderItem(icon, left + 14, rowY + 2);
            g.drawString(font, icon.getHoverName(), left + 34, rowY + 2, McvmUiTheme.TEXT_PRIMARY, false);
            g.drawString(font, entry.description(), left + 34, rowY + 11, McvmUiTheme.TEXT_MUTED, false);

            if (!isFree) {
                String costStr = entry.costCount() + "x " + entry.costItem().getDescription().getString();
                int costRight = entry.id().equals("hard_drive") ? left + PANEL_W - 118 : left + PANEL_W - 74;
                g.drawString(font, costStr, costRight - font.width(costStr), rowY + 6, 0xFFFFD166, false);
            }
            rowY += rowH;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
