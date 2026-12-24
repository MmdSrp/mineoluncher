package dev.mineo.forge;

import dev.mineo.core.ClickCounter;
import dev.mineo.core.GameData;
import java.text.SimpleDateFormat;
import java.util.Date;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/** Copies what the HUD needs out of the game. Reads only the player's own state. */
final class GameReader {
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm");

    GameData read(ClickCounter left, ClickCounter right) {
        Minecraft mc = Minecraft.getMinecraft();
        GameSettings keys = mc.gameSettings;
        GameData d = new GameData();
        long now = System.currentTimeMillis();
        d.fps = Minecraft.getDebugFPS();
        d.leftCps = left.cps(now);
        d.rightCps = right.cps(now);
        d.clock = clock.format(new Date(now));
        d.x = mc.thePlayer.posX;
        d.y = mc.thePlayer.posY;
        d.z = mc.thePlayer.posZ;
        d.yaw = mc.thePlayer.rotationYaw;
        NetworkPlayerInfo info = mc.getNetHandler() == null ? null : mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
        d.ping = info == null ? 0 : info.getResponseTime();
        d.forward = keys.keyBindForward.isKeyDown();
        d.back = keys.keyBindBack.isKeyDown();
        d.left = keys.keyBindLeft.isKeyDown();
        d.right = keys.keyBindRight.isKeyDown();
        d.jump = keys.keyBindJump.isKeyDown();
        d.attack = keys.keyBindAttack.isKeyDown();
        d.use = keys.keyBindUseItem.isKeyDown();
        d.sprinting = mc.thePlayer.isSprinting();
        d.sneaking = mc.thePlayer.isSneaking();
        for (int slot = 0; slot < 4; slot++) {
            ItemStack stack = mc.thePlayer.inventory.armorInventory[3 - slot];
            if (stack != null && stack.getMaxDamage() > 0) {
                d.armor[slot] = 100 * (stack.getMaxDamage() - stack.getItemDamage()) / stack.getMaxDamage();
            }
        }
        for (PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
            String level = effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "";
            d.potions.add(I18n.format(effect.getEffectName()) + level + " " + Potion.getDurationString(effect));
        }
        for (ItemStack stack : mc.thePlayer.inventory.mainInventory) {
            if (stack == null) continue;
            if (stack.getItem() == Items.iron_ingot) d.iron += stack.stackSize;
            else if (stack.getItem() == Items.gold_ingot) d.gold += stack.stackSize;
            else if (stack.getItem() == Items.diamond) d.diamond += stack.stackSize;
            else if (stack.getItem() == Items.emerald) d.emerald += stack.stackSize;
        }
        return d;
    }
}
