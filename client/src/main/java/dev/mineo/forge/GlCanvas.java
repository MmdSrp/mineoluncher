package dev.mineo.forge;

import dev.mineo.core.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

final class GlCanvas implements Canvas {
    private final Minecraft mc = Minecraft.getMinecraft();

    @Override public void rect(int x, int y, int w, int h, int argb) { Gui.drawRect(x, y, x + w, y + h, argb); }

    @Override public void text(String text, int x, int y, int argb) { mc.fontRendererObj.drawStringWithShadow(text, x, y, argb); }

    @Override public int textWidth(String text) { return mc.fontRendererObj.getStringWidth(text); }

    @Override public void armor(int slot, int x, int y) {
        if (mc.thePlayer == null) return;
        ItemStack stack = mc.thePlayer.inventory.armorInventory[3 - slot];
        if (stack == null) return;
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @Override public void push(int x, int y, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, 0f);
        GlStateManager.scale(scale, scale, 1f);
    }

    @Override public void pop() { GlStateManager.popMatrix(); }
}
