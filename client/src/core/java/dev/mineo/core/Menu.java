package dev.mineo.core;

import java.util.ArrayList;
import java.util.List;

/** The in-game settings menu: layout, drawing and input. */
public final class Menu {
    public static final int W = 360, H = 224;
    private static final int SIDE = 92, ROW = 20, VISIBLE = 8;

    private final Config config;
    private String category = "HUD";
    private int scroll, x, y;
    private Option dragging;
    public boolean wantsEditor;

    public Menu(Config config) { this.config = config; }

    public String category() { return category; }

    public void open(String name) { category = name; scroll = 0; }

    private List<Option> rows() {
        List<Option> out = new ArrayList<Option>();
        for (Option o : Config.OPTIONS) if (o.category.equals(category)) out.add(o);
        return out;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public void draw(Canvas c, int screenW, int screenH, int mx, int my) {
        x = (screenW - W) / 2;
        y = (screenH - H) / 2;
        Theme.block(c, x, y, W, H, Theme.PANEL);
        Theme.logo(c, x + 8, y + 7, 10);
        c.text("MINEO", x + 34, y + 9, Theme.TEXT);
        c.text(config.profile() + " profile", x + 34, y + 20, Theme.MUTED);
        c.rect(x + 1, y + 34, W - 2, 1, Theme.GREEN);
        c.rect(x + W / 3, y + 34, W / 3, 1, Theme.BLUE);
        c.rect(x + W * 2 / 3, y + 34, W / 3 - 1, 1, Theme.PURPLE);
        for (int i = 0; i < Config.CATEGORIES.length; i++) {
            int by = y + 41 + i * 22;
            boolean active = category.equals(Config.CATEGORIES[i]);
            boolean hover = in(mx, my, x + 6, by, SIDE - 10, 19);
            Theme.block(c, x + 6, by, SIDE - 10, 19, active ? 0xFF2F6B34 : hover ? Theme.ROW_HOVER : Theme.ROW);
            c.text(Config.CATEGORIES[i], x + 12, by + 5, active ? 0xFFFFFFFF : Theme.MUTED);
        }
        Theme.block(c, x + 6, y + H - 27, SIDE - 10, 21, 0xFF2F67C4);
        Theme.centered(c, "Edit HUD", x + 6 + (SIDE - 10) / 2, y + H - 20, 0xFFFFFFFF);
        if (category.equals("Profiles")) drawProfiles(c, mx, my);
        else drawRows(c, mx, my);
        if (category.equals("Crosshair")) {
            int px = x + W - 46, py = y + 17;
            c.rect(px - 30, y + 3, 60, 29, 0xFF5B7E9E);
            if (config.get("cross.style") == 0) Theme.centered(c, "Vanilla", px, py - 4, 0xFFFFFFFF);
            else {
                c.push(px, py, 0.7f);
                Hud.crosshair(c, config, 0, 0);
                c.pop();
            }
        }
    }

    private void drawRows(Canvas c, int mx, int my) {
        List<Option> rows = rows();
        int left = x + SIDE + 2, width = W - SIDE - 12;
        for (int i = 0; i < Math.min(VISIBLE, rows.size() - scroll); i++) {
            Option o = rows.get(i + scroll);
            int ry = y + 41 + i * ROW;
            c.rect(left, ry, width, ROW - 2, in(mx, my, left, ry, width, ROW - 2) ? Theme.ROW_HOVER : Theme.ROW);
            c.text(o.label, left + 6, ry + 5, Theme.TEXT);
            int cx = left + width - 70;
            int v = config.get(o.key);
            if (o.type == Option.Type.BOOL) {
                Theme.block(c, cx + 34, ry + 2, 30, 14, v != 0 ? 0xFF3C8C3F : 0xFF4A5064);
                Theme.block(c, cx + (v != 0 ? 50 : 34), ry + 2, 14, 14, 0xFFC9CEDC);
            } else if (o.type == Option.Type.INT) {
                c.rect(cx, ry + 8, 64, 3, 0xFF000000);
                int fill = 60 * (v - o.min) / (o.max - o.min);
                c.rect(cx, ry + 8, fill, 3, Theme.GREEN);
                Theme.block(c, cx + fill, ry + 3, 4, 13, 0xFFC9CEDC);
                String s = String.valueOf(v);
                c.text(s, cx - c.textWidth(s) - 6, ry + 5, Theme.MUTED);
            } else if (o.type == Option.Type.CHOICE) {
                Theme.block(c, cx, ry + 1, 64, 16, 0xFF4A5064);
                Theme.centered(c, o.choices[v], cx + 32, ry + 5, 0xFFFFFFFF);
            } else {
                Theme.block(c, cx + 34, ry + 2, 30, 14, Theme.SWATCHES[v]);
            }
        }
        if (rows.size() > VISIBLE) {
            int track = VISIBLE * ROW - 2;
            int thumb = track * VISIBLE / rows.size();
            c.rect(x + W - 7, y + 41, 3, track, 0xFF000000);
            c.rect(x + W - 7, y + 41 + (track - thumb) * scroll / (rows.size() - VISIBLE), 3, thumb, Theme.PURPLE);
        }
    }

    private void drawProfiles(Canvas c, int mx, int my) {
        int left = x + SIDE + 2, width = W - SIDE - 12;
        for (int i = 0; i < Config.PROFILES.length; i++) {
            int ry = y + 41 + i * 34;
            boolean active = config.profile().equals(Config.PROFILES[i]);
            Theme.block(c, left, ry, width, 30, active ? 0xFF2F6B34 : in(mx, my, left, ry, width, 30) ? Theme.ROW_HOVER : Theme.ROW);
            c.text(Config.PROFILES[i], left + 8, ry + 6, 0xFFFFFFFF);
            c.text(active ? "Active. Changes save here." : "Click to switch", left + 8, ry + 17, Theme.MUTED);
        }
        Theme.block(c, left, y + H - 40, width, 18, 0xFFA83C3C);
        Theme.centered(c, "Reset this profile", left + width / 2, y + H - 35, 0xFFFFFFFF);
    }

    /** button: 0 = left, 1 = right (steps choices backwards). */
    public void click(int mx, int my, int button) {
        for (int i = 0; i < Config.CATEGORIES.length; i++) {
            if (in(mx, my, x + 6, y + 41 + i * 22, SIDE - 10, 19)) { open(Config.CATEGORIES[i]); return; }
        }
        if (in(mx, my, x + 6, y + H - 27, SIDE - 10, 21)) { wantsEditor = true; return; }
        int left = x + SIDE + 2, width = W - SIDE - 12;
        if (category.equals("Profiles")) {
            for (int i = 0; i < Config.PROFILES.length; i++) {
                if (in(mx, my, left, y + 41 + i * 34, width, 30)) config.switchTo(Config.PROFILES[i]);
            }
            if (in(mx, my, left, y + H - 40, width, 18)) config.reset();
            return;
        }
        List<Option> rows = rows();
        for (int i = 0; i < Math.min(VISIBLE, rows.size() - scroll); i++) {
            if (!in(mx, my, left, y + 41 + i * ROW, width, ROW - 2)) continue;
            Option o = rows.get(i + scroll);
            if (o.type == Option.Type.BOOL) config.set(o.key, 1 - config.get(o.key));
            else if (o.type == Option.Type.INT) {
                if (mx >= left + width - 74) { dragging = o; drag(mx); }
            } else {
                int n = o.max + 1;
                config.set(o.key, Math.floorMod(config.get(o.key) + (button == 1 ? -1 : 1), n));
            }
        }
    }

    public void drag(int mx) {
        if (dragging == null) return;
        int cx = x + SIDE + 2 + W - SIDE - 12 - 70;
        int v = dragging.min + Math.round((mx - cx) / 60f * (dragging.max - dragging.min));
        v = dragging.clamp(v);
        if (v != config.get(dragging.key)) config.set(dragging.key, v);
    }

    public void release() { dragging = null; }

    public void scroll(int steps) {
        scroll = Math.max(0, Math.min(scroll + steps, Math.max(0, rows().size() - VISIBLE)));
    }
}
