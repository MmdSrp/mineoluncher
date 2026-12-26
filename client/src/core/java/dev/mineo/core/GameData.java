package dev.mineo.core;

import java.util.ArrayList;
import java.util.List;

/** A per-frame snapshot of what the HUD shows. Filled by the game adapter. */
public final class GameData {
    public int fps, ping, leftCps, rightCps;
    public double x, y, z;
    public float yaw;
    public String clock = "";
    public boolean forward, back, left, right, jump, attack, use, sprinting, sneaking;
    /** Remaining durability percent per armor slot, -1 when the slot is empty. */
    public final int[] armor = {-1, -1, -1, -1};
    public final List<Potion> potions = new ArrayList<Potion>();

    public static final class Potion {
        public final String name, time;
        public final float left;
        public Potion(String name, String time, float left) { this.name = name; this.time = time; this.left = left; }
    }
    public int iron, gold, diamond, emerald;
    public int blocks, heldBlocks, arrows, combo, memoryUsed, memoryMax;
    public double speed;
    public long day, sessionSeconds;
    public String server = "Singleplayer";
    public float health = 20, pitch, fall;
    public int food = 20, light = 15, players = 1;
    public String biome = "Plains", gameTime = "12:00", held = "Hand";

    public static GameData sample() {
        GameData d = new GameData();
        d.fps = 240; d.ping = 38; d.leftCps = 7; d.rightCps = 2; d.x = 112.4; d.y = 71; d.z = -38.9; d.yaw = 90;
        d.clock = "21:04"; d.forward = true; d.attack = true; d.sprinting = true;
        d.armor[0] = 92; d.armor[1] = 80; d.armor[2] = 64; d.armor[3] = 41;
        d.potions.add(new Potion("Speed II", "1:13", 0.8f));
        d.potions.add(new Potion("Strength", "0:24", 0.3f));
        d.blocks = 128; d.heldBlocks = 64; d.arrows = 16; d.combo = 3; d.memoryUsed = 512; d.memoryMax = 2048;
        d.speed = 5.6; d.day = 4; d.sessionSeconds = 754; d.server = "mc.example.net";
        d.health = 17.5f; d.food = 18; d.pitch = 12; d.biome = "Forest"; d.light = 14; d.players = 16; d.gameTime = "18:30"; d.fall = 0; d.held = "Wool";
        d.iron = 48; d.gold = 12; d.diamond = 4; d.emerald = 2;
        return d;
    }
}
