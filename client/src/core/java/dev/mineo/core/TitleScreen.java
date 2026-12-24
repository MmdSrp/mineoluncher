package dev.mineo.core;

/** The Mineo main menu: animated night sky, floating islands and block buttons. */
public final class TitleScreen {
    public static final String[] BUTTONS = {"Singleplayer", "Multiplayer", "Options", "Mineo Settings", "Quit Game"};

    private static int top(int h) { return h / 2 - 34; }

    public static void draw(Canvas c, int w, int h, int mx, int my, long time) {
        int[] sky = {0xFF100D2A, 0xFF17134A, 0xFF231F60, 0xFF2D2F70, 0xFF2A4678, 0xFF236078, 0xFF1D6F74};
        for (int i = 0; i < sky.length; i++) c.rect(0, h * i / sky.length, w, h / sky.length + 2, sky[i]);
        for (int i = 0; i < 90; i++) {
            int sx = (i * 97 + 13) % w, sy = (i * 53 + 7) % (h * 2 / 3);
            boolean bright = (time / 500 + i) % 7 == 0;
            c.rect(sx, sy, 1, 1, bright ? 0xFFFFFFFF : 0xFF7D82C4);
        }
        int bob = (int) Math.round(Math.sin(time / 900.0) * 3);
        island(c, 6, h - 62 + bob, 10);
        island(c, w - 110, h - 82 - bob, 13);
        island(c, w / 2 + 92, 42 + bob, 5);
        Theme.logo(c, w / 2 - 14, top(h) - 70 - 4, 14);
        c.push(w / 2, top(h) - 36, 2.5f);
        Theme.centered(c, "MINEO", 0, 0, Theme.TEXT);
        c.pop();
        Theme.centered(c, "1.8.9 PvP client", w / 2, top(h) - 12, 0xFFB9B4F0);
        for (int i = 0; i < BUTTONS.length; i++) {
            int by = top(h) + i * 23;
            boolean hover = button(w, h, mx, my) == i;
            Theme.block(c, w / 2 - 90, by, 180, 20, hover ? 0xFF3C8C3F : i == 3 ? 0xFF5B3A94 : 0xFF555C70);
            Theme.centered(c, BUTTONS[i], w / 2, by + 6, 0xFFFFFFFF);
        }
    }

    private static void island(Canvas c, int x, int y, int blocks) {
        for (int row = 0; row < 4; row++) {
            for (int i = row; i < blocks - row; i++) {
                int bx = x + i * 8, by = y + row * 8;
                c.rect(bx, by, 8, 8, row < 2 ? 0xFF7A5232 : 0xFF666C7A);
                c.rect(bx + (i * 3 + row) % 6, by + (i * 5 + row * 3) % 6, 2, 2, row < 2 ? 0xFF966A42 : 0xFF80879A);
                c.rect(bx, by + 7, 8, 1, 0x40000000);
                if (row == 0) c.rect(bx, by, 8, 3, 0xFF57B84C);
            }
        }
    }

    /** Index of the button under the mouse, or -1. */
    public static int button(int w, int h, int mx, int my) {
        for (int i = 0; i < BUTTONS.length; i++) {
            int by = top(h) + i * 23;
            if (mx >= w / 2 - 90 && mx < w / 2 + 90 && my >= by && my < by + 20) return i;
        }
        return -1;
    }
}
