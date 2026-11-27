package dev.jessentials.streaming;

import dev.jessentials.JessiConfig;
import dev.jessentials.core.Category;
import dev.jessentials.core.Chat;
import dev.jessentials.core.Feature;
import net.minecraft.client.MinecraftClient;

/** Werbung fuer den Twitch-Kanal: per Knopf oder /werbung in den Chat. Bewusst ohne Auto-Werbung. */
public class Advertising extends Feature {
    private static Advertising self;
    private static long last;

    public Advertising() {
        super("werbung", "Werbung", "Schickt deine Twitch-Werbung in den Chat · /werbung", Category.STREAM, true);
        self = this;
        text("text", "Text ({kanal} = Kanal)", "Schaut bei mir auf Twitch vorbei: twitch.tv/{kanal} <3");
        text("channel", "Kanal (leer = Chat-Kanal)", "");
        action("Werbung senden", Advertising::send);
    }

    @Override public boolean hasToggle() { return false; }

    public static void send() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) { Chat.info("Nicht in einer Welt."); return; }
        long now = System.currentTimeMillis();
        if (now - last < 3000) { Chat.info("Kurz warten – nicht spammen."); return; }
        last = now;
        String ch = self.s("channel", "").trim();
        if (ch.isEmpty()) ch = JessiConfig.get().channel;
        String txt = self.s("text", "Schaut bei mir auf Twitch vorbei: twitch.tv/{kanal} <3").replace("{kanal}", ch);
        Chat.say(txt);
    }
}
