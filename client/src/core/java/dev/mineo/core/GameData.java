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
    public final List<String> potions = new ArrayList<String>();
    public int iron, gold, diamond, emerald;

    public static GameData sample() {
        GameData d = new GameData();
        d.fps = 240; d.ping = 38; d.leftCps = 7; d.rightCps = 2; d.x = 112.4; d.y = 71; d.z = -38.9; d.yaw = 90;
        d.clock = "21:04"; d.forward = true; d.attack = true; d.sprinting = true;
        d.armor[0] = 92; d.armor[1] = 80; d.armor[2] = 64; d.armor[3] = 41;
        d.potions.add("Speed II 0:42");
        d.iron = 48; d.gold = 12; d.diamond = 4; d.emerald = 2;
        return d;
    }
}
