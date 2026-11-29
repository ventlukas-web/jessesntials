package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.music.Music;
import dev.jessentials.music.Spotify;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.List;
import dev.jessentials.core.Store;

/** Musik-Fenster (Spotify oder Apple Music): links Playlists, rechts Lieder, unten Steuerung. Klick auf ein Lied spielt die Playlist ab dort. */
public class MusicScreen extends JScreen {
    private static int plScroll, trScroll;
    private int rows, listBottom;
    private long lastSeen = -1;

    public MusicScreen(Screen parent) { super("Musik", parent); }

    @Override
    protected void build() {
        if (Music.connected() && Music.hasPlaylists() && Music.playlists().isEmpty()) Music.loadPlaylists();
        // Untere Leiste zuerst planen (Fluss-Layout mit Umbruch), damit die Listen darueber enden
        record B(java.util.function.Supplier<String> label, Runnable act, int w, java.util.function.Supplier<Integer> style) {}
        java.util.List<B> bar = new java.util.ArrayList<>();
        bar.add(new B(Music::name, () -> { Store.put("music", "source", Music.apple() ? 1 : 2); clearAndInit(); }, 82, () -> PLAIN));
        if (Music.apple()) bar.add(new B(() -> "App öffnen", Music::connect, 70, () -> PLAIN));
        if (!Music.apple() && !Music.connected()) bar.add(new B(() -> "Mit Spotify verbinden", Music::connect, 130, () -> ACCENT));
        else if (Music.hasPlaylists()) bar.add(new B(() -> "Neu laden", () -> { Music.loadPlaylists(); if (Music.openPlaylistId() != null) Music.openPlaylist(Music.openPlaylistId()); }, 70, () -> PLAIN));
        bar.add(new B(() -> "⏮", Music::previous, 30, () -> PLAIN));
        bar.add(new B(() -> Music.playing() ? "❚❚" : "▶", Music::toggle, 30, () -> ACCENT));
        bar.add(new B(() -> "⏭", Music::next, 30, () -> PLAIN));
        bar.add(new B(() -> "Leiser", () -> Music.volume(-10), 44, () -> PLAIN));
        bar.add(new B(() -> "Lauter", () -> Music.volume(10), 44, () -> PLAIN));
        bar.add(new B(() -> "Fertig", this::close, 62, () -> ACCENT));
        int left = 14, right = width - 14, gap = 4;
        java.util.List<java.util.List<B>> lines = new java.util.ArrayList<>();
        java.util.List<B> cur = new java.util.ArrayList<>();
        int used = 0;
        for (B x : bar) {
            if (!cur.isEmpty() && left + used + x.w() > right) { lines.add(cur); cur = new java.util.ArrayList<>(); used = 0; }
            cur.add(x); used += x.w() + gap;
        }
        lines.add(cur);
        int barTop = height - 10 - lines.size() * 24;
        int ly = barTop + 2;
        for (java.util.List<B> r : lines) {
            int x = left;
            for (B b0 : r) { button(b0.label(), b0.act(), x, ly, b0.w(), 20, b0.style()); x += b0.w() + gap; }
            ly += 24;
        }
        listBottom = barTop - 24;
        rows = Math.max(3, (listBottom - 40) / 18);
        int colW = (width - 40) / 2;
        int x1 = 14, x2 = 14 + colW + 12, y0 = 40;
        List<Spotify.Playlist> pls = Music.playlists();
        plScroll = Math.max(0, Math.min(plScroll, Math.max(0, pls.size() - rows)));
        for (int i = plScroll; i < Math.min(pls.size(), plScroll + rows); i++) {
            Spotify.Playlist p = pls.get(i);
            button(() -> p.name() + "  (" + p.tracks() + ")", () -> { trScroll = 0; Music.openPlaylist(p.id()); }, x1, y0 + (i - plScroll) * 18, colW, 16,
                () -> p.id().equals(Music.openPlaylistId()) ? ACCENT : PLAIN);
        }
        List<Spotify.Track> trs = Music.tracks();
        trScroll = Math.max(0, Math.min(trScroll, Math.max(0, trs.size() - rows)));
        for (int i = trScroll; i < Math.min(trs.size(), trScroll + rows); i++) {
            final int idx = i;
            Spotify.Track t = trs.get(i);
            button(() -> (idx + 1) + ". " + t.name() + " – " + t.artist(), () -> Music.play(Music.openPlaylistId(), idx), x2, y0 + (i - trScroll) * 18, colW, 16,
                () -> t.name().equals(Music.nowTitle()) ? ACCENT : PLAIN);
        }
        if (pls.size() > rows) {
            button("▲", () -> { plScroll = Math.max(0, plScroll - rows); clearAndInit(); }, x1, listBottom + 2, 40, 16, PLAIN);
            button("▼", () -> { plScroll += rows; clearAndInit(); }, x1 + 44, listBottom + 2, 40, 16, PLAIN);
        }
        if (trs.size() > rows) {
            button("▲", () -> { trScroll = Math.max(0, trScroll - rows); clearAndInit(); }, x2, listBottom + 2, 40, 16, PLAIN);
            button("▼", () -> { trScroll += rows; clearAndInit(); }, x2 + 44, listBottom + 2, 40, 16, PLAIN);
        }
    }

