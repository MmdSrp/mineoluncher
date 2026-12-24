import dev.mineo.core.*;
import dev.mineo.core.Canvas;
import dev.mineo.core.Menu;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayDeque;
import javax.imageio.ImageIO;

/** Renders the client UI to PNG with Java2D. A layout preview, not a game screenshot. */
public class Preview {
    static Font font = new Font(Font.MONOSPACED, Font.BOLD, 9);

    public static class Java2D implements Canvas {
        final BufferedImage image;
        final Graphics2D g;
        private final ArrayDeque<AffineTransform> stack = new ArrayDeque<AffineTransform>();

        Java2D(int w, int h, int zoom) {
            image = new BufferedImage(w * zoom, h * zoom, BufferedImage.TYPE_INT_RGB);
            g = image.createGraphics();
            g.scale(zoom, zoom);
            g.setFont(font);
        }

        public void rect(int x, int y, int w, int h, int argb) { g.setColor(new Color(argb, true)); g.fillRect(x, y, w, h); }
        public void text(String s, int x, int y, int argb) {
            g.setColor(new Color(0x60000000, true)); g.drawString(s, x + 1, y + 8);
            g.setColor(new Color(argb, true)); g.drawString(s, x, y + 7);
        }
        public int textWidth(String s) { return g.getFontMetrics().stringWidth(s); }
        public void armor(int slot, int x, int y) {
            rect(x + 2, y + 2, 12, 12, 0xFF4EE6E6); rect(x + 5, y + (slot == 0 ? 8 : 5), 6, 6, 0xFF1C2336);
        }
        public void push(int x, int y, float scale) { stack.push(g.getTransform()); g.translate(x, y); g.scale(scale, scale); }
        public void pop() { g.setTransform(stack.pop()); }
    }

    public static Java2D canvas(int w, int h) { return new Java2D(w, h, 1); }

    static void world(Canvas c, int w, int h) {
        c.rect(0, 0, w, h / 2 + 20, 0xFF78A7FF);
        c.rect(0, h / 2 + 20, w, h, 0xFF2C3E72);
        for (int i = 0; i < w; i += 16) c.rect(i, h - 60, 16, 60, (i / 16) % 2 == 0 ? 0xFFD9D9D9 : 0xFFCFCFCF);
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 1) font = Font.createFont(Font.TRUETYPE_FONT, new File(args[1])).deriveFont(11f);
        File out = new File(args[0]);
        out.mkdirs();
        int w = 427, h = 240;
        Config cfg = new Config(Files.createTempDirectory("mineo").toFile());
        Hud hud = new Hud(cfg);
        Java2D c = new Java2D(w, h, 3);
        TitleScreen.draw(c, w, h, w / 2, h / 2 - 24, 0);
        ImageIO.write(c.image, "png", new File(out, "client-title.png"));
        c = new Java2D(w, h, 3);
        world(c, w, h);
        hud.draw(c, GameData.sample(), w, h);
        cfg.set("cross.style", 1);
        Hud.crosshair(c, cfg, w / 2, h / 2);
        ImageIO.write(c.image, "png", new File(out, "client-hud.png"));
        Menu menu = new Menu(cfg);
        for (String category : new String[] {"HUD", "Crosshair", "Profiles"}) {
            c = new Java2D(w, h, 3);
            world(c, w, h);
            c.rect(0, 0, w, h, 0x90000000);
            menu.open(category);
            menu.draw(c, w, h, -1, -1);
            ImageIO.write(c.image, "png", new File(out, "client-menu-" + category.toLowerCase() + ".png"));
        }
    }
}
