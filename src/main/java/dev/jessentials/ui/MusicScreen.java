package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.music.Spotify;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.List;

/** Spotify-Fenster: links Playlists, rechts Lieder, unten Steuerung. Klick auf ein Lied spielt die Playlist ab dort. */
public class MusicScreen extends JScreen {
    private static int plScroll, trScroll;
    private int rows;
    private long lastSeen = -1;

    public MusicScreen(Screen parent) { super("Spotify", parent); }

    @Override
    protected void build() {
        if (Spotify.connected() && Spotify.playlists.isEmpty()) Spotify.loadPlaylists();
        rows = Math.max(3, (height - 96) / 18);
        int colW = (width - 40) / 2;
        int x1 = 14, x2 = 14 + colW + 12, y0 = 40;
        List<Spotify.Playlist> pls = Spotify.playlists;
        plScroll = Math.max(0, Math.min(plScroll, Math.max(0, pls.size() - rows)));
        for (int i = plScroll; i < Math.min(pls.size(), plScroll + rows); i++) {
            Spotify.Playlist p = pls.get(i);
            button(() -> p.name() + "  (" + p.tracks() + ")", () -> { trScroll = 0; Spotify.openPlaylist(p.id()); }, x1, y0 + (i - plScroll) * 18, colW, 16,
                () -> p.id().equals(Spotify.openPlaylist) ? ACCENT : PLAIN);
        }
        List<Spotify.Track> trs = Spotify.tracks;
        trScroll = Math.max(0, Math.min(trScroll, Math.max(0, trs.size() - rows)));
        for (int i = trScroll; i < Math.min(trs.size(), trScroll + rows); i++) {
            final int idx = i;
            Spotify.Track t = trs.get(i);
            button(() -> (idx + 1) + ". " + t.name() + " – " + t.artist(), () -> Spotify.play(Spotify.openPlaylist, idx), x2, y0 + (i - trScroll) * 18, colW, 16,
                () -> t.name().equals(Spotify.nowTitle) ? ACCENT : PLAIN);
        }
        int by = height - 30;
        if (pls.size() > rows) {
            button("▲", () -> { plScroll = Math.max(0, plScroll - rows); clearAndInit(); }, x1, by - 22, 40, 16, PLAIN);
            button("▼", () -> { plScroll += rows; clearAndInit(); }, x1 + 44, by - 22, 40, 16, PLAIN);
        }
        if (trs.size() > rows) {
            button("▲", () -> { trScroll = Math.max(0, trScroll - rows); clearAndInit(); }, x2, by - 22, 40, 16, PLAIN);
            button("▼", () -> { trScroll += rows; clearAndInit(); }, x2 + 44, by - 22, 40, 16, PLAIN);
        }
        int cx = width / 2;
        button("⏮", Spotify::previous, cx - 70, by, 30, 20, PLAIN);
        button(() -> Spotify.playing ? "❚❚" : "▶", Spotify::toggle, cx - 36, by, 30, 20, () -> ACCENT);
        button("⏭", Spotify::next, cx - 2, by, 30, 20, PLAIN);
        button("−", () -> Spotify.volume(-10), cx + 40, by, 22, 20, PLAIN);
        button("+", () -> Spotify.volume(10), cx + 64, by, 22, 20, PLAIN);
        if (!Spotify.connected()) button("Mit Spotify verbinden", Spotify::login, 14, by, 130, 20, ACCENT);
        else button("Neu laden", () -> { Spotify.loadPlaylists(); if (Spotify.openPlaylist != null) Spotify.openPlaylist(Spotify.openPlaylist); }, 14, by, 80, 20, PLAIN);
        button("Fertig", this::close, width - 76, by, 62, 20, ACCENT);
    }

    @Override
    public void tick() {
        super.tick();
        // Wenn Playlists/Lieder nachgeladen wurden: Liste neu aufbauen
        long sig = Spotify.playlists.size() * 100003L + Spotify.tracks.size() + (Spotify.openPlaylist == null ? 0 : Spotify.openPlaylist.hashCode());
        if (sig != lastSeen) { lastSeen = sig; clearAndInit(); }
    }

    @Override
    protected void background(DrawContext ctx, int mx, int my) { panel(ctx, 4, 4, width - 8, height - 8); }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        logo(ctx, 14, 12);
        ctx.drawText(textRenderer, "Spotify", 14 + textRenderer.getWidth("JESSENTIALS") + 10, 12, Gfx.MUTED, false);
        int colW = (width - 40) / 2;
        ctx.drawText(textRenderer, "— PLAYLISTS", 14, 28, Gfx.MUTED, false);
        ctx.drawText(textRenderer, "— LIEDER", 26 + colW, 28, Gfx.MUTED, false);
        String now = Spotify.nowTitle.isEmpty() ? Spotify.status : (Spotify.playing ? "▶ " : "❚❚ ") + Spotify.nowTitle + " – " + Spotify.nowArtist;
        ctx.drawText(textRenderer, textRenderer.trimToWidth(now, width - 240), width / 2 + 96, height - 24, Gfx.TEXT, false);
        if (!Spotify.connected()) {
            int y = 50;
            for (String l : new String[]{
                "So verbindest du Spotify (einmalig):",
                "1. developer.spotify.com → Dashboard → Create app",
                "2. Redirect URI: " + Spotify.REDIRECT,
                "3. Client-ID im Menü (J → Musik → Spotify) eintragen",
                "4. \"Mit Spotify verbinden\" – Browser öffnet sich",
                "Steuerung braucht Spotify Premium, Musik läuft in der Spotify-App."}) {
                ctx.drawText(textRenderer, l, 14, y, y == 50 ? Gfx.ACC2 : Gfx.TEXT, false);
                y += 12;
            }
        }
    }
}
