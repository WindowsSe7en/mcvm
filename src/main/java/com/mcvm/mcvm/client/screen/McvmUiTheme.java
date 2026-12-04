package com.mcvm.mcvm.client.screen;

import com.mcvm.mcvm.McvmConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/**
 * Shared visual theme helpers for crisp, modern MCVM screens.
 */
public final class McvmUiTheme {
    public static final List<String> ACCENT_NAMES = List.of("CYAN", "EMERALD", "VIOLET", "AMBER", "ROSE");

    public static final int BG_DARK = 0xFF0F141E;
    public static final int CARD_BG = 0xFF171F2D;
    public static final int CARD_BORDER = 0xFF2A364B;
    public static final int HEADER_TOP = 0xFF1B2638;
    public static final int HEADER_BOTTOM = 0xFF121926;
    public static final int TEXT_PRIMARY = 0xFFF8FAFC;
    public static final int TEXT_MUTED = 0xFF94A3B8;

    public static int accent() {
        String name = McvmConfig.CLIENT.uiAccentColor.get();
        return switch (name != null ? name.toUpperCase() : "CYAN") {
            case "EMERALD" -> 0xFF10B981;
            case "VIOLET" -> 0xFF8B5CF6;
            case "AMBER" -> 0xFFF59E0B;
            case "ROSE" -> 0xFFF43F5E;
            default -> 0xFF38BDF8;
        };
    }

    public static String nextAccent(String current) {
        int idx = ACCENT_NAMES.indexOf(current != null ? current.toUpperCase() : "CYAN");
        return ACCENT_NAMES.get((idx + 1) % ACCENT_NAMES.size());
    }

    public static void drawPanel(GuiGraphics g, Font font, int x, int y, int w, int h, String title, String rightBadge) {
        int accent = accent();
        // Soft outer shadow
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0x55000000);
        // Main panel
        g.fill(x, y, x + w, y + h, BG_DARK);
        // Header gradient
        g.fillGradient(x, y, x + w, y + 26, HEADER_TOP, HEADER_BOTTOM);
        // Top 2px accent bar
        g.fill(x, y, x + w, y + 2, accent);
        // Header divider
        g.fill(x + 1, y + 26, x + w - 1, y + 27, CARD_BORDER);
        // Crisp border
        g.renderOutline(x, y, w, h, CARD_BORDER);

        g.drawString(font, title, x + 12, y + 10, TEXT_PRIMARY, false);
        if (rightBadge != null && !rightBadge.isBlank()) {
            int bw = font.width(rightBadge) + 10;
            int bx = x + w - bw - 10;
            drawBadge(g, font, bx, y + 7, rightBadge, 0xFF1E293B, accent);
        }
    }

    public static void drawCard(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, CARD_BG);
        g.renderOutline(x, y, w, h, CARD_BORDER);
    }

    public static void drawBadge(GuiGraphics g, Font font, int x, int y, String text, int bgColor, int textColor) {
        int bw = font.width(text) + 10;
        g.fill(x, y, x + bw, y + 13, bgColor);
        g.renderOutline(x, y, bw, 13, textColor);
        g.drawString(font, text, x + 5, y + 3, textColor, false);
    }

    private McvmUiTheme() {
    }
}
