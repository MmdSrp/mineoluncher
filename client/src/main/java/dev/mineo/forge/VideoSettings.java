package dev.mineo.forge;

import dev.mineo.core.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.opengl.Display;

/** Pushes the active profile into Minecraft's own video options. */
final class VideoSettings {
    private int applied = -1;

    void sync(Config c) {
        if (applied == c.revision()) return;
        applied = c.revision();
        Minecraft mc = Minecraft.getMinecraft();
        GameSettings g = mc.gameSettings;
        boolean rebuild = g.fancyGraphics != c.on("perf.fancy") || g.useVbo != c.on("perf.vbo");
        g.fancyGraphics = c.on("perf.fancy");
        g.useVbo = c.on("perf.vbo");
        g.limitFramerate = c.get("perf.fps");
        g.renderDistanceChunks = c.get("perf.chunks");
        g.particleSetting = c.get("perf.particles");
        g.clouds = c.on("perf.clouds") ? (c.on("perf.fancy") ? 2 : 1) : 0;
        g.enableVsync = c.on("perf.vsync");
        Display.setVSyncEnabled(g.enableVsync);
        g.viewBobbing = c.on("vis.bobbing");
        g.guiScale = c.get("vis.guiScale");
        if (c.on("vis.fullbright")) g.gammaSetting = 10f;
        else if (g.gammaSetting > 1f) g.gammaSetting = 1f;
        if (rebuild && mc.theWorld != null) mc.renderGlobal.loadRenderers();
        g.saveOptions();
    }
}
