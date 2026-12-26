package dev.mineo.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/** Smooth text, rounded shapes and icons, all drawn from one texture atlas. */
public final class Ui {
    public static final int TEXT = 0xFFF4F2FA, MUTED = 0xFF9B96AC, ACCENT = 0xFF8B5CF6, ACCENT2 = 0xFFB06CFF;
    public static final int PANEL = 0xF215111C, SIDE = 0xFF1B1624, ROW = 0x12FFFFFF, HOVER = 0x20FFFFFF, GREEN = 0xFF34D39A;
    public static final int[] SWATCHES = {0xFFFFFFFF, 0xFF34D39A, 0xFF4F8CFF, 0xFFB06CFF, 0xFFFF5C7A, 0xFFFFD23F, 0xFF4EE6E6, 0xFFFF7EB6};

    private static final int CELL = 56, ATLAS_EM = 40;
    private static final Map<Integer, int[]> GLYPHS = new HashMap<Integer, int[]>();
    private static final Map<String, int[]> ICONS = new HashMap<String, int[]>();
    private static int[] disc;

    static {
        try (InputStream in = Ui.class.getResourceAsStream("/assets/mineo/ui/atlas.txt");
             BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) {
                String[] p = line.split(" ");
                if (p[0].equals("g")) GLYPHS.put(Integer.parseInt(p[1]) << 16 | Integer.parseInt(p[2]), new int[] {num(p[3]), num(p[4]), num(p[5])});
                else if (p[0].equals("r")) disc = new int[] {num(p[1]), num(p[2]), num(p[3])};
                else ICONS.put(p[1], new int[] {num(p[2]), num(p[3]), num(p[4])});
            }
        } catch (IOException e) {
            throw new IllegalStateException("Mineo UI atlas is missing", e);
        }
    }

    private static int num(String s) { return Integer.parseInt(s); }

    private static int[] glyph(char ch, boolean bold) {
        int[] g = GLYPHS.get((bold ? 1 << 16 : 0) | ch);
        return g != null ? g : GLYPHS.get((bold ? 1 << 16 : 0) | '?');
    }

    /** Width in canvas units of text drawn with the given em size. */
    public static int width(String s, int size, boolean bold) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) w += glyph(s.charAt(i), bold)[2];
        return (int) Math.ceil(w * size / (double) ATLAS_EM);
    }

    public static void text(Canvas c, String s, int x, int y, int size, int color, boolean bold) {
        c.push(x, y, size / (float) ATLAS_EM);
        int cursor = 0;
        for (int i = 0; i < s.length(); i++) {
            int[] g = glyph(s.charAt(i), bold);
            if (s.charAt(i) != ' ') c.image("atlas", g[0], g[1], g[2] + 4, CELL - 2, cursor - 2, -2, g[2] + 4, CELL - 2, color);
            cursor += g[2];
        }
        c.pop();
    }

    public static void text(Canvas c, String s, int x, int y, int size, int color) { text(c, s, x, y, size, color, false); }

    public static void center(Canvas c, String s, int cx, int y, int size, int color, boolean bold) {
        text(c, s, cx - width(s, size, bold) / 2, y, size, color, bold);
    }

    /** Cut a string so it fits, adding "..". */
    public static String fit(String s, int size, int max) {
        if (width(s, size, false) <= max) return s;
        while (s.length() > 1 && width(s + "..", size, false) > max) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    /** Anti-aliased rounded rectangle. Pieces never overlap, so translucency stays even. */
    public static void round(Canvas c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { c.rect(x, y, w, h, color); return; }
        int u = disc[0], v = disc[1], half = disc[2] / 2;
        c.image("atlas", u, v, half, half, x, y, r, r, color);
        c.image("atlas", u + half, v, half, half, x + w - r, y, r, r, color);
        c.image("atlas", u, v + half, half, half, x, y + h - r, r, r, color);
        c.image("atlas", u + half, v + half, half, half, x + w - r, y + h - r, r, r, color);
        c.rect(x + r, y, w - r * 2, r, color);
        c.rect(x + r, y + h - r, w - r * 2, r, color);
        c.rect(x, y + r, w, h - r * 2, color);
    }

    public static void circle(Canvas c, int x, int y, int d, int color) {
        c.image("atlas", disc[0], disc[1], disc[2], disc[2], x, y, d, d, color);
    }

    public static void icon(Canvas c, String name, int x, int y, int size, int color) {
        int[] i = ICONS.get(name);
        c.image("atlas", i[0], i[1], i[2], i[2], x, y, size, size, color);
    }

    public static void toggle(Canvas c, int x, int y, boolean on) {
        round(c, x, y, 20, 11, 5, on ? ACCENT : 0x38FFFFFF);
        circle(c, x + (on ? 10 : 1), y + 1, 9, 0xFFFFFFFF);
    }

    /** The Mineo mark. */
    public static void logo(Canvas c, int x, int y, int s) {
        round(c, x, y, s, s, s / 4, ACCENT);
        int size = s * 7 / 10;
        center(c, "M", x + s / 2, y + (s - size) / 2 - size / 10, size, 0xFFFFFFFF, true);
    }

    private Ui() {}
}
