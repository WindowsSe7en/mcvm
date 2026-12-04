package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.block.ProjectorBlockEntity;
import com.mcvm.mcvm.network.ProjectorConfigPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Locale;

public class ProjectorConfigScreen extends Screen {
    private static final int PANEL_W = 300;
    private static final int PANEL_H = 216;

    private final ProjectorBlockEntity projector;
    private float projW;
    private float projH;
    private float distance;
    private float yOffset;
    private int left;
    private int top;

    public ProjectorConfigScreen(ProjectorBlockEntity projector) {
        super(Component.translatable("screen.mcvm.projector_config"));
        this.projector = projector;
        this.projW = projector.getProjWidth();
        this.projH = projector.getProjHeight();
        this.distance = projector.getThrowDistance();
        this.yOffset = projector.getYOffset();
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        populateWidgets();
    }

    private void populateWidgets() {
        clearWidgets();

        // Quick 16:9 presets
        addRenderableWidget(Button.builder(Component.literal("Small (3.2x1.8)"), b -> {
            projW = 3.2f; projH = 1.8f; populateWidgets();
        }).bounds(left + 14, top + 30, 88, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Med (4.8x2.7)"), b -> {
            projW = 4.8f; projH = 2.7f; populateWidgets();
        }).bounds(left + 106, top + 30, 88, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Cinema (8.0x4.5)"), b -> {
            projW = 8.0f; projH = 4.5f; populateWidgets();
        }).bounds(left + 198, top + 30, 88, 18).build());

        // Width +/-
        addRenderableWidget(Button.builder(Component.literal("-"), b -> { projW = clamp(projW - 0.4f, 1.5f, 12f); populateWidgets(); })
                .bounds(left + 170, top + 58, 24, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> { projW = clamp(projW + 0.4f, 1.5f, 12f); populateWidgets(); })
                .bounds(left + 262, top + 58, 24, 18).build());

        // Height +/-
        addRenderableWidget(Button.builder(Component.literal("-"), b -> { projH = clamp(projH - 0.25f, 1.0f, 7f); populateWidgets(); })
                .bounds(left + 170, top + 82, 24, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> { projH = clamp(projH + 0.25f, 1.0f, 7f); populateWidgets(); })
                .bounds(left + 262, top + 82, 24, 18).build());

        // Distance +/-
        addRenderableWidget(Button.builder(Component.literal("-"), b -> { distance = clamp(distance - 0.5f, 1.0f, 10f); populateWidgets(); })
                .bounds(left + 170, top + 106, 24, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> { distance = clamp(distance + 0.5f, 1.0f, 10f); populateWidgets(); })
                .bounds(left + 262, top + 106, 24, 18).build());

        // Y Offset +/-
        addRenderableWidget(Button.builder(Component.literal("-"), b -> { yOffset = clamp(yOffset - 0.25f, -3.0f, 4f); populateWidgets(); })
                .bounds(left + 170, top + 130, 24, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> { yOffset = clamp(yOffset + 0.25f, -3.0f, 4f); populateWidgets(); })
                .bounds(left + 262, top + 130, 24, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Apply"), b -> {
            projector.setProjectionSettings(projW, projH, distance, yOffset);
            PacketDistributor.sendToServer(new ProjectorConfigPayload(projector.getBlockPos(), projW, projH, distance, yOffset));
            onClose();
        }).bounds(left + 14, top + PANEL_H - 28, 120, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(left + PANEL_W - 94, top + PANEL_H - 28, 80, 20).build());
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        McvmUiTheme.drawPanel(g, font, left, top, PANEL_W, PANEL_H, "Projector Screen Settings", "16:9");

        g.drawString(font, "Screen Width (blocks)", left + 14, top + 63, 0xFFB0BCD0, false);
        g.drawCenteredString(font, String.format(Locale.ROOT, "%.1f", projW), left + 228, top + 63, 0xFFFFFFFF);

        g.drawString(font, "Screen Height (blocks)", left + 14, top + 87, 0xFFB0BCD0, false);
        g.drawCenteredString(font, String.format(Locale.ROOT, "%.2f", projH), left + 228, top + 87, 0xFFFFFFFF);

        g.drawString(font, "Throw Distance", left + 14, top + 111, 0xFFB0BCD0, false);
        g.drawCenteredString(font, String.format(Locale.ROOT, "%.1f", distance), left + 228, top + 111, 0xFFFFFFFF);

        g.drawString(font, "Vertical Offset", left + 14, top + 135, 0xFFB0BCD0, false);
        g.drawCenteredString(font, String.format(Locale.ROOT, "%+.2f", yOffset), left + 228, top + 135, 0xFFFFFFFF);

        g.drawString(font, "Tip: Right-click Projector to open VM; Shift+Right-click to resize.",
                left + 14, top + 162, 0xFF88CCFF, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
