package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.McvmConfig;
import com.mcvm.mcvm.client.McvmKeybinds;
import com.mcvm.mcvm.vm.VmBackendType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public class ModSettingsScreen extends Screen {
    private static final int PANEL_W = 340;
    private static final int PANEL_H = 236;
    private static final int[] FPS_OPTIONS = {10, 15, 20, 30};

    @Nullable
    private final Screen parent;
    private int left;
    private int top;
    private boolean listeningForRebind = false;

    public ModSettingsScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.mcvm.settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        populateWidgets();
    }

    private void populateWidgets() {
        clearWidgets();

        VmBackendType backend = McvmConfig.CLIENT.defaultBackend.get();
        addRenderableWidget(Button.builder(
                Component.literal("Default Hypervisor: " + backend.getDisplayName()),
                b -> {
                    McvmConfig.CLIENT.defaultBackend.set(backend.next());
                    McvmConfig.CLIENT_SPEC.save();
                    populateWidgets();
                }
        ).bounds(left + 16, top + 36, PANEL_W - 32, 20).build());

        int fps = McvmConfig.CLIENT.frameRateLimit.get();
        addRenderableWidget(Button.builder(
                Component.literal("Capture Frame Rate: " + fps + " FPS"),
                b -> {
                    int next = FPS_OPTIONS[0];
                    for (int i = 0; i < FPS_OPTIONS.length; i++) {
                        if (FPS_OPTIONS[i] == fps) {
                            next = FPS_OPTIONS[(i + 1) % FPS_OPTIONS.length];
                            break;
                        }
                    }
                    McvmConfig.CLIENT.frameRateLimit.set(next);
                    McvmConfig.CLIENT_SPEC.save();
                    populateWidgets();
                }
        ).bounds(left + 16, top + 62, PANEL_W - 32, 20).build());

        boolean free = McvmConfig.CLIENT.freeOrderingInSurvival.get();
        addRenderableWidget(Button.builder(
                Component.literal("Survival Ordering: " + (free ? "Free Mode" : "Standard Cost")),
                b -> {
                    McvmConfig.CLIENT.freeOrderingInSurvival.set(!free);
                    McvmConfig.CLIENT_SPEC.save();
                    populateWidgets();
                }
        ).bounds(left + 16, top + 88, PANEL_W - 32, 20).build());

        String accent = McvmConfig.CLIENT.uiAccentColor.get();
        addRenderableWidget(Button.builder(
                Component.literal("UI Theme Accent: " + accent),
                b -> {
                    McvmConfig.CLIENT.uiAccentColor.set(McvmUiTheme.nextAccent(accent));
                    McvmConfig.CLIENT_SPEC.save();
                    populateWidgets();
                }
        ).bounds(left + 16, top + 114, PANEL_W - 32, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal(listeningForRebind
                        ? "Press any key now..."
                        : "Unfocus Key: [" + McvmKeybinds.getUnfocusKeyDisplayName() + "]"),
                b -> {
                    listeningForRebind = true;
                    populateWidgets();
                }
        ).bounds(left + 16, top + 140, PANEL_W - 32, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Run Setup Wizard (OOBE)"), b -> {
            if (minecraft != null) {
                minecraft.setScreen(new OobeScreen(this));
            }
        }).bounds(left + 16, top + 166, PANEL_W - 32, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> {
            if (minecraft != null) {
                minecraft.setScreen(parent);
            }
        }).bounds(left + PANEL_W - 86, top + PANEL_H - 28, 70, 20).build());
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
                "MCVM Mod Settings", McvmConfig.CLIENT.uiAccentColor.get());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
