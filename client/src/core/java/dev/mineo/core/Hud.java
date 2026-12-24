package dev.mineo.core;

/** Lays out and draws HUD elements. Positions are fractions of free space, so nothing leaves the screen. */
public final class Hud {
    private final Config config;

    public Hud(Config config) { this.config = config; }

    /** Unscaled size of an element. */
    int[] size(Canvas c, String id, GameData d) {
        if (id.equals("keys")) return new int[] {62, 82};
        if (id.equals("armor")) return new int[] {48, 74};
        if (id.equals("potions")) return new int[] {90, Math.max(1, d.potions.size()) * 12 + 2};
        if (id.equals("resources")) return new int[] {66, 46};
        return new int[] {c.textWidth(line(id, d)) + 8, 13};
    }

    private static String line(String id, GameData d) {
        if (id.equals("fps")) return d.fps + " FPS";
        if (id.equals("cps")) return d.leftCps + " | " + d.rightCps + " CPS";
        if (id.equals("ping")) return d.ping + " ms";
        if (id.equals("coords")) return String.format(java.util.Locale.ROOT, "X %.0f  Y %.0f  Z %.0f", Math.floor(d.x), Math.floor(d.y), Math.floor(d.z));
        if (id.equals("direction")) return facing(d.yaw);
        if (id.equals("clock")) return d.clock;
        if (id.equals("sprint")) return d.sneaking ? "[Sneaking]" : d.sprinting ? "[Sprinting]" : "[Walking]";
        return "";
    }

    public static String facing(float yaw) {
        String[] names = {"South +Z", "South West", "West -X", "North West", "North -Z", "North East", "East +X", "South East"};
        return names[Math.floorMod(Math.round(yaw / 45f), 8)];
    }

    /** Screen rectangle {x, y, w, h} of an element after scaling. */
    public int[] bounds(Canvas c, String id, GameData d, int screenW, int screenH) {
        float s = config.get("hud.scale") / 100f;
        int[] size = size(c, id, d);
        int w = Math.round(size[0] * s), h = Math.round(size[1] * s);
        int x = Math.max(0, screenW - w) * config.get("hud." + id + ".x") / 1000;
        int y = Math.max(0, screenH - h) * config.get("hud." + id + ".y") / 1000;
        return new int[] {x, y, w, h};
    }

    public void draw(Canvas c, GameData d, int screenW, int screenH) {
        for (String[] h : Config.HUD) {
            String id = h[0];
            if (!config.on("hud." + id)) continue;
            int[] b = bounds(c, id, d, screenW, screenH);
            c.push(b[0], b[1], config.get("hud.scale") / 100f);
            element(c, id, d);
            c.pop();
        }
    }

    private int backdrop() { return (config.get("hud.opacity") * 255 / 100) << 24; }

    private void element(Canvas c, String id, GameData d) {
        int color = config.color("hud.color");
        int[] size = size(c, id, d);
        if (id.equals("keys")) {
            key(c, "W", 21, 0, 20, 20, d.forward);
            key(c, "A", 0, 21, 20, 20, d.left);
            key(c, "S", 21, 21, 20, 20, d.back);
            key(c, "D", 42, 21, 20, 20, d.right);
            key(c, "LMB " + d.leftCps, 0, 42, 31, 20, d.attack);
            key(c, "RMB " + d.rightCps, 31, 42, 31, 20, d.use);
            key(c, "SPACE", 0, 63, 62, 19, d.jump);
            return;
        }
        c.rect(0, 0, size[0], size[1], backdrop());
        if (id.equals("armor")) {
            for (int i = 0; i < 4; i++) {
                if (d.armor[i] < 0) continue;
                c.armor(i, 1, 2 + i * 18);
                c.text(d.armor[i] + "%", 20, 6 + i * 18, d.armor[i] < 25 ? Theme.SWATCHES[4] : color);
            }
        } else if (id.equals("potions")) {
            for (int i = 0; i < d.potions.size(); i++) c.text(d.potions.get(i), 4, 3 + i * 12, color);
        } else if (id.equals("resources")) {
            c.text("Iron      " + d.iron, 4, 3, 0xFFE8E8E8);
            c.text("Gold      " + d.gold, 4, 14, Theme.SWATCHES[5]);
            c.text("Diamond  " + d.diamond, 4, 25, Theme.SWATCHES[6]);
            c.text("Emerald  " + d.emerald, 4, 36, 0xFF55FF55);
        } else {
            c.text(line(id, d), 4, 3, color);
        }
    }

    private void key(Canvas c, String label, int x, int y, int w, int h, boolean down) {
        c.rect(x, y, w, h, down ? (config.color("hud.pressed") & 0x00FFFFFF) | 0xD0000000 : backdrop());
        Theme.centered(c, label, x + w / 2, y + h / 2 - 4, down ? 0xFFFFFFFF : config.color("hud.color"));
    }

    public static void crosshair(Canvas c, Config cfg, int cx, int cy) {
        int style = cfg.get("cross.style");
        int size = cfg.get("cross.size"), gap = cfg.get("cross.gap"), t = cfg.get("cross.thick");
        int color = cfg.color("cross.color");
        int left = cx - t / 2, top = cy - t / 2;
        if (style == 2) {
            part(c, cfg, cx - size / 2, cy - size / 2, size, size, color);
        } else if (style == 3) {
            int r = size + gap;
            part(c, cfg, cx - r, cy - r, r * 2, t, color);
            part(c, cfg, cx - r, cy + r - t, r * 2, t, color);
            part(c, cfg, cx - r, cy - r + t, t, r * 2 - t * 2, color);
            part(c, cfg, cx + r - t, cy - r + t, t, r * 2 - t * 2, color);
        } else if (style == 4) {
            int r = size + gap;
            for (int a = 0; a < 360; a += 10) {
                part(c, cfg, cx + (int) Math.round(Math.cos(Math.toRadians(a)) * r), cy + (int) Math.round(Math.sin(Math.toRadians(a)) * r), t, t, color);
            }
        } else {
            part(c, cfg, left, top - gap - size, t, size, color);
            part(c, cfg, left, top + t + gap, t, size, color);
            part(c, cfg, left - gap - size, top, size, t, color);
            part(c, cfg, left + t + gap, top, size, t, color);
        }
    }

    private static void part(Canvas c, Config cfg, int x, int y, int w, int h, int color) {
        if (cfg.on("cross.outline")) c.rect(x - 1, y - 1, w + 2, h + 2, 0x90000000);
        c.rect(x, y, w, h, color);
    }
}
