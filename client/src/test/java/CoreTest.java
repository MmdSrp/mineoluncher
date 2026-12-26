import dev.mineo.core.*;
import java.io.File;
import java.nio.file.Files;

public class CoreTest {
    static int checks;

    static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    static void press(Menu menu, Canvas c, String kind, int n) {
        menu.draw(c, 480, 280, 0, 0);
        int[] at = menu.spot(kind, n);
        check(at != null, "visible: " + kind + " " + n);
        menu.click(at[0], at[1], 0);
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

        ClickCounter clicks = new ClickCounter();
        clicks.click(0); clicks.click(500); clicks.click(900);
        check(clicks.cps(999) == 3 && clicks.cps(1200) == 2 && clicks.cps(5000) == 0, "cps window");
        Combo combo = new Combo();
        combo.hit(10000); combo.hit(11000);
        check(combo.get(12000) == 2 && combo.get(20000) == 0, "combo expires");
        check(Hud.facing(0).startsWith("South") && Hud.facing(-90).startsWith("East"), "compass");

        GameData data = GameData.sample();
        Hud hud = new Hud(cfg);
        for (String profile : Config.PROFILES) {
            cfg.load(profile);
            cfg.reset();
            for (int[] screen : new int[][] {{427, 240}, {640, 360}, {960, 540}}) {
                java.util.List<int[]> used = new java.util.ArrayList<int[]>();
                for (String[] e : Config.HUD) {
                    if (!cfg.on("hud." + e[0])) continue;
                    int[] b = hud.bounds(e[0], data, screen[0], screen[1]);
                    check(b[0] >= 0 && b[1] >= 0 && b[0] + b[2] <= screen[0] && b[1] + b[3] <= screen[1], e[0] + " on screen");
                    for (int[] o : used) {
                        check(b[0] >= o[0] + o[2] || o[0] >= b[0] + b[2] || b[1] >= o[1] + o[3] || o[1] >= b[1] + b[3],
                                profile + " " + screen[1] + " default overlap: " + e[0]);
                    }
                    used.add(b);
                }
            }
        }
        cfg.switchTo("BedWars");

        HudEditor editor = new HudEditor(cfg, hud);
        int[] before = hud.bounds("fps", data, 427, 240);
        editor.click(data, 427, 240, before[0] + 1, before[1] + 1);
        editor.drag(data, 427, 240, 200, 100);
        editor.release();
        int[] after = hud.bounds("fps", data, 427, 240);
        check(Math.abs(after[0] - 199) <= 1 && Math.abs(after[1] - 99) <= 1, "dragging moves the element");

        // Every option is reachable from exactly the mod list the menu shows.
        java.util.Set<String> reachable = new java.util.HashSet<String>();
        for (Mod m : Mod.ALL) {
            if (m.toggle != null) reachable.add(m.toggle);
            for (String key : m.settings) { Config.option(key); reachable.add(key); }
            check(Ui.width(m.description, 7, false) <= 180 && Ui.width(m.name, 11, true) <= 138, "text fits: " + m.name);
        }
        for (Option o : Config.OPTIONS) check(reachable.contains(o.key), "option is in the menu: " + o.key);

        Preview.Java2D c = Preview.canvas(480, 280);
        Menu menu = new Menu(cfg);
        boolean fps = cfg.on("hud.fps");
        press(menu, c, "toggle", 1);
        check(cfg.on("hud.fps") != fps, "toggle");
        press(menu, c, "category", 2);
        check(menu.category().equals("Visuals") && menu.selected().name.equals("Crosshair"), "category");
        int style = cfg.get("cross.style");
        press(menu, c, "setting", 0);
        check(cfg.get("cross.style") == (style + 1) % 5, "choice cycles");
        press(menu, c, "slider", 1);
        menu.drag(9999);
        menu.release();
        check(cfg.get("cross.size") == 12, "slider drag");
        for (char ch : "zoom".toCharArray()) menu.type(ch, 0);
        check(menu.visible().size() == 1 && menu.selected().name.equals("Zoom"), "search");
        for (int i = 0; i < 4; i++) menu.type('\b', 14);
        check(menu.search().isEmpty(), "backspace");
        press(menu, c, "editor", 0);
        check(menu.wantsEditor, "editor button");
        press(menu, c, "category", 5);
        press(menu, c, "profile", 1);
        check(cfg.profile().equals("PvP"), "profile click");

        check(TitleScreen.button(480, 270, 240, 120) == TitleScreen.SINGLE && TitleScreen.button(480, 270, 20, 20) == TitleScreen.OPTIONS
                && TitleScreen.button(480, 270, 300, 5) == -1, "title buttons");
        cosmetics();
        System.out.println("All " + checks + " checks passed");
    }

    static void cosmetics() throws Exception {
        java.io.File dir = java.nio.file.Files.createTempDirectory("capes").toFile();
        final java.io.ByteArrayOutputStream png = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(64, 32, java.awt.image.BufferedImage.TYPE_INT_ARGB), "png", png);
        com.sun.net.httpserver.HttpServer server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api.php", new com.sun.net.httpserver.HttpHandler() {
            public void handle(com.sun.net.httpserver.HttpExchange x) throws java.io.IOException {
                boolean known = x.getRequestURI().getQuery().endsWith("name=alex");
                x.sendResponseHeaders(known ? 200 : 404, known ? png.size() : -1);
                if (known) png.writeTo(x.getResponseBody());
                x.close();
            }
        });
        server.start();
        check(new dev.mineo.core.Cosmetics(dir).cape("Alex", true) == null, "no cosmetics without files");
        java.nio.file.Files.write(new java.io.File(dir, "cosmetics.properties").toPath(), ("site=http://127.0.0.1:" + server.getAddress().getPort() + "\n").getBytes("UTF-8"));
        dev.mineo.core.Cosmetics capes = new dev.mineo.core.Cosmetics(dir);
        check(capes.cape("../x", false) == null, "odd names are never requested");
        for (int i = 0; i < 100 && capes.cape("Alex", false) == null; i++) Thread.sleep(50);
        check(capes.cape("Alex", false) != null, "another player's cape is fetched");
        check(capes.cape("Nobody", false) == null, "unknown players have none");
        java.nio.file.Files.write(new java.io.File(dir, "cape.png").toPath(), png.toByteArray());
        check(new dev.mineo.core.Cosmetics(dir).cape("Me", true) != null, "own cape comes from disk");
        server.stop(0);
    }
}
