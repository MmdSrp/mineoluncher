package dev.mineo.core;

/** Drag HUD elements around the screen. */
public final class HudEditor {
    private final Config config;
    private final Hud hud;
    private String held;
    private int grabX, grabY;

    public HudEditor(Config config, Hud hud) { this.config = config; this.hud = hud; }

    public void draw(Canvas c, GameData d, int w, int h) {
        hud.draw(c, d, w, h);
        for (String[] e : Config.HUD) {
            if (!config.on("hud." + e[0])) continue;
            int[] b = hud.bounds(e[0], d, w, h);
            int color = e[0].equals(held) ? Ui.ACCENT2 : 0x70FFFFFF;
            c.rect(b[0], b[1], b[2], 1, color);
            c.rect(b[0], b[1] + b[3] - 1, b[2], 1, color);
            c.rect(b[0], b[1], 1, b[3], color);
            c.rect(b[0] + b[2] - 1, b[1], 1, b[3], color);
        }
        String hint = "Drag to move  \u00b7  Esc to go back";
        int tw = Ui.width(hint, 8, false) + 20;
        Ui.round(c, (w - tw) / 2, h / 2 + 24, tw, 18, 9, Ui.PANEL);
        Ui.center(c, hint, w / 2, h / 2 + 28, 8, Ui.TEXT, false);
    }

    public void click(GameData d, int w, int h, int mx, int my) {
        for (String[] e : Config.HUD) {
            if (!config.on("hud." + e[0])) continue;
            int[] b = hud.bounds(e[0], d, w, h);
            if (mx >= b[0] && my >= b[1] && mx < b[0] + b[2] && my < b[1] + b[3]) {
                held = e[0];
                grabX = mx - b[0];
                grabY = my - b[1];
            }
        }
    }

    public void drag(GameData d, int w, int h, int mx, int my) {
        if (held == null) return;
        int[] b = hud.bounds(held, d, w, h);
        config.set("hud." + held + ".x", Math.round((mx - grabX) * 1000f / Math.max(1, w - b[2])));
        config.set("hud." + held + ".y", Math.round((my - grabY) * 1000f / Math.max(1, h - b[3])));
    }

    public void release() { held = null; }
}
