package dev.mineo.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** All settings, grouped into named profiles. Every change is written to disk at once. */
public final class Config {
    public static final String[] PROFILES = {"BedWars", "PvP", "Performance"};

    /** HUD elements: id, label, default x and y in permille of the free screen space. */
    public static final String[][] HUD = {
        {"fps", "FPS counter", "5", "8"}, {"cps", "CPS counter", "5", "75"}, {"ping", "Ping", "5", "190"},
        {"coords", "Coordinates", "5", "265"}, {"direction", "Direction", "500", "8"}, {"clock", "Clock", "995", "8"},
        {"keys", "Keystrokes", "995", "720"}, {"armor", "Armor status", "5", "850"},
        {"potions", "Potion timers", "995", "200"}, {"resources", "Resources", "5", "400"},
        {"sprint", "Sprint status", "5", "990"},
        {"memory", "Memory usage", "500", "60"}, {"speed", "Speed", "500", "110"},
        {"server", "Server address", "995", "60"}, {"day", "World day", "995", "110"},
        {"session", "Session time", "995", "990"}, {"blocks", "Block count", "500", "660"},
        {"arrows", "Arrow count", "500", "720"}, {"combo", "Combo counter", "500", "330"},
        {"health", "Health", "250", "990"}, {"food", "Food", "300", "940"}, {"pitch", "Pitch", "500", "160"},
        {"biome", "Biome", "995", "160"}, {"light", "Light level", "995", "210"}, {"players", "Players online", "995", "260"},
        {"gametime", "In-game time", "995", "310"}, {"fall", "Fall distance", "500", "210"}, {"held", "Held item", "500", "880"},
    };

    public static final List<Option> OPTIONS = new ArrayList<Option>();
    static {
        for (String[] h : HUD) {
            boolean on = "fps cps ping keys armor potions sprint".contains(h[0]);
            OPTIONS.add(Option.bool("HUD", "hud." + h[0], h[1], on));
        }
        for (String[] extra : new String[][] {{"cps.right", "Right button"}, {"keys.mouse", "Mouse buttons"}, {"keys.space", "Space bar"},
                {"ping.bars", "Signal bars"}, {"coords.facing", "Show facing"}, {"potion.bar", "Time bar"}}) {
            OPTIONS.add(Option.bool("HUD", extra[0], extra[1], true));
        }
        OPTIONS.add(Option.number("HUD", "hud.scale", "Size %", 50, 200, 100));
        OPTIONS.add(Option.number("HUD", "hud.opacity", "Backdrop", 0, 100, 55));
        OPTIONS.add(Option.color("HUD", "hud.color", "Text color", 0));
        OPTIONS.add(Option.color("HUD", "hud.pressed", "Pressed color", 3));
        OPTIONS.add(Option.bool("HUD", "hud.rounded", "Rounded corners", true));
        OPTIONS.add(Option.bool("HUD", "hud.rainbow", "Rainbow text", false));
        OPTIONS.add(Option.bool("HUD", "hud.border", "Thin border", false));
        OPTIONS.add(Option.choice("Crosshair", "cross.style", "Style", 0, "Vanilla", "Cross", "Dot", "Square", "Circle"));
        OPTIONS.add(Option.number("Crosshair", "cross.size", "Size", 1, 12, 5));
        OPTIONS.add(Option.number("Crosshair", "cross.gap", "Gap", 0, 8, 2));
        OPTIONS.add(Option.number("Crosshair", "cross.thick", "Thickness", 1, 4, 1));
        OPTIONS.add(Option.color("Crosshair", "cross.color", "Color", 0));
        OPTIONS.add(Option.bool("Crosshair", "cross.outline", "Dark outline", true));
        OPTIONS.add(Option.bool("Crosshair", "cross.dot", "Center dot", false));
        OPTIONS.add(Option.bool("Crosshair", "cross.target", "Red on target", true));
        OPTIONS.add(Option.bool("Crosshair", "cross.blocks", "Held block count", true));
        OPTIONS.add(Option.bool("Visuals", "vis.fullbright", "Fullbright", false));
        OPTIONS.add(Option.bool("Visuals", "vis.lowfire", "Hide fire overlay", false));
        OPTIONS.add(Option.bool("Visuals", "vis.outline", "Block outline", true));
        OPTIONS.add(Option.color("Visuals", "vis.outlineColor", "Outline color", 6));
        OPTIONS.add(Option.number("Visuals", "vis.hitparticles", "Hit particles", 0, 3, 0));
        OPTIONS.add(Option.bool("Visuals", "vis.halo", "Halo (only you)", false));
        OPTIONS.add(Option.bool("Visuals", "vis.capes", "Mineo capes", true));
        OPTIONS.add(Option.bool("Visuals", "vis.bobbing", "View bobbing", false));
        OPTIONS.add(Option.bool("Visuals", "vis.menuAnim", "Menu animations", true));
        OPTIONS.add(Option.bool("Visuals", "vis.blur", "Menu blur", true));
        OPTIONS.add(Option.choice("Visuals", "vis.time", "World time", 0, "Server", "Day", "Sunset", "Night"));
        OPTIONS.add(Option.bool("Visuals", "vis.clearWeather", "Hide rain", false));
        OPTIONS.add(Option.bool("Visuals", "vis.lowHealth", "Low health alert", true));
        OPTIONS.add(Option.bool("Visuals", "vis.chatTime", "Chat timestamps", false));
        OPTIONS.add(Option.choice("Visuals", "vis.guiScale", "GUI scale", 0, "Auto", "Small", "Normal", "Large"));
        OPTIONS.add(Option.bool("Movement", "move.sprint", "Toggle sprint", true));
        OPTIONS.add(Option.bool("Movement", "move.sneak", "Toggle sneak", false));
        OPTIONS.add(Option.bool("Movement", "move.staticFov", "Steady FOV", true));
        OPTIONS.add(Option.number("Movement", "move.zoom", "Zoom FOV (C)", 10, 60, 30));
        OPTIONS.add(Option.number("Performance", "perf.fps", "FPS limit", 30, 260, 260));
        OPTIONS.add(Option.number("Performance", "perf.chunks", "Render distance", 2, 16, 8));
        OPTIONS.add(Option.choice("Performance", "perf.particles", "Particles", 0, "All", "Decreased", "Minimal"));
        OPTIONS.add(Option.bool("Performance", "perf.fancy", "Fancy graphics", false));
        OPTIONS.add(Option.bool("Performance", "perf.clouds", "Clouds", true));
        OPTIONS.add(Option.bool("Performance", "perf.vbo", "Use VBOs", true));
        OPTIONS.add(Option.bool("Performance", "perf.vsync", "VSync (adds lag)", false));
    }

