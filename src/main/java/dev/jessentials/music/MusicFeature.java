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
        super("music", "Spotify", "Playlists ingame abspielen und steuern · /spotify", Category.MUSIC, false, 0.38f, 0.88f);
        custom(Setting.text("Client-ID (Spotify-App)", Spotify::clientId, v -> Store.put("music", "clientId", v.trim())));
        action("Mit Spotify verbinden", Spotify::login);
        action("Playlist-Fenster öffnen", () -> Screens.open(MusicScreen::new));
        action("Play / Pause", Spotify::toggle);
        action("Nächstes Lied", Spotify::next);
        action("Vorheriges Lied", Spotify::previous);
        action("Leiser", () -> Spotify.volume(-10));
        action("Lauter", () -> Spotify.volume(10));
        action("Abmelden", Spotify::logout);
    }

    @Override
    public void tick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        if (Spotify.connected() && now >= nextPoll) { nextPoll = now + 5000; Spotify.pollAsync(); }
    }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        if (Spotify.nowTitle.isEmpty() && !preview) return null;
        return new int[]{170, 36};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        String t = Spotify.nowTitle.isEmpty() ? "Lied" : Spotify.nowTitle, a = Spotify.nowArtist.isEmpty() ? "Künstler" : Spotify.nowArtist;
        ctx.drawTextWithShadow(tr, (Spotify.playing ? "▶ " : "❚❚ ") + tr.trimToWidth(t, w - 26), 8, 5, Gfx.TEXT);
        ctx.drawText(tr, tr.trimToWidth(a, w - 16), 8, 16, Gfx.MUTED, false);
        long d = Math.max(1, Spotify.duration), p = Spotify.progressNow();
        Ui.bar(ctx, 8, 28, w - 50, 2, p / (float) d);
        String time = Timers.fmtSec(p / 1000);
        ctx.drawText(tr, time, w - 6 - tr.getWidth(time), 25, Gfx.MUTED, false);
    }
}
