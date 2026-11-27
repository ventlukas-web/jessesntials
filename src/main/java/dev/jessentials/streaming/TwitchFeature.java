package dev.jessentials.streaming;

import dev.jessentials.JessiConfig;
import dev.jessentials.TwitchChat;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Setting;

import java.util.List;

/** Der Twitch-Chat als Feature im Menue (Einstellungen liegen in jessentials.json). */
public class TwitchFeature extends Feature {
    public TwitchFeature() {
        super("twitch", "Twitch-Chat", "Chat von JessiTTV ingame als eigenes HUD. H = ein/ausblenden.", Category.CHAT, true);
        JessiConfig c = JessiConfig.get();
        custom(Setting.text("Kanal", () -> JessiConfig.get().channel, v -> {
            JessiConfig k = JessiConfig.get();
            String ch = JessiConfig.normalizeChannel(v);
            if (!ch.isEmpty()) { k.channel = ch; k.save(); }
        }));
        custom(Setting.action("Verbinden", () -> { TwitchChat.clear(); TwitchChat.reconnect(); }));
        custom(Setting.choice("Zeilen", () -> JessiConfig.get().maxLines, v -> save(k -> k.maxLines = v), List.of(5, 8, 10, 12, 15, 20), List.of("5", "8", "10", "12", "15", "20")));
        custom(Setting.choice("Breite", () -> JessiConfig.get().width, v -> save(k -> k.width = v), List.of(180, 220, 260, 320, 380), List.of("180", "220", "260", "320", "380")));
        custom(Setting.choice("Größe", () -> JessiConfig.get().scale, v -> save(k -> k.scale = v), List.of(0.75f, 1.0f, 1.25f, 1.5f), List.of("75 %", "100 %", "125 %", "150 %")));
        custom(Setting.choice("Hintergrund", () -> JessiConfig.get().bgOpacity, v -> save(k -> k.bgOpacity = v), List.of(0, 25, 40, 55, 70, 85), List.of("0 %", "25 %", "40 %", "55 %", "70 %", "85 %")));
        custom(Setting.toggle("Abzeichen", () -> JessiConfig.get().badges, v -> save(k -> k.badges = v)));
        custom(Setting.toggle("Uhrzeit", () -> JessiConfig.get().timestamps, v -> save(k -> k.timestamps = v)));
        custom(Setting.toggle("Ausblenden", () -> JessiConfig.get().fade, v -> save(k -> k.fade = v)));
        custom(Setting.choice("Ausblenden nach", () -> JessiConfig.get().fadeSeconds, v -> save(k -> k.fadeSeconds = v), List.of(10, 20, 30, 60, 120), List.of("10 s", "20 s", "30 s", "60 s", "120 s")));
        custom(Setting.toggle("Subs / Raids", () -> JessiConfig.get().showEvents, v -> save(k -> k.showEvents = v)));
        custom(Setting.toggle("Erwähnungen hervorheben", () -> JessiConfig.get().highlightMentions, v -> save(k -> k.highlightMentions = v)));
        custom(Setting.toggle("Auch im MC-Chat", () -> JessiConfig.get().mirrorToChat, v -> save(k -> k.mirrorToChat = v)));
        custom(Setting.action("Chat leeren", TwitchChat::clear));
    }

    private static void save(java.util.function.Consumer<JessiConfig> f) {
        JessiConfig k = JessiConfig.get();
        f.accept(k);
        k.save();
    }

    @Override public boolean isOn() { return JessiConfig.get().enabled; }

    @Override
    public void setOn(boolean on) {
        JessiConfig k = JessiConfig.get();
        k.enabled = on;
        k.save();
        if (on) TwitchChat.reconnect();
    }
}
