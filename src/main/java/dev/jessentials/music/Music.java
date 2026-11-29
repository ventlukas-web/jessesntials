package dev.jessentials.music;

import dev.jessentials.core.Store;

import java.util.List;

/** Ein Zugang fuer beide Dienste: je nach Einstellung Spotify oder Apple Music. */
public final class Music {
    private Music() {}

    public static boolean apple() { return Store.integer("music", "source", 1) == 2; }
    public static String name() { return apple() ? "Apple Music" : "Spotify"; }

    public static boolean connected() { return apple() ? AppleMusic.supported() : Spotify.connected(); }
    public static boolean hasPlaylists() { return !apple() || AppleMusic.hasPlaylists(); }
    public static String status() { return apple() ? AppleMusic.status : Spotify.status; }
    public static List<Spotify.Playlist> playlists() { return apple() ? AppleMusic.playlists : Spotify.playlists; }
    public static List<Spotify.Track> tracks() { return apple() ? AppleMusic.tracks : Spotify.tracks; }
    public static String openPlaylistId() { return apple() ? AppleMusic.openPlaylist : Spotify.openPlaylist; }
    public static String nowTitle() { return apple() ? AppleMusic.nowTitle : Spotify.nowTitle; }
    public static String nowArtist() { return apple() ? AppleMusic.nowArtist : Spotify.nowArtist; }
    public static boolean playing() { return apple() ? AppleMusic.playing : Spotify.playing; }
    public static long duration() { return apple() ? AppleMusic.duration : Spotify.duration; }
    public static long progressNow() { return apple() ? AppleMusic.progressNow() : Spotify.progressNow(); }

    /** Spotify: Login im Browser. Apple Music: App oeffnen. */
    public static void connect() { if (apple()) AppleMusic.open(); else Spotify.login(); }
    public static void loadPlaylists() { if (apple()) AppleMusic.loadPlaylists(); else Spotify.loadPlaylists(); }
    public static void openPlaylist(String id) { if (apple()) AppleMusic.openPlaylist(id); else Spotify.openPlaylist(id); }
    public static void play(String id, int pos) { if (apple()) AppleMusic.play(id, pos); else Spotify.play(id, pos); }
    public static void toggle() { if (apple()) AppleMusic.toggle(); else Spotify.toggle(); }
    public static void next() { if (apple()) AppleMusic.next(); else Spotify.next(); }
    public static void previous() { if (apple()) AppleMusic.previous(); else Spotify.previous(); }
    public static void volume(int d) { if (apple()) AppleMusic.volume(d); else Spotify.volume(d); }
    public static void setVolume(int v) { if (apple()) AppleMusic.setVolume(v); else Spotify.setVolume(v); }
    public static void pollAsync() { if (apple()) AppleMusic.pollAsync(); else if (Spotify.connected()) Spotify.pollAsync(); }
}
