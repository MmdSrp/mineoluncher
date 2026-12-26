package dev.mineo.core;

import java.util.ArrayList;
import java.util.List;

/** The mod menu: categories and search on the left, mods in the middle, settings on the right. */
public final class Menu {
    public static final int W = 468, H = 270;
    private static final int LEFT = 104, MID = 204, ROW = 30, VISIBLE = 7, SET = 22, SETS = 8;

    /** A clickable area. Rebuilt on every draw so input always matches what is visible. */
    private static final class Hit {
        final String kind; final int index, x, y, w, h;
        Hit(String kind, int index, int x, int y, int w, int h) { this.kind = kind; this.index = index; this.x = x; this.y = y; this.w = w; this.h = h; }
    }

    private final Config config;
    private final List<Hit> hits = new ArrayList<Hit>();
    private String category = "All mods", search = "";
    private Mod selected = Mod.ALL.get(1);
    private int scroll, setScroll, x, y, dragX, dragW;
    private Option dragging;
    public boolean wantsEditor;

    public Menu(Config config) { this.config = config; }

    public String category() { return category; }
    public Mod selected() { return selected; }
    public String search() { return search; }

    public void open(String name) {
        category = name;
        scroll = 0;
        List<Mod> list = visible();
        if (!list.isEmpty()) select(list.get(0));
    }

    private void select(Mod m) { selected = m; setScroll = 0; }

    public List<Mod> visible() {
        List<Mod> out = new ArrayList<Mod>();
        String q = search.toLowerCase(java.util.Locale.ROOT);
        for (Mod m : Mod.ALL) {
            boolean inCategory = !q.isEmpty() || category.equals("All mods") || category.equals(m.category);
            if (inCategory && (m.name + " " + m.description).toLowerCase(java.util.Locale.ROOT).contains(q)) out.add(m);
        }
        return out;
    }

    /** Typing filters the list; key 14 is backspace. */
    public void type(char ch, int key) {
        if (key == 14) {
            if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
        } else if (ch >= ' ' && ch < 127 && search.length() < 16) search += ch;
        else return;
        scroll = 0;
        List<Mod> list = visible();
        if (!list.isEmpty()) select(list.get(0));
    }

    private void hit(String kind, int index, int hx, int hy, int w, int h) { hits.add(new Hit(kind, index, hx, hy, w, h)); }

