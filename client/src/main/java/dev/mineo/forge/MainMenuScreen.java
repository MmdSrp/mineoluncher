package dev.mineo.forge;

import dev.mineo.core.TitleScreen;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.gui.GuiSelectWorld;

final class MainMenuScreen extends GuiScreen {
    private final MineoMod mod;

    MainMenuScreen(MineoMod mod) { this.mod = mod; }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        TitleScreen.draw(mod.canvas, width, height, mouseX, mouseY, mc.getSession().getUsername(), "0".equals(mc.getSession().getToken()));
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        switch (TitleScreen.button(width, height, mouseX, mouseY)) {
            case TitleScreen.SINGLE: mc.displayGuiScreen(new GuiSelectWorld(this)); break;
            case TitleScreen.MULTI: mc.displayGuiScreen(new GuiMultiplayer(this)); break;
            case TitleScreen.MODS: mc.displayGuiScreen(new MenuScreen(mod, this)); break;
            case TitleScreen.QUIT: mc.shutdown(); break;
            case TitleScreen.OPTIONS: mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)); break;
            case TitleScreen.HUD: mc.displayGuiScreen(new EditorScreen(mod, this)); break;
            case TitleScreen.PACKS: mc.displayGuiScreen(new GuiScreenResourcePacks(this)); break;
            default: break;
        }
    }

    @Override protected void keyTyped(char typed, int key) { }
}
