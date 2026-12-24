package dev.mineo.forge;

import dev.mineo.core.Config;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Purely visual changes: block outline, fire overlay, hit particles and the halo. */
public final class WorldEffects {
    private final Config config;

    WorldEffects(Config config) { this.config = config; }

    @SubscribeEvent
    public void overlay(RenderBlockOverlayEvent event) {
        if (config.on("vis.lowfire") && event.overlayType == RenderBlockOverlayEvent.OverlayType.FIRE) event.setCanceled(true);
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.entityPlayer != mc.thePlayer) return;
        for (int i = 0; i < config.get("vis.hitparticles"); i++) {
            mc.effectRenderer.emitParticleAtEntity(event.target, EnumParticleTypes.CRIT_MAGIC);
        }
    }

    @SubscribeEvent
    public void highlight(DrawBlockHighlightEvent event) {
        MovingObjectPosition hit = event.target;
        if (!config.on("vis.outline") || hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        event.setCanceled(true);
        Minecraft mc = Minecraft.getMinecraft();
        BlockPos pos = hit.getBlockPos();
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(mc.theWorld, pos);
        double t = event.partialTicks;
        double x = event.player.lastTickPosX + (event.player.posX - event.player.lastTickPosX) * t;
        double y = event.player.lastTickPosY + (event.player.posY - event.player.lastTickPosY) * t;
        double z = event.player.lastTickPosZ + (event.player.posZ - event.player.lastTickPosZ) * t;
        AxisAlignedBB b = block.getSelectedBoundingBox(mc.theWorld, pos).expand(0.002, 0.002, 0.002).offset(-x, -y, -z);
        begin(config.color("vis.outlineColor"), 2f);
        double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                GL11.glVertex3d(xs[0], ys[i], zs[j]); GL11.glVertex3d(xs[1], ys[i], zs[j]);
                GL11.glVertex3d(xs[i], ys[0], zs[j]); GL11.glVertex3d(xs[i], ys[1], zs[j]);
                GL11.glVertex3d(xs[i], ys[j], zs[0]); GL11.glVertex3d(xs[i], ys[j], zs[1]);
            }
        }
        GL11.glEnd();
        end();
    }

    @SubscribeEvent
    public void halo(RenderPlayerEvent.Post event) {
        if (!config.on("vis.halo") || event.entityPlayer != Minecraft.getMinecraft().thePlayer || event.entityPlayer.isInvisible()) return;
        double y = event.y + event.entityPlayer.height + 0.3;
        begin(0xFF9B5DE5, 4f);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int a = 0; a < 360; a += 15) {
            GL11.glVertex3d(event.x + Math.cos(Math.toRadians(a)) * 0.3, y, event.z + Math.sin(Math.toRadians(a)) * 0.3);
        }
        GL11.glEnd();
        end();
    }

    private static void begin(int argb, float width) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, 1f);
        GL11.glLineWidth(width);
    }

    private static void end() {
        GL11.glLineWidth(1f);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }
}