    private static boolean in(int mx, int my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    public void draw(Canvas c, int screenW, int screenH, int mx, int my) {
        hits.clear();
        x = (screenW - W) / 2;
        y = (screenH - H) / 2;
        Ui.round(c, x, y, W, H, 10, Ui.PANEL);
        Ui.round(c, x + 4, y + 4, LEFT - 4, H - 8, 8, Ui.SIDE);
        drawSide(c, mx, my);
        if (category.equals("Profiles") && search.isEmpty()) drawProfiles(c, mx, my);
        else {
            drawList(c, mx, my);
            drawDetails(c, mx, my);
        }
    }

    private void drawSide(Canvas c, int mx, int my) {
        Ui.logo(c, x + 12, y + 12, 18);
        Ui.text(c, "MINEO", x + 36, y + 11, 10, Ui.TEXT, true);
        Ui.text(c, config.profile(), x + 36, y + 22, 7, Ui.MUTED);
        Ui.round(c, x + 10, y + 38, LEFT - 16, 18, 6, 0x18FFFFFF);
        Ui.icon(c, "search", x + 15, y + 43, 8, Ui.MUTED);
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        Ui.text(c, search.isEmpty() ? "Type to search" : search + (caret ? "|" : ""), x + 27, y + 42, 7, search.isEmpty() ? Ui.MUTED : Ui.TEXT);
        String[] icons = {"grid", "hud", "eye", "run", "bolt", "user"};
        for (int i = 0; i < Mod.CATEGORIES.length; i++) {
            int by = y + 62 + i * 23;
            boolean active = search.isEmpty() && category.equals(Mod.CATEGORIES[i]);
            if (active || in(mx, my, x + 10, by, LEFT - 16, 20)) Ui.round(c, x + 10, by, LEFT - 16, 20, 7, active ? 0x508B5CF6 : Ui.ROW);
            Ui.icon(c, icons[i], x + 17, by + 5, 10, active ? 0xFFFFFFFF : Ui.MUTED);
            Ui.text(c, Mod.CATEGORIES[i], x + 33, by + 5, 8, active ? 0xFFFFFFFF : Ui.MUTED, active);
            hit("category", i, x + 10, by, LEFT - 16, 20);
        }
        Ui.round(c, x + 10, y + H - 30, LEFT - 16, 20, 7, Ui.ACCENT);
        Ui.center(c, "Edit HUD", x + 10 + (LEFT - 16) / 2, y + H - 25, 8, 0xFFFFFFFF, true);
        hit("editor", 0, x + 10, y + H - 30, LEFT - 16, 20);
    }

    private void drawList(Canvas c, int mx, int my) {
        int left = x + LEFT + 6;
        Ui.text(c, search.isEmpty() ? category : "Results", left + 4, y + 12, 14, Ui.TEXT, true);
        List<Mod> list = visible();
        if (list.isEmpty()) Ui.text(c, "Nothing matches \"" + search + "\"", left + 4, y + 48, 8, Ui.MUTED);
        for (int i = 0; i < VISIBLE && i + scroll < list.size(); i++) {
            Mod m = list.get(i + scroll);
            int ry = y + 38 + i * ROW;
            boolean active = m == selected;
            if (active || in(mx, my, left, ry, MID, ROW - 2)) Ui.round(c, left, ry, MID, ROW - 2, 8, active ? Ui.HOVER : Ui.ROW);
            Ui.text(c, m.name, left + 8, ry + 4, 8, Ui.TEXT, true);
            Ui.text(c, Ui.fit(m.description, 7, MID - 44), left + 8, ry + 15, 7, Ui.MUTED);
            hit("mod", i + scroll, left, ry, MID, ROW - 2);
            if (m.toggle != null) {
                Ui.toggle(c, left + MID - 27, ry + 9, config.on(m.toggle));
                hit("toggle", i + scroll, left + MID - 30, ry + 5, 28, 19);
            }
        }
        bar(c, left + MID + 2, y + 38, VISIBLE * ROW - 2, scroll, list.size(), VISIBLE);
    }

    private static void bar(Canvas c, int bx, int by, int track, int at, int total, int shown) {
        if (total <= shown) return;
        int thumb = track * shown / total;
        Ui.round(c, bx, by + (track - thumb) * at / (total - shown), 2, thumb, 1, 0x60FFFFFF);
    }

    private void drawDetails(Canvas c, int mx, int my) {
        int left = x + LEFT + MID + 16, w = W - LEFT - MID - 22;
        c.rect(left - 5, y + 10, 1, H - 20, 0x18FFFFFF);
        Ui.text(c, selected.name, left, y + 12, 11, Ui.TEXT, true);
        Ui.text(c, Ui.fit(selected.description, 7, w), left, y + 28, 7, Ui.MUTED);
        int top = y + 42;
        if (selected.name.equals("Crosshair")) {
            Ui.round(c, left, top, w, 40, 8, 0x30FFFFFF);
            if (config.get("cross.style") == 0) Ui.center(c, "Vanilla crosshair", left + w / 2, top + 15, 7, Ui.TEXT, false);
            else Hud.crosshair(c, config, left + w / 2, top + 20);
            top += 46;
        }
        if (selected.settings.length == 0) {
            Ui.text(c, selected.toggle != null && config.on(selected.toggle) ? "Enabled" : "Disabled", left, top + 4, 8, Ui.MUTED);
            if (selected.toggle != null && selected.toggle.startsWith("hud.")) Ui.text(c, "Use Edit HUD to move it.", left, top + 18, 7, Ui.MUTED);
            return;
        }
        int shown = Math.min(SETS, (y + H - 8 - top) / SET);
        setScroll = Math.max(0, Math.min(setScroll, selected.settings.length - shown));
        for (int i = 0; i < shown && i + setScroll < selected.settings.length; i++) {
            Option o = Config.option(selected.settings[i + setScroll]);
            int ry = top + i * SET, v = config.get(o.key), right = left + w;
            c.rect(left, ry + SET - 2, w, 1, 0x10FFFFFF);
            if (o.type == Option.Type.INT) {
                Ui.text(c, o.label, left, ry + 1, 7, Ui.TEXT);
                Ui.text(c, String.valueOf(v), right - Ui.width(String.valueOf(v), 7, true), ry + 1, 7, Ui.ACCENT2, true);
                int fill = (w - 4) * (v - o.min) / (o.max - o.min);
                Ui.round(c, left, ry + 13, w, 3, 1, 0x30FFFFFF);
                Ui.round(c, left, ry + 13, fill + 2, 3, 1, Ui.ACCENT);
                Ui.circle(c, left + fill - 2, ry + 11, 7, 0xFFFFFFFF);
                hit("slider", i + setScroll, left - 3, ry, w + 6, SET);
                continue;
            }
            Ui.text(c, o.label, left, ry + 6, 7, Ui.TEXT);
            if (o.type == Option.Type.BOOL) Ui.toggle(c, right - 20, ry + 5, v != 0);
            else if (o.type == Option.Type.CHOICE) {
                int cw = Ui.width(o.choices[v], 7, true) + 14;
                Ui.round(c, right - cw, ry + 3, cw, 15, 6, 0x508B5CF6);
                Ui.center(c, o.choices[v], right - cw / 2, ry + 6, 7, 0xFFFFFFFF, true);
            } else {
                Ui.circle(c, right - 14, ry + 3, 14, 0xFFFFFFFF);
                Ui.circle(c, right - 13, ry + 4, 12, Ui.SWATCHES[v]);
            }
            hit("setting", i + setScroll, left - 3, ry, w + 6, SET);
        }
        bar(c, x + W - 4, top, shown * SET - 2, setScroll, selected.settings.length, shown);
    }

    private void drawProfiles(Canvas c, int mx, int my) {
        int left = x + LEFT + 10, w = W - LEFT - 20;
        Ui.text(c, "Profiles", left, y + 12, 14, Ui.TEXT, true);
        String[] about = {"Resources, armor and keystrokes.", "Compact HUD with a dot crosshair.", "Fewer effects, higher frame rate."};
        for (int i = 0; i < Config.PROFILES.length; i++) {
            int ry = y + 40 + i * 46;
            boolean active = config.profile().equals(Config.PROFILES[i]);
            Ui.round(c, left, ry, w, 40, 9, active ? 0x508B5CF6 : in(mx, my, left, ry, w, 40) ? Ui.HOVER : Ui.ROW);
            Ui.text(c, Config.PROFILES[i], left + 12, ry + 8, 10, Ui.TEXT, true);
            Ui.text(c, about[i], left + 12, ry + 23, 7, Ui.MUTED);
            if (active) Ui.text(c, "Active", left + w - 40, ry + 15, 8, Ui.TEXT, true);
            hit("profile", i, left, ry, w, 40);
        }
        Ui.round(c, left, y + H - 34, w, 22, 8, 0x60E0405A);
        Ui.center(c, "Reset this profile", left + w / 2, y + H - 28, 8, 0xFFFFFFFF, true);
        hit("reset", 0, left, y + H - 34, w, 22);
    }

    /** button: 0 = left, 1 = right (steps choices backwards). */
    public void click(int mx, int my, int button) {
        // Later areas are on top (a toggle sits inside its row).
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!in(mx, my, h.x, h.y, h.w, h.h)) continue;
            if (h.kind.equals("category")) { search = ""; open(Mod.CATEGORIES[h.index]); }
            else if (h.kind.equals("editor")) wantsEditor = true;
            else if (h.kind.equals("profile")) config.switchTo(Config.PROFILES[h.index]);
            else if (h.kind.equals("reset")) config.reset();
            else if (h.kind.equals("mod")) select(visible().get(h.index));
            else if (h.kind.equals("toggle")) {
                Mod m = visible().get(h.index);
                select(m);
                config.set(m.toggle, 1 - config.get(m.toggle));
            } else {
                Option o = Config.option(selected.settings[h.index]);
                if (o.type == Option.Type.INT) {
                    dragging = o;
                    dragX = h.x + 3;
                    dragW = h.w - 10;
                    drag(mx);
                } else if (o.type == Option.Type.BOOL) config.set(o.key, 1 - config.get(o.key));
                else config.set(o.key, Math.floorMod(config.get(o.key) + (button == 1 ? -1 : 1), o.max + 1));
            }
            return;
        }
    }

    /** Centre of the n-th area of a kind from the last draw, or null. Used by tests. */
    public int[] spot(String kind, int n) {
        for (Hit h : hits) if (h.kind.equals(kind) && h.index == n) return new int[] {h.x + h.w / 2, h.y + h.h / 2, h.x, h.w};
        return null;
    }

    public void drag(int mx) {
        if (dragging == null) return;
        int v = dragging.clamp(dragging.min + Math.round((mx - dragX) / (float) dragW * (dragging.max - dragging.min)));
        if (v != config.get(dragging.key)) config.set(dragging.key, v);
    }

    public void release() { dragging = null; }

    /** The wheel scrolls whichever column the mouse is over. */
    public void scroll(int steps, int mx) {
        if (mx >= x + LEFT + MID + 8) setScroll = Math.max(0, Math.min(setScroll + steps, selected.settings.length - 1));
        else scroll = Math.max(0, Math.min(scroll + steps, visible().size() - VISIBLE));
    }
}
