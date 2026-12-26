package dev.mineo.forge;

import dev.mineo.core.Canvas;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

final class GlCanvas implements Canvas {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Map<String, ResourceLocation> textures = new HashMap<String, ResourceLocation>();

    @Override public void rect(int x, int y, int w, int h, int argb) { Gui.drawRect(x, y, x + w, y + h, argb); }

    @Override public void image(String name, int u, int v, int uw, int vh, int x, int y, int w, int h, int tint) {
        ResourceLocation texture = textures.get(name);
        if (texture == null) textures.put(name, texture = new ResourceLocation("mineo", "ui/" + name + ".png"));
        mc.getTextureManager().bindTexture(texture);
        // Linear filtering keeps the font and corners smooth at any scale.
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableTexture2D();
        GlStateManager.color((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, (tint >>> 24) / 255f);
        float tw = name.equals("atlas") ? 1024 : 1280, th = name.equals("atlas") ? 1024 : 720;
        Gui.drawScaledCustomSizeModalRect(x, y, u, v, uw, vh, w, h, tw, th);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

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
