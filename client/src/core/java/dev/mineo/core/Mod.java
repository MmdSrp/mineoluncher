package dev.mineo.core;

import java.util.ArrayList;
import java.util.List;

/** One entry in the mod menu: an optional on/off switch plus its settings. */
public final class Mod {
    public final String category, name, description, toggle;
    public final String[] settings;

    private Mod(String category, String name, String description, String toggle, String... settings) {
        this.category = category; this.name = name; this.description = description;
        this.toggle = toggle; this.settings = settings;
    }

    public static final String[] CATEGORIES = {"All mods", "HUD", "Visuals", "Movement", "Performance", "Profiles"};
    public static final List<Mod> ALL = new ArrayList<Mod>();

    private static void add(String cat, String name, String desc, String toggle, String... settings) {
        ALL.add(new Mod(cat, name, desc, toggle, settings));
    }

    static {
        add("HUD", "HUD style", "Look of every HUD element.", null, "hud.scale", "hud.opacity", "hud.color", "hud.rounded", "hud.rainbow", "hud.border");
        add("HUD", "FPS counter", "Frames per second.", "hud.fps");
        add("HUD", "CPS counter", "Your clicks per second.", "hud.cps", "cps.right");
        add("HUD", "Keystrokes", "Keys and mouse buttons you press.", "hud.keys", "keys.mouse", "keys.space", "hud.pressed");
        add("HUD", "Ping", "Latency to the server.", "hud.ping", "ping.bars");
        add("HUD", "Coordinates", "Where you are.", "hud.coords", "coords.facing");
        add("HUD", "Direction", "Compass heading.", "hud.direction");
        add("HUD", "Armor status", "Durability of worn armor.", "hud.armor");
        add("HUD", "Potion timers", "Active effects and time left.", "hud.potions", "potion.bar");
        add("HUD", "Resources", "Iron, gold, diamonds, emeralds.", "hud.resources");
        add("HUD", "Block count", "Blocks in your inventory.", "hud.blocks");
        add("HUD", "Arrow count", "Arrows you carry.", "hud.arrows");
        add("HUD", "Combo counter", "Your consecutive hits.", "hud.combo");
        add("HUD", "Sprint status", "Sprinting, sneaking or walking.", "hud.sprint");
        add("HUD", "Clock", "Local time.", "hud.clock");
        add("HUD", "Playtime", "Time since you started.", "hud.session");
        add("HUD", "Speed", "Blocks per second.", "hud.speed");
        add("HUD", "Server address", "The server you joined.", "hud.server");
        add("HUD", "World day", "In-game day number.", "hud.day");
        add("HUD", "Memory", "Java memory in use.", "hud.memory");
        add("HUD", "Health", "Your health in hearts' worth of points.", "hud.health");
        add("HUD", "Food", "Hunger level.", "hud.food");
        add("HUD", "Pitch", "How far up or down you look.", "hud.pitch");
        add("HUD", "Biome", "The biome you stand in.", "hud.biome");
        add("HUD", "Light level", "Light where you stand.", "hud.light");
        add("HUD", "Players online", "Players in the tab list.", "hud.players");
        add("HUD", "In-game time", "The world's clock.", "hud.gametime");
        add("HUD", "Fall distance", "How far you have fallen.", "hud.fall");
        add("HUD", "Held item", "Name of the item in hand.", "hud.held");
        add("Visuals", "Crosshair", "Shape, size and color.", null, "cross.style", "cross.size", "cross.gap", "cross.thick", "cross.color", "cross.outline", "cross.dot", "cross.target", "cross.blocks");
        add("Visuals", "Block outline", "Color the block you aim at.", "vis.outline", "vis.outlineColor");
        add("Visuals", "Fullbright", "See clearly in the dark.", "vis.fullbright");
        add("Visuals", "Low fire", "Hide the fire overlay.", "vis.lowfire");
        add("Visuals", "Hit particles", "Extra sparks on your hits.", null, "vis.hitparticles");
        add("Visuals", "Low health alert", "Red edges at three hearts.", "vis.lowHealth");
        add("Visuals", "World", "Time of day and rain, only for you.", null, "vis.time", "vis.clearWeather");
        add("Visuals", "Halo", "A cosmetic only you can see.", "vis.halo");
        add("Visuals", "Capes", "Capes from the Mineo store.", "vis.capes");
        add("Visuals", "Chat timestamps", "Time before each message.", "vis.chatTime");
        add("Visuals", "Interface", "Menu blur, animation and GUI scale.", null, "vis.blur", "vis.menuAnim", "vis.guiScale");
        add("Movement", "Toggle sprint", "Press sprint once to keep running.", "move.sprint");
        add("Movement", "Toggle sneak", "Press sneak once to stay sneaking.", "move.sneak");
        add("Movement", "Steady FOV", "No FOV changes while sprinting.", "move.staticFov");
        add("Movement", "Zoom", "Hold C to zoom in.", null, "move.zoom");
        add("Performance", "Video", "Frame rate and graphics.", null, "perf.fps", "perf.chunks", "perf.particles", "perf.fancy", "perf.clouds", "perf.vbo", "perf.vsync", "vis.bobbing");
    }
}
