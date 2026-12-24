package dev.mineo.core;

public final class Theme {
    public static final int BG = 0xF00B0E17, PANEL = 0xFF151A29, ROW = 0xFF1C2336, ROW_HOVER = 0xFF273150;
    public static final int TEXT = 0xFFE8ECF8, MUTED = 0xFF8B93AD, GREEN = 0xFF4CAF50, BLUE = 0xFF3B82F6, PURPLE = 0xFF9B5DE5;
    public static final int[] SWATCHES = {0xFFFFFFFF, 0xFF4CAF50, 0xFF3B82F6, 0xFF9B5DE5, 0xFFFF5555, 0xFFFFD23F, 0xFF4EE6E6, 0xFF111111};

    /** A raised Minecraft-style block: black border, light top-left, dark bottom-right. */
    public static void block(Canvas c, int x, int y, int w, int h, int color) {
        c.rect(x, y, w, h, 0xFF000000);
        c.rect(x + 1, y + 1, w - 2, h - 2, color);
        c.rect(x + 1, y + 1, w - 2, 1, 0x40FFFFFF);
        c.rect(x + 1, y + 1, 1, h - 2, 0x40FFFFFF);
        c.rect(x + 1, y + h - 3, w - 2, 2, 0x60000000);
        c.rect(x + w - 2, y + 1, 1, h - 2, 0x60000000);
    }

    public static void centered(Canvas c, String s, int cx, int y, int color) {
        c.text(s, cx - c.textWidth(s) / 2, y, color);
    }

    /** The Mineo cube logo, drawn from rows of rectangles. */
    public static void logo(Canvas c, int x, int y, int s) {
        for (int i = 0; i < s / 2; i++) {
            int w = (i + 1) * 4;
            c.rect(x + s - w / 2, y + i, w, 1, 0xFF6FD66A);
            c.rect(x + s - (s * 2 - w) / 2, y + s / 2 + i, s * 2 - w, 1, 0xFF6FD66A);
        }
        for (int i = 0; i < s; i++) {
            int drop = i / 2;
            c.rect(x + i, y + s / 2 + drop + 1, 1, s, 0xFF3B82F6);
            c.rect(x + s * 2 - 1 - i, y + s / 2 + drop + 1, 1, s, 0xFF7C3FD0);
        }
    }

    private Theme() {}
}
