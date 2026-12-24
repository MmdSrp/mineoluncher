import dev.mineo.core.*;
import java.io.File;
import java.nio.file.Files;

public class CoreTest {
    static int checks;

    static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("mineo").toFile();
        Files.write(new File(dir, "active.txt").toPath(), "PvP\n".getBytes("UTF-8"));
        Config cfg = new Config(dir);
        check(cfg.profile().equals("PvP"), "launcher choice is honoured");
        check(cfg.get("cross.style") == 2, "PvP defaults");

        cfg.set("cross.size", 99);
        check(cfg.get("cross.size") == 12, "values are clamped");
        check(new Config(dir).get("cross.size") == 12, "changes persist");
        cfg.switchTo("BedWars");
        check(cfg.on("hud.resources") && cfg.get("cross.size") == 5, "profiles are independent");
        check(new Config(dir).profile().equals("BedWars"), "in-game switch is remembered");
        Files.write(new File(dir, "BedWars.properties").toPath(), "hud.scale=abc\nunknown=4\nhud.color=500\n".getBytes("UTF-8"));
        cfg.load("BedWars");
        check(cfg.get("hud.scale") == 100 && cfg.color("hud.color") != 0, "damaged files are survivable");
        cfg.reset();
        check(cfg.get("hud.color") == 0, "reset");

        Preview.Java2D probe = Preview.canvas(427, 240);
        for (String profile : Config.PROFILES) {
            cfg.load(profile);
            cfg.reset();
            for (int[] screen : new int[][] {{427, 240}, {640, 360}, {960, 540}}) {
                java.util.List<int[]> used = new java.util.ArrayList<int[]>();
                for (String[] e : Config.HUD) {
                    if (!cfg.on("hud." + e[0])) continue;
                    int[] b = new Hud(cfg).bounds(probe, e[0], GameData.sample(), screen[0], screen[1]);
                    for (int[] o : used) {
                        check(b[0] >= o[0] + o[2] || o[0] >= b[0] + b[2] || b[1] >= o[1] + o[3] || o[1] >= b[1] + b[3], profile + " default overlap: " + e[0]);
                    }
                    used.add(b);
                }
            }
        }
        cfg.switchTo("BedWars");

        ClickCounter clicks = new ClickCounter();
        clicks.click(0); clicks.click(500); clicks.click(900);
        check(clicks.cps(999) == 3 && clicks.cps(1200) == 2 && clicks.cps(5000) == 0, "cps window");
        check(Hud.facing(0).startsWith("South") && Hud.facing(-90).startsWith("East") && Hud.facing(540).startsWith("North"), "compass");

        Preview.Java2D c = Preview.canvas(427, 240);
        Hud hud = new Hud(cfg);
        GameData data = GameData.sample();
        cfg.set("hud.scale", 200);
        for (String[] e : Config.HUD) {
            cfg.set("hud." + e[0] + ".x", 1000);
            cfg.set("hud." + e[0] + ".y", 1000);
            int[] b = hud.bounds(c, e[0], data, 427, 240);
            check(b[0] + b[2] <= 427 && b[1] + b[3] <= 240, e[0] + " stays on screen");
        }
        cfg.reset();

        HudEditor editor = new HudEditor(cfg, hud);
        int[] before = hud.bounds(c, "fps", data, 427, 240);
        editor.click(c, data, 427, 240, before[0] + 1, before[1] + 1);
        editor.drag(c, data, 427, 240, 200, 100);
        editor.release();
        int[] after = hud.bounds(c, "fps", data, 427, 240);
        check(Math.abs(after[0] - 199) <= 1 && Math.abs(after[1] - 99) <= 1, "dragging moves the element");

        // Menu clicks, using the same coordinates the player would.
        Menu menu = new Menu(cfg);
        menu.draw(c, 427, 240, 0, 0);
        int mx = (427 - Menu.W) / 2, my = (240 - Menu.H) / 2;
        boolean fps = cfg.on("hud.fps");
        menu.click(mx + 200, my + 45, 0);
        check(cfg.on("hud.fps") != fps, "toggle");
        menu.click(mx + 20, my + 41 + 22 + 5, 0);
        check(menu.category().equals("Crosshair"), "category tab");
        int style = cfg.get("cross.style");
        menu.click(mx + 300, my + 45, 0);
        check(cfg.get("cross.style") == (style + 1) % 5, "choice cycles");
        menu.click(mx + 300, my + 65, 0);
        menu.drag(mx + 999);
        menu.release();
        check(cfg.get("cross.size") == 12, "slider drag");
        menu.click(mx + 20, my + Menu.H - 15, 0);
        check(menu.wantsEditor, "editor button");
        menu.open("Profiles");
        menu.click(mx + 200, my + 41 + 34 + 5, 0);
        check(cfg.profile().equals("PvP"), "profile click");

        check(TitleScreen.button(427, 240, 213, 90) == 0 && TitleScreen.button(427, 240, 5, 5) == -1, "title buttons");
        System.out.println("All " + checks + " checks passed");
    }
}
