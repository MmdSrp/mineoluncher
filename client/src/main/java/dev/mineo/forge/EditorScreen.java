package dev.mineo.forge;

import dev.mineo.core.GameData;
import dev.mineo.core.HudEditor;
import net.minecraft.client.gui.GuiScreen;

final class EditorScreen extends GuiScreen {
    private final MineoMod mod;
    private final GuiScreen parent;
    private final HudEditor editor;
    private final GameData sample = GameData.sample();

    EditorScreen(MineoMod mod, GuiScreen parent) {
        this.mod = mod;
        this.parent = parent;
        this.editor = new HudEditor(mod.config, mod.hud);
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        editor.draw(mod.canvas, sample, width, height);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) {
        editor.click(mod.canvas, sample, width, height, mouseX, mouseY);
    }

    @Override protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        editor.drag(mod.canvas, sample, width, height, mouseX, mouseY);
    }

    @Override protected void mouseReleased(int mouseX, int mouseY, int state) { editor.release(); }

    @Override protected void keyTyped(char typed, int key) {
        if (key == 1) mc.displayGuiScreen(parent);
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}
