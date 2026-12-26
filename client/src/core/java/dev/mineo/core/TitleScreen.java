package dev.mineo.core;

/** The Mineo main menu over a wallpaper. */
public final class TitleScreen {
    /** Button ids returned by {@link #button}. */
    public static final int SINGLE = 0, MULTI = 1, MODS = 2, QUIT = 3, OPTIONS = 4, HUD = 5, PACKS = 6;

    private static int[][] layout(int w, int h) {
        int top = h / 2 - 22;
        return new int[][] {
            {w / 2 - 85, top, 170, 22}, {w / 2 - 85, top + 27, 170, 22},
            {w / 2 - 85, top + 54, 92, 22}, {w / 2 + 12, top + 54, 73, 22},
            {10, 10, 22, 22}, {36, 10, 22, 22}, {62, 10, 22, 22},
        };
    }

    public static void draw(Canvas c, int w, int h, int mx, int my, String player, boolean offline) {
        // Cover the screen with the 16:9 wallpaper, cropping instead of stretching.
        int iw = 1280, ih = 720;
        int cw = Math.min(iw, ih * w / h), ch = Math.min(ih, iw * h / w);
        c.image("title", (iw - cw) / 2, (ih - ch) / 2, cw, ch, 0, 0, w, h, 0xFFFFFFFF);
        c.rect(0, 0, w, h, 0x800B0716);
        int hover = button(w, h, mx, my);
        int[][] b = layout(w, h);
        int top = h / 2 - 22;
        Ui.logo(c, w / 2 - 19, top - 68, 38);
        Ui.center(c, "MINEO CLIENT", w / 2, top - 24, 14, Ui.TEXT, true);
        String[] labels = {"Singleplayer", "Multiplayer", "Mineo Mods", "Quit"};
        for (int i = 0; i < 4; i++) {
            int fill = hover == i ? 0xE08B5CF6 : i == MODS ? 0xC0183D33 : 0xB4140F1E;
            Ui.round(c, b[i][0] - 1, b[i][1] - 1, b[i][2] + 2, b[i][3] + 2, 12, 0x28FFFFFF);
            Ui.round(c, b[i][0], b[i][1], b[i][2], b[i][3], 11, fill);
            Ui.center(c, labels[i], b[i][0] + b[i][2] / 2, b[i][1] + 6, 8, 0xFFFFFFFF, false);
        }
        String[] icons = {"gear", "sliders", "image"};
        for (int i = 4; i < 7; i++) {
            Ui.round(c, b[i][0], b[i][1], 22, 22, 7, hover == i ? 0xE08B5CF6 : 0xB4140F1E);
            Ui.icon(c, icons[i - 4], b[i][0] + 5, b[i][1] + 5, 12, 0xFFFFFFFF);
        }
        int chip = Math.max(Ui.width(player, 8, true), 50) + 44;
        Ui.round(c, w - chip - 10, 10, chip, 26, 9, 0xB4140F1E);
        Ui.round(c, w - chip - 6, 14, 18, 18, 6, Ui.ACCENT);
        Ui.center(c, player.isEmpty() ? "?" : player.substring(0, 1).toUpperCase(java.util.Locale.ROOT), w - chip + 3, 17, 9, 0xFFFFFFFF, true);
        Ui.text(c, player, w - chip + 18, 13, 8, Ui.TEXT, true);
        Ui.circle(c, w - chip + 18, 27, 4, offline ? Ui.SWATCHES[5] : Ui.GREEN);
        Ui.text(c, offline ? "Offline" : "Microsoft", w - chip + 25, 24, 6, Ui.MUTED);
        Ui.text(c, "Mineo Client 1.2", 10, h - 14, 7, Ui.TEXT);
        String legal = "Not affiliated with Mojang Studios";
        Ui.text(c, legal, w - 10 - Ui.width(legal, 6, false), h - 13, 6, Ui.MUTED);
    }

    /** Id of the button under the mouse, or -1. */
    public static int button(int w, int h, int mx, int my) {
        int[][] b = layout(w, h);
        for (int i = 0; i < b.length; i++) {
            if (mx >= b[i][0] && mx < b[i][0] + b[i][2] && my >= b[i][1] && my < b[i][1] + b[i][3]) return i;
        }
        return -1;
    }
}