    @Override
    public void tick() {
        super.tick();
        // Wenn Playlists/Lieder nachgeladen wurden: Liste neu aufbauen
        String op = Music.openPlaylistId();
        long sig = Music.playlists().size() * 100003L + Music.tracks().size() + (op == null ? 0 : op.hashCode()) + (Music.apple() ? 7 : 0);
        if (sig != lastSeen) { lastSeen = sig; clearAndInit(); }
    }

    @Override
    protected void background(DrawContext ctx, int mx, int my) { panel(ctx, 4, 4, width - 8, height - 8); }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        logo(ctx, 14, 12);
        ctx.drawText(textRenderer, Music.name(), 14 + logoW() + 8, 12, Gfx.MUTED, false);
        int colW = (width - 40) / 2;
        ctx.drawText(textRenderer, "— PLAYLISTS", 14, 28, Gfx.MUTED, false);
        ctx.drawText(textRenderer, "— LIEDER", 26 + colW, 28, Gfx.MUTED, false);
        // "Jetzt laeuft" oben rechts in der Kopfzeile, gekuerzt – kann nichts ueberdecken
        String now = Music.nowTitle().isEmpty() ? Music.status() : (Music.playing() ? "▶ " : "❚❚ ") + Music.nowTitle() + " – " + Music.nowArtist();
        int nx = 14 + logoW() + 8 + textRenderer.getWidth(Music.name()) + 16;
        String nt = textRenderer.trimToWidth(now, Math.max(0, width - 14 - nx));
        ctx.drawText(textRenderer, nt, width - 14 - textRenderer.getWidth(nt), 12, Gfx.ACC2, false);
        String[] help = null;
        if (Music.apple() && !Music.hasPlaylists()) help = new String[]{
            "Apple Music unter Windows (kein Login nötig):",
            "1. Apple-Music-App (oder iTunes) öffnen und ein Lied starten",
            "2. Hier steuern: Play/Pause, vor, zurück – „Jetzt läuft“ erscheint im HUD",
            "Playlists und Lautstärke bietet die Windows-App nicht an – die gehen in der App selbst.",
            "Am Mac: Playlists, Lieder und Lautstärke direkt hier."};
        else if (Music.apple() && Music.playlists().isEmpty()) help = new String[]{
            "Apple Music am Mac (kein Login nötig):",
            "1. Musik-App öffnen („App öffnen“), dann „Neu laden“",
            "2. Beim ersten Mal fragt macOS, ob Minecraft „Musik“ steuern darf → Erlauben",
            "   (später: Systemeinstellungen → Datenschutz & Sicherheit → Automation)"};
        else if (!Music.apple() && !Music.connected()) help = new String[]{
                "So verbindest du Spotify (einmalig):",
                "1. developer.spotify.com → Dashboard → Create app",
                "2. Redirect URI: " + Spotify.REDIRECT,
                "3. Client-ID im Menü (J → Musik → Musik) eintragen",
                "4. \"Mit Spotify verbinden\" – Browser öffnet sich",
                "Steuerung braucht Spotify Premium, Musik läuft in der Spotify-App."};
        if (help != null) {
            int y = 50;
            for (String l : help) {
                if (y > listBottom - 10) break;
                ctx.drawText(textRenderer, textRenderer.trimToWidth(l, width - 28), 14, y, y == 50 ? Gfx.ACC2 : Gfx.TEXT, false);
                y += 12;
            }
        }
    }
}
