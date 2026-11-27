package dev.jessentials.core;

import dev.jessentials.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/** Meldungen von Jessentials im eigenen Chat (nur fuer dich sichtbar) und oeffentliche Nachrichten. */
public final class Chat {
    private Chat() {}

    public static MutableText prefix() {
        Gfx.apply();
        return Text.literal("Jessentials ").styled(s -> s.withColor(Gfx.ACC1 & 0xFFFFFF).withBold(true))
            .append(Text.literal("» ").styled(s -> s.withColor(Gfx.ACC2 & 0xFFFFFF).withBold(false)));
    }

    public static void info(String msg) {
        info(Text.literal(msg).styled(s -> s.withColor(Gfx.TEXT & 0xFFFFFF)));
    }

    public static void info(Text msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.sendMessage(prefix().append(msg), false);
        });
    }

    public static void bar(String msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.sendMessage(Text.literal(msg).styled(s -> s.withColor(Gfx.ACC1 & 0xFFFFFF)), true);
        });
    }

    /** Oeffentlich in den Server-Chat schreiben. */
    public static void say(String msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null && mc.player.networkHandler != null) mc.player.networkHandler.sendChatMessage(msg);
        });
    }

    /** Einen Server-Befehl senden (ohne /). */
    public static void command(String cmd) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null && mc.player.networkHandler != null) mc.player.networkHandler.sendChatCommand(cmd);
        });
    }
}
