package dev.mineo.core;

import java.util.Locale;

/** Lays out and draws HUD elements. Positions are fractions of free space, so nothing leaves the screen. */
public final class Hud {
    private final Config config;

    public Hud(Config config) { this.config = config; }

    /** Unscaled size of an element. */
    int[] size(String id, GameData d) {
        if (id.equals("keys")) return new int[] {62, 41 + (config.on("keys.mouse") ? 21 : 0) + (config.on("keys.space") ? 11 : 0)};
        if (id.equals("cps")) return new int[] {config.on("cps.right") ? 46 : 28, 24};
        if (id.equals("armor")) return new int[] {50, 74};
        if (id.equals("potions")) return new int[] {92, Math.max(1, d.potions.size()) * 22 - 2};
        if (id.equals("resources")) return new int[] {66, 48};
        int w = Ui.width(value(id, d), 8, true) + 12;
        String unit = unit(id);
        if (!unit.isEmpty()) w += Ui.width(unit, 6, false) + 3;
        if (id.equals("ping") && config.on("ping.bars")) w += 14;
        return new int[] {w, 14};
    }

    private static String unit(String id) {
        if (id.equals("fps")) return "fps";
        if (id.equals("ping")) return "ms";
        if (id.equals("speed")) return "b/s";
        if (id.equals("blocks")) return "blocks";
        if (id.equals("arrows")) return "arrows";
        if (id.equals("combo")) return "combo";
        if (id.equals("memory")) return "MB";
        if (id.equals("health")) return "hp";
        if (id.equals("food")) return "food";
        if (id.equals("pitch")) return "deg";
        if (id.equals("light")) return "light";
        if (id.equals("players")) return "online";
        if (id.equals("fall")) return "blocks";
        return "";
    }

    /** Names from the game may hold symbols the atlas lacks; keep plain ASCII and a sane length. */
    private static String plain(String s) {
        String t = s == null ? "" : s.replaceAll("[^\\x20-\\x7E]", "").trim();
        return t.length() > 22 ? t.substring(0, 22) : t;
    }

    private String value(String id, GameData d) {
        if (id.equals("health")) return String.format(Locale.ROOT, "%.1f", d.health);
        if (id.equals("food")) return String.valueOf(d.food);
        if (id.equals("pitch")) return String.format(Locale.ROOT, "%.0f", d.pitch);
        if (id.equals("biome")) return plain(d.biome);
        if (id.equals("light")) return String.valueOf(d.light);
        if (id.equals("players")) return String.valueOf(d.players);
        if (id.equals("gametime")) return plain(d.gameTime);
        if (id.equals("fall")) return String.format(Locale.ROOT, "%.1f", d.fall);
        if (id.equals("held")) return plain(d.held);
        if (id.equals("fps")) return String.valueOf(d.fps);
        if (id.equals("ping")) return String.valueOf(d.ping);
        if (id.equals("speed")) return String.format(Locale.ROOT, "%.1f", d.speed);
        if (id.equals("blocks")) return String.valueOf(d.blocks);
        if (id.equals("arrows")) return String.valueOf(d.arrows);
        if (id.equals("combo")) return String.valueOf(d.combo);
        if (id.equals("memory")) return d.memoryUsed + " / " + d.memoryMax;
        if (id.equals("coords")) {
            String at = String.format(Locale.ROOT, "%.0f, %.0f, %.0f", Math.floor(d.x), Math.floor(d.y), Math.floor(d.z));
            return config.on("coords.facing") ? at + "  \u00b7  " + shortFacing(d.yaw) : at;
        }
        if (id.equals("direction")) return facing(d.yaw);
        if (id.equals("clock")) return d.clock;
        if (id.equals("sprint")) return d.sneaking ? "Sneaking" : d.sprinting ? "Sprinting" : "Walking";
        if (id.equals("server")) return plain(d.server);
        if (id.equals("day")) return "Day " + d.day;
        if (id.equals("session")) return String.format(Locale.ROOT, "%d:%02d:%02d", d.sessionSeconds / 3600, d.sessionSeconds / 60 % 60, d.sessionSeconds % 60);
        return "";
    }

