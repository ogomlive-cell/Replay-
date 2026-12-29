package dev.farrecording.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Pixel-accurate drawing helpers for the Far Recording dark purple & neon border GUI
 * using Minecraft 26.2's GuiGraphicsExtractor rendering pipeline.
 */
public final class NeonDrawHelper {
    // Exact palette matched to the Far Recording visual reference
    public static final int PANEL_BG = 0xEE120A1E;
    public static final int HEADER_BG = 0xF5150B24;
    public static final int ROW_BG = 0xDD1A102B;
    public static final int ROW_BG_HOVER = 0xEE24153B;
    public static final int ABOUT_BG = 0xEE130921;
    public static final int INPUT_BG = 0xFF0A0513;

    public static final int BORDER_OUTER = 0xFF9333EA;
    public static final int BORDER_OUTER_GLOW = 0x44A855F7;
    public static final int BORDER_SUBTLE = 0xAA5B21B6;
    public static final int BORDER_BRIGHT = 0xFFC084FC;

    public static final int TITLE_PURPLE = 0xFFC993FF;
    public static final int ACCENT_PURPLE = 0xFFA855F7;
    public static final int ACCENT_VIOLET = 0xFF7C3AED;
    public static final int TEXT_WHITE = 0xFFF8F6FC;
    public static final int TEXT_MUTED = 0xFFB8A9CE;

    private NeonDrawHelper() {}

    /**
     * Draws a crisp rounded-look rectangle with 1px chamfered corners and neon border glow.
     */
    public static void drawNeonBox(
            GuiGraphicsExtractor g,
            int x, int y, int w, int h,
            int bgColor, int borderColor, int glowColor
    ) {
        if (glowColor != 0) {
            g.fill(x - 1, y + 1, x + w + 1, y + h - 1, glowColor);
            g.fill(x + 1, y - 1, x + w - 1, y + h + 1, glowColor);
        }
        // Main fill with subtle 2px chamfered corners
        g.fill(x + 2, y, x + w - 2, y + h, bgColor);
        g.fill(x, y + 2, x + w, y + h - 2, bgColor);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bgColor);

        // Border strokes
        g.fill(x + 2, y, x + w - 2, y + 1, borderColor);             // Top
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, borderColor);     // Bottom
        g.fill(x, y + 2, x + 1, y + h - 2, borderColor);             // Left
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, borderColor);     // Right
        g.fill(x + 1, y + 1, x + 2, y + 2, borderColor);             // Corner TL
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, borderColor);     // Corner TR
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, borderColor);     // Corner BL
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, borderColor); // Corner BR
    }

    public static void drawSolidToggle(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean on) {
        if (on) {
            drawNeonBox(g, x, y, w, h, ACCENT_VIOLET, BORDER_BRIGHT, BORDER_OUTER_GLOW);
            // Bright thumb on right
            int tw = h - 4;
            g.fill(x + w - tw - 2, y + 2, x + w - 2, y + h - 2, TEXT_WHITE);
        } else {
            drawNeonBox(g, x, y, w, h, INPUT_BG, BORDER_SUBTLE, 0);
            // Bright thumb on left
            int tw = h - 4;
            g.fill(x + 2, y + 2, x + 2 + tw, y + h - 2, TEXT_WHITE);
        }
    }

    public static void drawPlayTriangle(GuiGraphicsExtractor g, int cx, int cy, int size, int color) {
        for (int i = 0; i < size; i++) {
            int span = Math.max(1, ((size - i) * 2));
            g.fill(cx - size / 2 + i, cy - span / 2, cx - size / 2 + i + 1, cy + span / 2, color);
        }
    }

    public static void drawArrowLeft(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx + 1, cy - 3, cx + 2, cy + 4, color);
        g.fill(cx, cy - 2, cx + 1, cy + 3, color);
        g.fill(cx - 1, cy - 1, cx, cy + 2, color);
        g.fill(cx - 2, cy, cx - 1, cy + 1, color);
    }

    public static void drawArrowRight(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 2, cy - 3, cx - 1, cy + 4, color);
        g.fill(cx - 1, cy - 2, cx, cy + 3, color);
        g.fill(cx, cy - 1, cx + 1, cy + 2, color);
        g.fill(cx + 1, cy, cx + 2, cy + 1, color);
    }

    public static void drawGearIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 4, cy - 4, cx + 4, cy + 4, color);
        g.fill(cx - 6, cy - 1, cx + 6, cy + 1, color);
        g.fill(cx - 1, cy - 6, cx + 1, cy + 6, color);
        g.fill(cx - 2, cy - 2, cx + 2, cy + 2, ROW_BG);
    }

    public static void drawCubeIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 5, cy - 3, cx + 5, cy + 5, color);
        g.fill(cx - 4, cy - 5, cx + 4, cy - 2, BORDER_BRIGHT);
        g.fill(cx, cy - 2, cx + 5, cy + 5, ACCENT_VIOLET);
    }

    public static void drawLaptopIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 5, cy - 4, cx + 5, cy + 2, color);
        g.fill(cx - 4, cy - 3, cx + 4, cy + 1, ROW_BG);
        g.fill(cx - 6, cy + 2, cx + 6, cy + 4, color);
    }

    public static void drawCylinderIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 5, cy - 5, cx + 5, cy - 2, BORDER_BRIGHT);
        g.fill(cx - 5, cy - 1, cx + 5, cy + 1, color);
        g.fill(cx - 5, cy + 2, cx + 5, cy + 5, ACCENT_VIOLET);
    }

    public static void drawFolderIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 6, cy - 4, cx - 1, cy - 2, color);
        g.fill(cx - 6, cy - 2, cx + 6, cy + 4, color);
    }

    public static void drawTrashIcon(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 5, cy - 4, cx + 5, cy - 3, color);
        g.fill(cx - 2, cy - 6, cx + 2, cy - 4, color);
        g.fill(cx - 4, cy - 2, cx + 4, cy + 5, color);
        g.fill(cx - 2, cy - 1, cx - 1, cy + 3, ROW_BG);
        g.fill(cx + 1, cy - 1, cx + 2, cy + 3, ROW_BG);
    }

    public static void drawCheckmark(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x, y + 3, x + 2, y + 5, color);
        g.fill(x + 2, y + 4, x + 4, y + 6, color);
        g.fill(x + 4, y + 2, x + 6, y + 4, color);
        g.fill(x + 6, y, x + 8, y + 2, color);
    }
}
