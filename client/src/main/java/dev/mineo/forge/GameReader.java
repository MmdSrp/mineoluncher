package dev.mineo.forge;

import dev.mineo.core.ClickCounter;
import dev.mineo.core.GameData;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;

/** Copies what the HUD needs out of the game. Reads only the player's own state. */
final class GameReader {
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm");

    private final long started = System.currentTimeMillis();

    private final Map<Integer, Integer> durations = new HashMap<Integer, Integer>();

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
            // The game does not keep an effect's starting duration, so remember the longest seen.
            Integer longest = durations.get(effect.getPotionID());
            if (longest == null || effect.getDuration() > longest) durations.put(effect.getPotionID(), longest = effect.getDuration());
            d.potions.add(new GameData.Potion(I18n.format(effect.getEffectName()) + level, Potion.getDurationString(effect),
                    effect.getDuration() / (float) Math.max(1, longest)));
        }
        Runtime runtime = Runtime.getRuntime();
        d.memoryUsed = (int) ((runtime.totalMemory() - runtime.freeMemory()) >> 20);
        d.memoryMax = (int) (runtime.maxMemory() >> 20);
        double dx = mc.thePlayer.posX - mc.thePlayer.prevPosX, dz = mc.thePlayer.posZ - mc.thePlayer.prevPosZ;
        d.speed = Math.sqrt(dx * dx + dz * dz) * 20;
        d.day = mc.theWorld.getWorldTime() / 24000 + 1;
        d.sessionSeconds = (now - started) / 1000;
        if (mc.getCurrentServerData() != null) d.server = mc.getCurrentServerData().serverIP;
        d.health = mc.thePlayer.getHealth();
        d.food = mc.thePlayer.getFoodStats().getFoodLevel();
        d.pitch = mc.thePlayer.rotationPitch;
        d.fall = mc.thePlayer.fallDistance;
        BlockPos at = new BlockPos(mc.thePlayer);
        d.biome = mc.theWorld.getBiomeGenForCoords(at).biomeName;
        d.light = mc.theWorld.getLightFromNeighbors(at);
        d.players = mc.getNetHandler() == null ? 1 : mc.getNetHandler().getPlayerInfoMap().size();
        long ticks = mc.theWorld.getWorldTime() % 24000;
        d.gameTime = String.format("%02d:%02d", (ticks / 1000 + 6) % 24, (ticks % 1000) * 60 / 1000);
        ItemStack held = mc.thePlayer.getHeldItem();
        d.held = held == null ? "Hand" : held.getDisplayName();
        if (held != null && held.getItem() instanceof ItemBlock) d.heldBlocks = held.stackSize;
        for (ItemStack stack : mc.thePlayer.inventory.mainInventory) {
            if (stack == null) continue;
            if (stack.getItem() instanceof ItemBlock) d.blocks += stack.stackSize;
            if (stack.getItem() == Items.arrow) d.arrows += stack.stackSize;
            if (stack.getItem() == Items.iron_ingot) d.iron += stack.stackSize;
            else if (stack.getItem() == Items.gold_ingot) d.gold += stack.stackSize;
            else if (stack.getItem() == Items.diamond) d.diamond += stack.stackSize;
            else if (stack.getItem() == Items.emerald) d.emerald += stack.stackSize;
        }
        return d;
    }
}