    private static int octant(float yaw) { return Math.floorMod(Math.round(yaw / 45f), 8); }

    public static String facing(float yaw) {
        return new String[] {"South +Z", "South West", "West -X", "North West", "North -Z", "North East", "East +X", "South East"}[octant(yaw)];
    }

    static String shortFacing(float yaw) { return new String[] {"S", "SW", "W", "NW", "N", "NE", "E", "SE"}[octant(yaw)]; }

    /** Screen rectangle {x, y, w, h} of an element after scaling. */
    public int[] bounds(String id, GameData d, int screenW, int screenH) {
        float s = config.get("hud.scale") / 100f;
        int[] size = size(id, d);
        int w = Math.round(size[0] * s), h = Math.round(size[1] * s);
        int x = Math.max(0, screenW - w) * config.get("hud." + id + ".x") / 1000;
        int y = Math.max(0, screenH - h) * config.get("hud." + id + ".y") / 1000;
        return new int[] {x, y, w, h};
    }

    public void draw(Canvas c, GameData d, int screenW, int screenH) {
        for (String[] h : Config.HUD) {
            String id = h[0];
            if (!config.on("hud." + id)) continue;
            int[] b = bounds(id, d, screenW, screenH);
            c.push(b[0], b[1], config.get("hud.scale") / 100f);
            element(c, id, d);
            c.pop();
        }
    }

    private int backdrop() { return (config.get("hud.opacity") * 255 / 100) << 24 | 0x14101C; }

    private void panel(Canvas c, int x, int y, int w, int h, int color) {
        if (config.on("hud.border")) Ui.round(c, x - 1, y - 1, w + 2, h + 2, config.on("hud.rounded") ? 5 : 0, 0x70FFFFFF);
        Ui.round(c, x, y, w, h, config.on("hud.rounded") ? 4 : 0, color);
    }

