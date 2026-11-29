package dev.jessentials;

import dev.jessentials.core.Chat;
import dev.jessentials.core.Features;
import dev.jessentials.core.HudSettings;
import dev.jessentials.core.Layout;
import dev.jessentials.core.Notify;
import dev.jessentials.core.Profiler;
import dev.jessentials.hud.ArmorHud;
import dev.jessentials.hud.ClockHud;
import dev.jessentials.hud.CompassHud;
import dev.jessentials.hud.CoordsHud;
import dev.jessentials.hud.FpsHud;
import dev.jessentials.hud.ItemCounterHud;
import dev.jessentials.hud.KeystrokesHud;
import dev.jessentials.hud.ModuleListHud;
import dev.jessentials.hud.NotesHud;
import dev.jessentials.hud.RamHud;
import dev.jessentials.hud.ScoreboardHud;
import dev.jessentials.hud.TimerHud;
import dev.jessentials.hud.WaypointsHud;
import dev.jessentials.music.MusicFeature;
import dev.jessentials.streaming.Advertising;
import dev.jessentials.streaming.Auction;
import dev.jessentials.streaming.Giveaway;
import dev.jessentials.streaming.TwitchFeature;
import dev.jessentials.tools.Calculator;
import dev.jessentials.tools.FpsBoost;
import dev.jessentials.tools.JoinButton;
import dev.jessentials.tools.LagAnalysis;
import dev.jessentials.tools.SchematicPreview;
import dev.jessentials.tools.Screenshot;
import dev.jessentials.ui.HudEditorScreen;
import dev.jessentials.ui.MenuScreen;
import dev.jessentials.ui.Screens;
import dev.jessentials.visual.AirParticles;
import dev.jessentials.visual.AntiLeak;
import dev.jessentials.visual.Fullbright;
import dev.jessentials.visual.JumpRings;
import dev.jessentials.visual.LowHpWarning;
import dev.jessentials.visual.NoFog;
import dev.jessentials.visual.ShinyRain;
import dev.jessentials.visual.Watermark;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Jessentials – die Mod von JessiTTV fuer HugoSMP. Kein Gambling. */
public class Jessentials implements ClientModInitializer {
    public static final String ID = "jessentials";

    public static KeyBinding menuKey, chatKey, hudKey, fullbrightKey, shotKey, calcKey, notesKey, timerKey;
    /** Twitch-Chat per Taste ausgeblendet (Verbindung bleibt). */
    public static boolean hidden;

    @Override
    public void onInitializeClient() {
        JessiConfig.get();

        // Features (Reihenfolge = Reihenfolge im Menue)
        Features.add(new TwitchFeature());
        Features.add(new HudSettings());
        Features.add(new ClockHud());
        Features.add(new FpsHud());
        Features.add(new CoordsHud());
        Features.add(new KeystrokesHud());
        Features.add(new ModuleListHud());
        Features.add(new RamHud());
        Features.add(new CompassHud());
        Features.add(new ArmorHud());
        Features.add(new ItemCounterHud());
        Features.add(new WaypointsHud());
        Features.add(new NotesHud());
        Features.add(new ScoreboardHud());
        Features.add(new Fullbright());
        Features.add(new NoFog());
        Features.add(new AntiLeak());
        Features.add(new AirParticles());
        Features.add(new JumpRings());
        Features.add(new ShinyRain());
        Features.add(new LowHpWarning());
        Features.add(new Watermark());
        Features.add(new dev.jessentials.visual.MenuDesign());
        Features.add(new Auction());
        Features.add(new Giveaway());
        Features.add(new Advertising());
        Features.add(new Calculator());
        Features.add(new TimerHud());
        Features.add(new Screenshot());
        Features.add(new SchematicPreview());
        Features.add(new LagAnalysis());
        Features.add(new FpsBoost());
        Features.add(new MusicFeature());
        Features.add(new JoinButton());
        Features.add(new UpdateFeature());
        Features.init();

        TwitchChat.start();

        // HUD in fester Reihenfolge: Platz verteilen -> Twitch-Chat -> Features -> Hinweise (nichts ueberdeckt sich)
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.of(ID, "hud"), (ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            Profiler.frame();
            if (mc.options.hudHidden || mc.currentScreen instanceof dev.jessentials.ui.JScreen) return; // im Menue nicht durchscheinen
            Layout.begin(ctx, mc, false);
            TwitchHud.render(ctx, tick);
            if (JessiConfig.get().enabled && !hidden && TwitchHud.visibleRecently())
                Layout.occupied().add(new float[]{TwitchHud.bx, TwitchHud.by, TwitchHud.bw, TwitchHud.bh});
            Features.renderHud(ctx, mc, false);
            Notify.render(ctx, mc);
        });
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((m, overlay) -> { if (!overlay) Layout.chatActivity(); });
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.CHAT.register((m, sm, snd, pr, ts) -> Layout.chatActivity());
        // Eigenes Scoreboard ersetzt das Vanilla-Scoreboard, wenn eingeschaltet
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, orig -> (ctx, tick) -> {
            ScoreboardHud sb = Features.get(ScoreboardHud.class);
            MinecraftClient mc = MinecraftClient.getInstance();
            if (sb != null && sb.isOn()) { if (!(mc.currentScreen instanceof dev.jessentials.ui.JScreen)) sb.render(ctx, mc, false); }
            else orig.render(ctx, tick);
        });

        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of(ID, "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.jessentials.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, cat));
        chatKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.jessentials.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, cat));
        hudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.jessentials.hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.jessentials.fullbright", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        shotKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.jessentials.shot", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F9, cat));
        calcKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.jessentials.calc", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        notesKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.jessentials.notes", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        timerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.jessentials.timer", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));

        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            JessiUpdater.start();
            Features.started();
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new MenuScreen(null));
            while (hudKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new HudEditorScreen(null));
            while (chatKey.wasPressed()) {
                hidden = !hidden;
                Chat.bar("Twitch-Chat " + (hidden ? "ausgeblendet" : "eingeblendet"));
            }
            while (fullbrightKey.wasPressed()) {
                Fullbright f = Features.get(Fullbright.class);
                if (f != null) { f.toggle(); Chat.bar("Fullbright " + (f.isOn() ? "an" : "aus")); }
            }
            while (shotKey.wasPressed()) Screenshot.take(true);
            while (calcKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new dev.jessentials.ui.CalculatorScreen(null));
            while (notesKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new dev.jessentials.ui.NotesScreen(null));
            while (timerKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new dev.jessentials.ui.TimerScreen(null));
            Screens.tick(mc);
            dev.jessentials.core.FeatureKeys.tick(mc);
            Features.tick(mc);
        });

        ClientPlayConnectionEvents.JOIN.register((h, sn, mc) -> mc.execute(() -> {
            String n = JessiUpdater.pendingNotice;
            if (n != null && mc.player != null) { JessiUpdater.pendingNotice = null; Chat.info(n); }
        }));

        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> Commands.register(d));
    }
}
