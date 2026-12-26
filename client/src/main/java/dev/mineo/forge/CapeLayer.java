package dev.mineo.forge;

import dev.mineo.core.Config;
import dev.mineo.core.Cosmetics;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

/** Draws a Mineo cape the way the game draws its own; an official cape always wins. */
final class CapeLayer implements LayerRenderer<AbstractClientPlayer> {
    private final RenderPlayer renderer;
    private final Config config;
    private final Cosmetics cosmetics;
    private final Map<BufferedImage, ResourceLocation> textures = new IdentityHashMap<BufferedImage, ResourceLocation>();

    CapeLayer(RenderPlayer renderer, Config config, Cosmetics cosmetics) {
        this.renderer = renderer;
        this.config = config;
        this.cosmetics = cosmetics;
    }

    @Override
    public void doRenderLayer(AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!config.on("vis.capes") || p.isInvisible() || !p.isWearing(EnumPlayerModelParts.CAPE) || p.getLocationCape() != null) return;
        BufferedImage image = cosmetics.cape(p.getName(), p == Minecraft.getMinecraft().thePlayer);
        if (image == null) return;
        ResourceLocation texture = textures.get(image);
        if (texture == null) {
            texture = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("mineo_cape", new DynamicTexture(image));
            textures.put(image, texture);
        }

        GlStateManager.color(1f, 1f, 1f, 1f);
        renderer.bindTexture(texture);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0f, 0f, 0.125f);
        double dx = lerp(p.prevChasingPosX, p.chasingPosX, partialTicks) - lerp(p.prevPosX, p.posX, partialTicks);
        double dy = lerp(p.prevChasingPosY, p.chasingPosY, partialTicks) - lerp(p.prevPosY, p.posY, partialTicks);
        double dz = lerp(p.prevChasingPosZ, p.chasingPosZ, partialTicks) - lerp(p.prevPosZ, p.posZ, partialTicks);
        float yaw = p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * partialTicks;
        double sin = MathHelper.sin(yaw * (float) Math.PI / 180f);
        double cos = -MathHelper.cos(yaw * (float) Math.PI / 180f);
        float lift = MathHelper.clamp_float((float) dy * 10f, -6f, 32f);
        float back = Math.max(0f, (float) (dx * sin + dz * cos) * 100f);
        float side = (float) (dx * cos - dz * sin) * 100f;
        float bob = p.prevCameraYaw + (p.cameraYaw - p.prevCameraYaw) * partialTicks;
        float walked = p.prevDistanceWalkedModified + (p.distanceWalkedModified - p.prevDistanceWalkedModified) * partialTicks;
        lift += MathHelper.sin(walked * 6f) * 32f * bob;
        if (p.isSneaking()) lift += 25f;
        GlStateManager.rotate(6f + back / 2f + lift, 1f, 0f, 0f);
        GlStateManager.rotate(side / 2f, 0f, 0f, 1f);
        GlStateManager.rotate(-side / 2f, 0f, 1f, 0f);
        GlStateManager.rotate(180f, 0f, 1f, 0f);
        renderer.getMainModel().renderCape(0.0625f);
        GlStateManager.popMatrix();
    }

    private static double lerp(double from, double to, float t) {
        return from + (to - from) * t;
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