    private int textColor() {
        if (!config.on("hud.rainbow")) return config.color("hud.color");
        return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000f, 0.55f, 1f);
    }

    private void element(Canvas c, String id, GameData d) {
        int color = textColor();
        int[] size = size(id, d);
        if (id.equals("keys")) {
            key(c, "W", 21, 0, 20, 20, d.forward);
            key(c, "A", 0, 21, 20, 20, d.left);
            key(c, "S", 21, 21, 20, 20, d.back);
            key(c, "D", 42, 21, 20, 20, d.right);
            int y = 42;
            if (config.on("keys.mouse")) {
                key(c, "LMB", 0, y, 30, 20, d.attack);
                key(c, "RMB", 32, y, 30, 20, d.use);
                y += 21;
            }
            if (config.on("keys.space")) {
                key(c, "", 0, y, 62, 10, d.jump);
                Ui.round(c, 19, y + 4, 24, 2, 1, color);
            }
            return;
        }
        if (id.equals("potions")) {
            for (int i = 0; i < d.potions.size(); i++) {
                GameData.Potion p = d.potions.get(i);
                int y = i * 22;
                panel(c, 0, y, 92, 20, backdrop());
                Ui.text(c, Ui.fit(p.name, 7, 62), 6, y + 3, 7, color, true);
                Ui.text(c, p.time, 86 - Ui.width(p.time, 7, false), y + 3, 7, Ui.MUTED);
                if (config.on("potion.bar")) {
                    Ui.round(c, 6, y + 15, 80, 2, 1, 0x30FFFFFF);
                    Ui.round(c, 6, y + 15, Math.max(2, Math.round(80 * p.left)), 2, 1, p.left < 0.25f ? Ui.SWATCHES[4] : Ui.GREEN);
                }
            }
            return;
        }
        panel(c, 0, 0, size[0], size[1], backdrop());
        if (id.equals("cps")) {
            count(c, d.leftCps, "left", config.on("cps.right") ? 12 : 14, color);
            if (config.on("cps.right")) {
                c.rect(23, 4, 1, 16, 0x30FFFFFF);
                count(c, d.rightCps, "right", 35, color);
            }
        } else if (id.equals("armor")) {
            for (int i = 0; i < 4; i++) {
                if (d.armor[i] < 0) continue;
                c.armor(i, 2, 2 + i * 18);
                Ui.text(c, d.armor[i] + "%", 22, 6 + i * 18, 7, d.armor[i] < 25 ? Ui.SWATCHES[4] : color, true);
            }
        } else if (id.equals("resources")) {
            String[] names = {"Iron", "Gold", "Diamond", "Emerald"};
            int[] counts = {d.iron, d.gold, d.diamond, d.emerald};
            int[] colors = {0xFFD9DCE6, Ui.SWATCHES[5], Ui.SWATCHES[6], Ui.GREEN};
            for (int i = 0; i < 4; i++) {
                int y = 4 + i * 11;
                Ui.circle(c, 5, y + 2, 4, colors[i]);
                Ui.text(c, names[i], 13, y, 7, color);
                Ui.text(c, String.valueOf(counts[i]), 61 - Ui.width(String.valueOf(counts[i]), 7, true), y, 7, colors[i], true);
            }
        } else {
            int x = 6;
            if (id.equals("ping") && config.on("ping.bars")) {
                int bars = d.ping < 60 ? 4 : d.ping < 120 ? 3 : d.ping < 220 ? 2 : 1;
                int tint = bars >= 3 ? Ui.GREEN : bars == 2 ? Ui.SWATCHES[5] : Ui.SWATCHES[4];
                for (int i = 0; i < 4; i++) c.rect(6 + i * 3, 9 - i * 2, 2, 2 + i * 2, i < bars ? tint : 0x40FFFFFF);
                x = 20;
            }
            String v = value(id, d);
            Ui.text(c, v, x, 2, 8, color, true);
            if (!unit(id).isEmpty()) Ui.text(c, unit(id), x + Ui.width(v, 8, true) + 3, 4, 6, Ui.MUTED);
        }
    }

    private static void count(Canvas c, int value, String label, int cx, int color) {
        Ui.center(c, String.valueOf(value), cx, 2, 10, color, true);
        Ui.center(c, label, cx, 14, 6, Ui.MUTED, false);
    }

    private void key(Canvas c, String label, int x, int y, int w, int h, boolean down) {
        panel(c, x, y, w, h, down ? (config.color("hud.pressed") & 0x00FFFFFF) | 0xE0000000 : backdrop());
        if (!label.isEmpty()) Ui.center(c, label, x + w / 2, y + h / 2 - 5, 8, down ? 0xFFFFFFFF : textColor(), true);
    }

    public static void crosshair(Canvas c, Config cfg, int cx, int cy) { crosshair(c, cfg, cx, cy, cfg.color("cross.color")); }

    /** Crosshair plus the extras that depend on the game state. */
    public static void crosshair(Canvas c, Config cfg, int cx, int cy, boolean onTarget, int heldBlocks) {
        crosshair(c, cfg, cx, cy, onTarget && cfg.on("cross.target") ? Ui.SWATCHES[4] : cfg.color("cross.color"));
        if (cfg.on("cross.blocks") && heldBlocks > 0) {
            Ui.center(c, String.valueOf(heldBlocks), cx, cy + 12, 8, heldBlocks < 16 ? Ui.SWATCHES[4] : 0xFFFFFFFF, true);
        }
    }

    private static void crosshair(Canvas c, Config cfg, int cx, int cy, int color) {
        int style = cfg.get("cross.style");
        int size = cfg.get("cross.size"), gap = cfg.get("cross.gap"), t = cfg.get("cross.thick");
        int left = cx - t / 2, top = cy - t / 2;
        if (cfg.on("cross.dot") && style != 2) part(c, cfg, left, top, t, t, color);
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

    /** Red edges when health is at three hearts or less. */
    public static void lowHealth(Canvas c, int w, int h) {
        for (int i = 0; i < 6; i++) {
            int color = (60 - i * 10) << 24 | 0xFF2030;
            c.rect(i * 4, i * 4, w - i * 8, 4, color);
            c.rect(i * 4, h - 4 - i * 4, w - i * 8, 4, color);
            c.rect(i * 4, i * 4 + 4, 4, h - i * 8 - 8, color);
            c.rect(w - 4 - i * 4, i * 4 + 4, 4, h - i * 8 - 8, color);
        }
    }
}
