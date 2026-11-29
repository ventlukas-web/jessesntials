package dev.jessentials.music;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.HudFeature;
import dev.jessentials.core.Setting;
import dev.jessentials.core.Store;
import dev.jessentials.core.Ui;
import dev.jessentials.tools.Timers;
import dev.jessentials.ui.MusicScreen;
import dev.jessentials.ui.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Spotify-Playlist ingame: Playlist-Fenster (Taste/Befehl) + kleines "Jetzt läuft"-HUD. */
public class MusicFeature extends HudFeature {
    private long nextPoll;

    public MusicFeature() {
        super("music", "Musik", "Spotify oder Apple Music ingame steuern · /musik", Category.MUSIC, false, 0.38f, 0.88f);
        ints("source", "Dienst", 1, java.util.List.of(1, 2), java.util.List.of("Spotify", "Apple Music"));
        action("Musik-Fenster öffnen", () -> Screens.open(MusicScreen::new));
        action("Verbinden / App öffnen", Music::connect);
        action("Play / Pause", Music::toggle);
        action("Nächstes Lied", Music::next);
        action("Vorheriges Lied", Music::previous);
        action("Leiser", () -> Music.volume(-10));
        action("Lauter", () -> Music.volume(10));
        custom(Setting.text("Spotify: Client-ID", Spotify::clientId, v -> Store.put("music", "clientId", v.trim())));
        action("Spotify abmelden", Spotify::logout);
    }

    @Override
    public void tick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        if (Music.connected() && now >= nextPoll) { nextPoll = now + (Music.apple() ? 2000 : 5000); Music.pollAsync(); }
    }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        if (Music.nowTitle().isEmpty() && !preview) return null;
        return new int[]{170, 36};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        String t = Music.nowTitle().isEmpty() ? "Lied" : Music.nowTitle(), a = Music.nowArtist().isEmpty() ? "Künstler" : Music.nowArtist();
        ctx.drawTextWithShadow(tr, (Music.playing() ? "▶ " : "❚❚ ") + tr.trimToWidth(t, w - 26), 8, 5, Gfx.TEXT);
        ctx.drawText(tr, tr.trimToWidth(a, w - 16), 8, 16, Gfx.MUTED, false);
        long d = Math.max(1, Music.duration()), p = Music.progressNow();
        Ui.bar(ctx, 8, 28, w - 50, 2, p / (float) d);
        String time = Timers.fmtSec(p / 1000);
        ctx.drawText(tr, time, w - 6 - tr.getWidth(time), 25, Gfx.MUTED, false);
    }
}
