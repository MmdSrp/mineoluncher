package dev.mineo.forge;

import dev.mineo.core.TitleScreen;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;

final class MainMenuScreen extends GuiScreen {
    private final MineoMod mod;

    MainMenuScreen(MineoMod mod) { this.mod = mod; }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long time = mod.config.on("vis.menuAnim") ? System.currentTimeMillis() : 0;
        TitleScreen.draw(mod.canvas, width, height, mouseX, mouseY, time);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        switch (TitleScreen.button(width, height, mouseX, mouseY)) {
            case 0: mc.displayGuiScreen(new GuiSelectWorld(this)); break;
            case 1: mc.displayGuiScreen(new GuiMultiplayer(this)); break;
            case 2: mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)); break;
            case 3: mc.displayGuiScreen(new MenuScreen(mod, this)); break;
            case 4: mc.shutdown(); break;
            default: break;
        }
    }

    @Override protected void keyTyped(char typed, int key) { }
}
