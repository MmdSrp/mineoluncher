import dev.mineo.core.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Renders the client UI to PNG with the same atlas the game uses. A preview, not a game screenshot. */
public class Preview {
    public static class Java2D implements Canvas {
        final BufferedImage image;
        final Graphics2D g;
        private final ArrayDeque<AffineTransform> stack = new ArrayDeque<AffineTransform>();
        private final Map<String, BufferedImage> textures = new HashMap<String, BufferedImage>();

        Java2D(int w, int h, int zoom) {
            image = new BufferedImage(w * zoom, h * zoom, BufferedImage.TYPE_INT_RGB);
            g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.scale(zoom, zoom);
        }

        public void rect(int x, int y, int w, int h, int argb) { g.setColor(new Color(argb, true)); g.fillRect(x, y, w, h); }

        public void image(String name, int u, int v, int uw, int vh, int x, int y, int w, int h, int tint) {
            String key = name + tint;
            BufferedImage source = textures.get(key);
            if (source == null) {
                try {
                    BufferedImage raw = ImageIO.read(Preview.class.getResourceAsStream("/assets/mineo/ui/" + name + ".png"));
                    source = new BufferedImage(raw.getWidth(), raw.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    for (int py = 0; py < raw.getHeight(); py++) {
                        for (int px = 0; px < raw.getWidth(); px++) {
                            int p = raw.getRGB(px, py), out = 0;
                            for (int shift = 0; shift <= 24; shift += 8) out |= (p >>> shift & 255) * (tint >>> shift & 255) / 255 << shift;
                            source.setRGB(px, py, out);
                        }
                    }
                    textures.put(key, source);
                } catch (java.io.IOException e) {
                    throw new IllegalStateException(e);
                }
            }
            g.drawImage(source, x, y, x + w, y + h, u, v, u + uw, v + vh, null);
        }

        public void armor(int slot, int x, int y) { rect(x + 3, y + 3, 10, 10, 0xFF4EE6E6); }
        public void push(int x, int y, float scale) { stack.push(g.getTransform()); g.translate(x, y); g.scale(scale, scale); }
        public void pop() { g.setTransform(stack.pop()); }
    }

    public static Java2D canvas(int w, int h) { return new Java2D(w, h, 1); }

    static void save(Java2D c, File dir, String name) throws Exception { ImageIO.write(c.image, "png", new File(dir, name + ".png")); }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        int w = 480, h = 270;
        Config cfg = new Config(Files.createTempDirectory("mineo").toFile());
        Hud hud = new Hud(cfg);
        Java2D c = new Java2D(w, h, 4);
        TitleScreen.draw(c, w, h, w / 2, h / 2 - 12, "Player", false);
        save(c, out, "client-title");
        c = new Java2D(w, h, 4);
        c.image("title", 0, 0, 1280, 720, 0, 0, w, h, 0xFFFFFFFF);
        hud.draw(c, GameData.sample(), w, h);
        cfg.set("cross.style", 1);
        Hud.crosshair(c, cfg, w / 2, h / 2, false, 64);
        save(c, out, "client-hud");
        Menu menu = new Menu(cfg);
        for (String category : new String[] {"All mods", "Visuals", "Profiles"}) {
            c = new Java2D(w, h, 4);
            c.image("title", 0, 0, 1280, 720, 0, 0, w, h, 0xFFFFFFFF);
            c.rect(0, 0, w, h, 0x90000000);
            menu.open(category);
            if (category.equals("All mods")) { Java2D scratch = new Java2D(w, h, 1); menu.draw(scratch, w, h, -1, -1); menu.click(menu.spot("mod", 3)[0] - 40, menu.spot("mod", 3)[1], 0); }
            menu.draw(c, w, h, -1, -1);
            save(c, out, "client-menu-" + category.split(" ")[0].toLowerCase());
        }
    }
}
