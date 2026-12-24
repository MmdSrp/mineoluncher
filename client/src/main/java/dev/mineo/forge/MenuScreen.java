package dev.mineo.forge;

import dev.mineo.core.Menu;
import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

final class MenuScreen extends GuiScreen {
    private final MineoMod mod;
    private final GuiScreen parent;
    private final Menu menu;
    private final long opened = System.currentTimeMillis();

    MenuScreen(MineoMod mod, GuiScreen parent) {
        this.mod = mod;
        this.parent = parent;
        this.menu = new Menu(mod.config);
    }

    /** Shrink the menu when the scaled screen is smaller than it. */
    private float fit() { return Math.min(1f, Math.min(width / (Menu.W + 4f), height / (Menu.H + 4f))); }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        float f = fit();
        float t = mod.config.on("vis.menuAnim") ? Math.min(1f, (System.currentTimeMillis() - opened) / 160f) : 1f;
        mod.canvas.push(0, Math.round((1 - t) * (1 - t) * 24), f);
        menu.draw(mod.canvas, Math.round(width / f), Math.round(height / f), Math.round(mouseX / f), Math.round(mouseY / f));
        mod.canvas.pop();
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        float f = fit();
        menu.click(Math.round(mouseX / f), Math.round(mouseY / f), button);
        if (menu.wantsEditor) {
            menu.wantsEditor = false;
            mc.displayGuiScreen(new EditorScreen(mod, this));
        }
    }

    @Override protected void mouseClickMove(int mouseX, int mouseY, int button, long time) { menu.drag(Math.round(mouseX / fit())); }

    @Override protected void mouseReleased(int mouseX, int mouseY, int state) { menu.release(); }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) menu.scroll(wheel > 0 ? -1 : 1);
    }

    @Override protected void keyTyped(char typed, int key) {
        if (key == 1 || key == mod.menuKey.getKeyCode()) mc.displayGuiScreen(parent);
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}