    private final File dir;
    private final Map<String, Integer> values = new LinkedHashMap<String, Integer>();
    private String profile = PROFILES[0];
    private int revision;

    public Config(File dir) {
        this.dir = dir;
        dir.mkdirs();
        String wanted = PROFILES[0];
        try {
            wanted = new String(Files.readAllBytes(new File(dir, "active.txt").toPath()), StandardCharsets.UTF_8).trim();
        } catch (IOException ignored) { }
        load(wanted);
    }

    public String profile() { return profile; }
    /** Bumps on every change so the game adapter knows when to re-apply. */
    public int revision() { return revision; }

    public static Option option(String key) {
        for (Option o : OPTIONS) if (o.key.equals(key)) return o;
        throw new IllegalArgumentException(key);
    }

    private static Map<String, Integer> defaults(String profile) {
        Map<String, Integer> d = new LinkedHashMap<String, Integer>();
        for (Option o : OPTIONS) d.put(o.key, o.def);
        for (String[] h : HUD) {
            d.put("hud." + h[0] + ".x", Integer.parseInt(h[2]));
            d.put("hud." + h[0] + ".y", Integer.parseInt(h[3]));
        }
        if (profile.equals("BedWars")) {
            d.put("hud.resources", 1);
            d.put("hud.coords", 1);
        } else if (profile.equals("PvP")) {
            d.put("hud.armor", 0);
            d.put("cross.style", 2);
            d.put("cross.size", 2);
        } else {
            for (String id : new String[] {"ping", "keys", "armor", "potions"}) d.put("hud." + id, 0);
            d.put("perf.particles", 2);
            d.put("perf.clouds", 0);
            d.put("perf.chunks", 6);
        }
        return d;
    }

    private File file() { return new File(dir, profile + ".properties"); }

    public void load(String name) {
        profile = Arrays.asList(PROFILES).contains(name) ? name : PROFILES[0];
        values.clear();
        values.putAll(defaults(profile));
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(file())) {
            p.load(in);
        } catch (IOException | IllegalArgumentException ignored) { }
        for (String key : p.stringPropertyNames()) {
            if (!values.containsKey(key)) continue;
            try { put(key, Integer.parseInt(p.getProperty(key).trim())); } catch (NumberFormatException ignored) { }
        }
        revision++;
    }

    public void switchTo(String name) {
        load(name);
        write(new File(dir, "active.txt"), profile + "\n");
    }

    public int get(String key) { return values.get(key); }
    public boolean on(String key) { return get(key) != 0; }
    public int color(String key) { return Ui.SWATCHES[get(key)]; }

    private void put(String key, int v) {
        if (key.startsWith("hud.") && (key.endsWith(".x") || key.endsWith(".y"))) v = Math.max(0, Math.min(1000, v));
        else v = option(key).clamp(v);
        values.put(key, v);
    }

    public void set(String key, int v) {
        put(key, v);
        revision++;
        save();
    }

    public void reset() {
        file().delete();
        load(profile);
    }

    public void save() {
        StringBuilder out = new StringBuilder("# Mineo profile: " + profile + "\n");
        for (Map.Entry<String, Integer> e : values.entrySet()) out.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        write(file(), out.toString());
    }

    private void write(File target, String content) {
        try {
            File tmp = new File(dir, target.getName() + ".tmp");
            Files.write(tmp.toPath(), content.getBytes(StandardCharsets.UTF_8));
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[Mineo] Could not save " + target + ": " + e.getMessage());
        }
    }
}
