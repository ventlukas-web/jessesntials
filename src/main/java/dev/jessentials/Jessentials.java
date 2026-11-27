package dev.jessentials;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Jessentials – by JessiTTV. Twitch-Chat von JessiTTV ingame als eigenes HUD (fuer HugoSMP). */
public class Jessentials implements ClientModInitializer {
    public static final String ID = "jessentials";

    public static KeyBinding settingsKey, toggleKey;
    /** Per Taste ausgeblendet (nur bis zum Neustart, Verbindung bleibt). */
    public static boolean hidden;
    private static boolean openSettings;

    @Override
    public void onInitializeClient() {
        JessiConfig.get();
        TwitchChat.start();
        JessiUpdater.start();
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((h, sn, mc) -> mc.execute(() -> {
            String n = JessiUpdater.pendingNotice;
            if (n != null && mc.player != null) {
                JessiUpdater.pendingNotice = null;
                mc.player.sendMessage(Text.literal("[Jessentials] ").styled(s -> s.withColor(Gfx.ACC1 & 0xFFFFFF))
                    .append(Text.literal(n).styled(s -> s.withColor(Gfx.TEXT & 0xFFFFFF))), false);
            }
        }));

        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
            Identifier.of(ID, "twitch_chat"), TwitchHud::render);

        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of(ID, "main"));
        settingsKey = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.jessentials.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, cat));
        toggleKey = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.jessentials.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (settingsKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new SettingsScreen(null));
            }
            while (toggleKey.wasPressed()) {
                hidden = !hidden;
                if (mc.player != null) {
                    mc.player.sendMessage(Text.literal("Twitch-Chat " + (hidden ? "ausgeblendet" : "eingeblendet"))
                        .styled(s -> s.withColor(Gfx.ACC1 & 0xFFFFFF)), true);
                }
            }
            // nach einem Befehl erst im naechsten Tick oeffnen (der Chat schliesst sich sonst drueber)
            if (openSettings && mc.currentScreen == null) {
                openSettings = false;
                mc.setScreen(new SettingsScreen(null));
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> d.register(
            ClientCommandManager.literal("jessi")
                .executes(c -> { openSettings = true; return 1; })
                .then(ClientCommandManager.literal("kanal")
                    .then(ClientCommandManager.argument("name", StringArgumentType.word())
                        .executes(c -> {
                            String ch = JessiConfig.normalizeChannel(StringArgumentType.getString(c, "name"));
                            if (ch.isEmpty()) {
                                c.getSource().sendError(Text.literal("Ungültiger Kanalname."));
                                return 0;
                            }
                            JessiConfig cfg = JessiConfig.get();
                            cfg.channel = ch;
                            cfg.enabled = true;
                            cfg.save();
                            TwitchChat.clear();
                            TwitchChat.reconnect();
                            c.getSource().sendFeedback(Text.literal("Twitch-Chat: verbinde mit " + ch + " …"));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("an").executes(c -> {
                    JessiConfig cfg = JessiConfig.get();
                    cfg.enabled = true; cfg.save(); hidden = false;
                    TwitchChat.reconnect();
                    c.getSource().sendFeedback(Text.literal("Twitch-Chat an."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("aus").executes(c -> {
                    JessiConfig cfg = JessiConfig.get();
                    cfg.enabled = false; cfg.save();
                    c.getSource().sendFeedback(Text.literal("Twitch-Chat aus."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("update").executes(c -> {
                    JessiUpdater.checkNow();
                    c.getSource().sendFeedback(Text.literal("Jessentials: suche nach Updates … (Status im Menü, Taste J)"));
                    return 1;
                }))
                .then(ClientCommandManager.literal("leeren").executes(c -> {
                    TwitchChat.clear();
                    c.getSource().sendFeedback(Text.literal("Twitch-Chat geleert."));
                    return 1;
                }))
        ));
    }
}
