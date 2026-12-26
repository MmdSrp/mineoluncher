package dev.mineo.forge;

import dev.mineo.core.ClickCounter;
import dev.mineo.core.Combo;
import dev.mineo.core.Cosmetics;
import dev.mineo.core.GameData;
import dev.mineo.core.Config;
import dev.mineo.core.Hud;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

@Mod(modid = "mineo", name = "Mineo Client", version = "1.4.0", clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public final class MineoMod {
    Config config;
    Hud hud;
    final GlCanvas canvas = new GlCanvas();
    final KeyBinding menuKey = new KeyBinding("Mineo menu", Keyboard.KEY_RSHIFT, "Mineo");
    private final KeyBinding zoomKey = new KeyBinding("Zoom (hold)", Keyboard.KEY_C, "Mineo");
    private final ClickCounter leftClicks = new ClickCounter(), rightClicks = new ClickCounter();
    private final GameReader reader = new GameReader();
    private final VideoSettings video = new VideoSettings();
    private final Combo combo = new Combo();
    private boolean sprintOn, sneakOn;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        config = new Config(new File(Minecraft.getMinecraft().mcDataDir, "config/mineo"));
        hud = new Hud(config);
        ClientRegistry.registerKeyBinding(menuKey);
        ClientRegistry.registerKeyBinding(zoomKey);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new WorldEffects(config));
        Cosmetics cosmetics = new Cosmetics(new File(Minecraft.getMinecraft().mcDataDir, "config/mineo"));
        for (RenderPlayer renderer : Minecraft.getMinecraft().getRenderManager().getSkinMap().values()) {
            renderer.addLayer(new CapeLayer(renderer, config, cosmetics));
        }
        Display.setTitle("Mineo Client 1.8.9");
    }

    @SubscribeEvent
    public void title(GuiOpenEvent event) {
        if (event.gui != null && event.gui.getClass() == GuiMainMenu.class) event.gui = new MainMenuScreen(this);
    }

    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        if (mc.currentScreen instanceof EditorScreen) return;
        int w = event.resolution.getScaledWidth(), h = event.resolution.getScaledHeight();
        if (config.on("vis.lowHealth") && !mc.thePlayer.capabilities.isCreativeMode && mc.thePlayer.getHealth() <= 6f) Hud.lowHealth(canvas, w, h);
        GameData data = reader.read(leftClicks, rightClicks);
        data.combo = combo.get(System.currentTimeMillis());
        hud.draw(canvas, data, w, h);
    }

    @SubscribeEvent
    public void crosshair(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS || config.get("cross.style") == 0) return;
        event.setCanceled(true);
        if (Minecraft.getMinecraft().gameSettings.thirdPersonView == 0) {
            Minecraft mc = Minecraft.getMinecraft();
            boolean target = mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY;
            ItemStack held = mc.thePlayer.getHeldItem();
            int blocks = held != null && held.getItem() instanceof ItemBlock ? held.stackSize : 0;
            Hud.crosshair(canvas, config, event.resolution.getScaledWidth() / 2, event.resolution.getScaledHeight() / 2, target, blocks);
        }
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        if (event.entityPlayer == Minecraft.getMinecraft().thePlayer) combo.hit(System.currentTimeMillis());
    }

    @SubscribeEvent
    public void chat(ClientChatReceivedEvent event) {
        if (!config.on("vis.chatTime") || event.type == 2) return;
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        event.message = new ChatComponentText("\u00a78[" + time + "] \u00a7r").appendSibling(event.message);
    }

    @SubscribeEvent
    public void mouse(InputEvent.MouseInputEvent event) {
        if (!Mouse.getEventButtonState()) return;
        if (Mouse.getEventButton() == 0) leftClicks.click(System.currentTimeMillis());
        if (Mouse.getEventButton() == 1) rightClicks.click(System.currentTimeMillis());
    }

    @SubscribeEvent
    public void key(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (menuKey.isPressed()) mc.displayGuiScreen(new MenuScreen(this, null));
        if (!Keyboard.getEventKeyState() || Keyboard.isRepeatEvent()) return;
        if (Keyboard.getEventKey() == mc.gameSettings.keyBindSprint.getKeyCode()) sprintOn = !sprintOn;
        if (Keyboard.getEventKey() == mc.gameSettings.keyBindSneak.getKeyCode()) sneakOn = !sneakOn;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.START) return;
        video.sync(config);
        if (mc.theWorld != null) {
            int time = config.get("vis.time");
            if (time > 0) mc.theWorld.setWorldTime(time == 1 ? 6000 : time == 2 ? 12500 : 18000);
            if (config.on("vis.clearWeather")) mc.theWorld.setRainStrength(0f);
        }
        if (mc.thePlayer != null && mc.thePlayer.hurtTime > 0) combo.reset();
        if (mc.thePlayer == null || mc.currentScreen != null) return;
        toggle(mc.gameSettings.keyBindSprint, config.on("move.sprint") && sprintOn);
        toggle(mc.gameSettings.keyBindSneak, config.on("move.sneak") && sneakOn);
    }

    /** Hold a movement key for the player, only after they pressed it to toggle. */
    private static void toggle(KeyBinding key, boolean held) {
        int code = key.getKeyCode();
        if (code > 0) KeyBinding.setKeyBindState(code, held || Keyboard.isKeyDown(code));
    }

    @SubscribeEvent
    public void fov(FOVUpdateEvent event) {
        if (zoomKey.isKeyDown()) event.newfov = config.get("move.zoom") / Minecraft.getMinecraft().gameSettings.fovSetting;
        else if (config.on("move.staticFov")) event.newfov = 1f;
    }
}
