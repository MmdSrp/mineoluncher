package dev.mineo.core;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import javax.imageio.ImageIO;

/**
 * Capes from the Mineo store. The launcher writes cosmetics.properties (the store address) and
 * cape.png (your own cape). Other players' capes are fetched once per name, in the background.
 */
public final class Cosmetics {
    private static final int MAX_BYTES = 65536;
    private final String site;
    private final BufferedImage own;
    private final Map<String, BufferedImage> found = new ConcurrentHashMap<String, BufferedImage>();
    private final Set<String> asked = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(new ThreadFactory() {
        public Thread newThread(Runnable task) {
            Thread thread = new Thread(task, "mineo-capes");
            thread.setDaemon(true);
            return thread;
        }
    });

    public Cosmetics(File dir) {
        Properties p = new Properties();
        BufferedImage cape = null;
        try {
            File settings = new File(dir, "cosmetics.properties");
            if (settings.isFile()) {
                InputStream in = new FileInputStream(settings);
                try { p.load(in); } finally { in.close(); }
            }
            File file = new File(dir, "cape.png");
            if (file.isFile()) cape = decode(new FileInputStream(file));
        } catch (IOException ignored) {
            // No cosmetics is the safe fallback.
        }
        site = p.getProperty("site", "").trim();
        own = cape;
    }

    /** The cape to draw for this player, or null (none, or still loading). */
    public BufferedImage cape(final String name, boolean self) {
        if (self && own != null) return own;
        if (site.isEmpty() || name == null || !name.matches("\\w{1,16}")) return null;
        final String key = name.toLowerCase(java.util.Locale.ROOT);
        if (asked.add(key)) {
            worker.execute(new Runnable() {
                public void run() { fetch(key); }
            });
        }
        return found.get(key);
    }

    private void fetch(String name) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(site + "/api.php?do=cape&name=" + name).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(5000);
            if (c.getResponseCode() != 200) return;
            BufferedImage image = decode(c.getInputStream());
            if (image != null) found.put(name, image);
        } catch (IOException ignored) {
            // The store being down must never affect the game.
        }
    }

    /** Only small pictures with the cape layout are accepted. */
    private static BufferedImage decode(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int n; (n = in.read(buffer)) > 0; ) {
                data.write(buffer, 0, n);
                if (data.size() > MAX_BYTES) return null;
            }
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(data.toByteArray()));
            return image != null && image.getWidth() == 64 && image.getHeight() == 32 ? image : null;
        } finally {
            in.close();
        }
    }
}
