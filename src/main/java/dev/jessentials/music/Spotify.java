package dev.jessentials.music;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import dev.jessentials.core.Store;
import net.minecraft.util.Util;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Spotify Web API (eigene App des Nutzers, Login per PKCE ueber den Browser, kein Passwort in Minecraft).
 * Playlists laden, abspielen, Pause, vor/zurueck, Lautstaerke. Musik laeuft weiter in der Spotify-App (Premium noetig).
 */
public final class Spotify {
    public static final int PORT = 43827;
    public static final String REDIRECT = "http://127.0.0.1:" + PORT + "/callback";
    private static final String SCOPES = "playlist-read-private playlist-read-collaborative user-read-playback-state user-modify-playback-state user-read-currently-playing";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "jessentials-spotify"); t.setDaemon(true); return t; });
    private static final String ID = "music";

    public record Playlist(String id, String name, int tracks) {}
    public record Track(String uri, String name, String artist) {}

    public static volatile String status = "Nicht verbunden.";
    public static volatile List<Playlist> playlists = new ArrayList<>();
    public static volatile List<Track> tracks = new ArrayList<>();
    public static volatile String openPlaylist = null;
    // Jetzt laeuft
    public static volatile String nowTitle = "", nowArtist = "";
    public static volatile boolean playing;
    public static volatile int volume = -1;
    public static volatile long progress, duration, polledAt;

    private static String access;
    private static long accessUntil;
    private static HttpServer server;

    private Spotify() {}

    public static String clientId() { return Store.str(ID, "clientId", "").trim(); }
    private static String refresh() { return Store.str(ID, "refresh", ""); }
    public static boolean connected() { return !refresh().isEmpty(); }

    private static void run(Runnable r) { POOL.execute(() -> { try { r.run(); } catch (Throwable t) { status = "Fehler: " + t.getClass().getSimpleName(); } }); }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    // ---------------------------------------------------------------- Login (PKCE)

    public static void login() {
        String cid = clientId();
        if (cid.isEmpty()) { status = "Erst die Client-ID deiner Spotify-App eintragen."; return; }
        try {
            byte[] rnd = new byte[48];
            new SecureRandom().nextBytes(rnd);
            String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(rnd);
            String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
            String state = Long.toHexString(new SecureRandom().nextLong());
            stopServer();
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
            server.createContext("/callback", ex -> {
                String q = ex.getRequestURI().getRawQuery() == null ? "" : ex.getRequestURI().getRawQuery();
                String code = param(q, "code"), st = param(q, "state");
                boolean ok = code != null && state.equals(st);
                byte[] page = ("<html><body style='font-family:sans-serif;background:#1A1016;color:#FFF0F6;text-align:center;padding-top:80px'>"
                    + (ok ? "<h2>Jessentials ist mit Spotify verbunden.</h2><p>Du kannst dieses Fenster schließen.</p>" : "<h2>Anmeldung abgebrochen.</h2>")
                    + "</body></html>").getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
                ex.sendResponseHeaders(200, page.length);
                try (OutputStream o = ex.getResponseBody()) { o.write(page); }
                if (ok) run(() -> exchange(cid, code, verifier)); else status = "Spotify-Anmeldung abgebrochen.";
                POOL.execute(Spotify::stopServer);
            });
            server.start();
            String url = "https://accounts.spotify.com/authorize?response_type=code&client_id=" + enc(cid) + "&scope=" + enc(SCOPES)
                + "&redirect_uri=" + enc(REDIRECT) + "&state=" + state + "&code_challenge_method=S256&code_challenge=" + challenge;
            Util.getOperatingSystem().open(URI.create(url));
            status = "Browser geöffnet – bei Spotify anmelden.";
        } catch (Exception e) {
            status = "Login nicht möglich (Port " + PORT + " belegt?).";
        }
    }

    private static String param(String q, String key) {
        for (String kv : q.split("&")) {
            int i = kv.indexOf('=');
            if (i > 0 && kv.substring(0, i).equals(key)) return java.net.URLDecoder.decode(kv.substring(i + 1), StandardCharsets.UTF_8);
        }
        return null;
    }

    private static void stopServer() {
        if (server != null) { try { server.stop(0); } catch (Throwable ignored) {} server = null; }
    }

    private static void exchange(String cid, String code, String verifier) {
        JsonObject j = token("grant_type=authorization_code&code=" + enc(code) + "&redirect_uri=" + enc(REDIRECT) + "&client_id=" + enc(cid) + "&code_verifier=" + enc(verifier));
        if (j == null) return;
        if (j.has("refresh_token")) { Store.put(ID, "refresh", j.get("refresh_token").getAsString()); Store.saveNow(); }
        status = "Verbunden.";
        loadPlaylists();
    }

    private static JsonObject token(String body) {
        try {
            HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create("https://accounts.spotify.com/api/token"))
                .header("Content-Type", "application/x-www-form-urlencoded").timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) { status = "Spotify-Login fehlgeschlagen (" + r.statusCode() + ")."; return null; }
            JsonObject j = JsonParser.parseString(r.body()).getAsJsonObject();
            access = j.get("access_token").getAsString();
            accessUntil = System.currentTimeMillis() + (j.has("expires_in") ? j.get("expires_in").getAsLong() * 1000 - 30_000 : 3_000_000);
            if (j.has("refresh_token")) { Store.put(ID, "refresh", j.get("refresh_token").getAsString()); Store.saveNow(); }
            return j;
        } catch (Exception e) {
            status = "Spotify nicht erreichbar.";
            return null;
        }
    }

    private static boolean ensureToken() {
        if (access != null && System.currentTimeMillis() < accessUntil) return true;
        if (!connected() || clientId().isEmpty()) { status = "Nicht verbunden."; return false; }
        return token("grant_type=refresh_token&refresh_token=" + enc(refresh()) + "&client_id=" + enc(clientId())) != null;
    }

    public static void logout() {
        Store.put(ID, "refresh", null); Store.saveNow();
        access = null; playlists = new ArrayList<>(); tracks = new ArrayList<>(); openPlaylist = null;
        status = "Abgemeldet.";
    }

    // ---------------------------------------------------------------- API

    private static HttpResponse<String> api(String method, String path, String json) throws Exception {
        if (!ensureToken()) return null;
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1" + path)).timeout(Duration.ofSeconds(10))
            .header("Authorization", "Bearer " + access);
        HttpRequest.BodyPublisher body = json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json);
        if (json != null) b.header("Content-Type", "application/json");
        b.method(method, body);
        return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void playerResult(HttpResponse<String> r, String ok) {
        if (r == null) return;
        int c = r.statusCode();
        if (c >= 200 && c < 300) status = ok;
        else if (c == 404) status = "Kein aktives Gerät – Spotify-App öffnen und kurz etwas abspielen.";
        else if (c == 403) status = "Steuerung braucht Spotify Premium.";
        else status = "Spotify-Fehler " + c + ".";
    }

    public static void loadPlaylists() {
        run(() -> {
            List<Playlist> l = new ArrayList<>();
            String next = "/me/playlists?limit=50";
            while (next != null && l.size() < 300) {
                HttpResponse<String> r;
                try { r = api("GET", next, null); } catch (Exception e) { status = "Playlists nicht ladbar."; return; }
                if (r == null || r.statusCode() != 200) { status = "Playlists nicht ladbar" + (r == null ? "." : " (" + r.statusCode() + ")."); return; }
                JsonObject j = JsonParser.parseString(r.body()).getAsJsonObject();
                for (JsonElement e : j.getAsJsonArray("items")) {
                    if (e == null || e.isJsonNull()) continue;
                    JsonObject p = e.getAsJsonObject();
                    int n = 0;
                    if (p.has("tracks") && p.get("tracks").isJsonObject() && p.getAsJsonObject("tracks").has("total")) n = p.getAsJsonObject("tracks").get("total").getAsInt();
                    l.add(new Playlist(p.get("id").getAsString(), p.get("name").getAsString(), n));
                }
                next = j.has("next") && !j.get("next").isJsonNull() ? j.get("next").getAsString().replace("https://api.spotify.com/v1", "") : null;
            }
            playlists = l;
            status = l.size() + " Playlists geladen.";
        });
    }

    public static void openPlaylist(String id) {
        openPlaylist = id;
        tracks = new ArrayList<>();
        run(() -> {
            List<Track> l = new ArrayList<>();
            String next = "/playlists/" + id + "/tracks?limit=100&fields=" + enc("items(track(name,uri,artists(name))),next");
            while (next != null && l.size() < 500) {
                HttpResponse<String> r;
                try { r = api("GET", next, null); } catch (Exception e) { status = "Lieder nicht ladbar."; return; }
                if (r == null || r.statusCode() != 200) { status = "Lieder nicht ladbar" + (r == null ? "." : " (" + r.statusCode() + ")."); return; }
                JsonObject j = JsonParser.parseString(r.body()).getAsJsonObject();
                for (JsonElement e : j.getAsJsonArray("items")) {
                    JsonObject it = e.getAsJsonObject();
                    if (!it.has("track") || it.get("track").isJsonNull()) continue;
                    JsonObject t = it.getAsJsonObject("track");
                    if (!t.has("uri") || t.get("uri").isJsonNull()) continue;
                    StringBuilder a = new StringBuilder();
                    if (t.has("artists")) for (JsonElement ar : t.getAsJsonArray("artists")) {
                        if (a.length() > 0) a.append(", ");
                        a.append(ar.getAsJsonObject().get("name").getAsString());
                    }
                    l.add(new Track(t.get("uri").getAsString(), t.get("name").getAsString(), a.toString()));
                }
                next = j.has("next") && !j.get("next").isJsonNull() ? j.get("next").getAsString().replace("https://api.spotify.com/v1", "") : null;
                if (id.equals(openPlaylist)) tracks = new ArrayList<>(l);
            }
            if (id.equals(openPlaylist)) { tracks = l; status = l.size() + " Lieder."; }
        });
    }

    /** Playlist ab Lied position abspielen (-1 = von vorne). */
    public static void play(String playlistId, int position) {
        run(() -> {
            JsonObject b = new JsonObject();
            b.addProperty("context_uri", "spotify:playlist:" + playlistId);
            if (position >= 0) { JsonObject o = new JsonObject(); o.addProperty("position", position); b.add("offset", o); }
            try { playerResult(api("PUT", "/me/player/play", b.toString()), "Spielt."); } catch (Exception e) { status = "Spotify nicht erreichbar."; }
            poll();
        });
    }

    public static void toggle() {
        run(() -> {
            try { playerResult(api("PUT", playing ? "/me/player/pause" : "/me/player/play", playing ? null : "{}"), playing ? "Pausiert." : "Spielt."); }
            catch (Exception e) { status = "Spotify nicht erreichbar."; }
            playing = !playing;
        });
    }

    public static void next() { run(() -> { try { playerResult(api("POST", "/me/player/next", null), "Nächstes Lied."); } catch (Exception ignored) {} poll(); }); }

    public static void previous() { run(() -> { try { playerResult(api("POST", "/me/player/previous", null), "Vorheriges Lied."); } catch (Exception ignored) {} poll(); }); }

    public static void volume(int delta) {
        run(() -> {
            int v = Math.max(0, Math.min(100, (volume < 0 ? 50 : volume) + delta));
            try { playerResult(api("PUT", "/me/player/volume?volume_percent=" + v, null), "Lautstärke " + v + " %"); volume = v; } catch (Exception ignored) {}
        });
    }

    public static void setVolume(int v) { volume(Math.max(0, Math.min(100, v)) - (volume < 0 ? 50 : volume)); }

    /** Aktuellen Wiedergabe-Status holen (vom Feature alle paar Sekunden). */
    public static void poll() {
        if (!connected()) return;
        try {
            HttpResponse<String> r = api("GET", "/me/player", null);
            polledAt = System.currentTimeMillis();
            if (r == null) return;
            if (r.statusCode() == 204 || r.body() == null || r.body().isBlank()) { playing = false; nowTitle = ""; nowArtist = ""; return; }
            if (r.statusCode() != 200) return;
            JsonObject j = JsonParser.parseString(r.body()).getAsJsonObject();
            playing = j.has("is_playing") && j.get("is_playing").getAsBoolean();
            progress = j.has("progress_ms") && !j.get("progress_ms").isJsonNull() ? j.get("progress_ms").getAsLong() : 0;
            if (j.has("device") && j.get("device").isJsonObject() && j.getAsJsonObject("device").has("volume_percent")
                && !j.getAsJsonObject("device").get("volume_percent").isJsonNull()) volume = j.getAsJsonObject("device").get("volume_percent").getAsInt();
            if (j.has("item") && j.get("item").isJsonObject()) {
                JsonObject it = j.getAsJsonObject("item");
                nowTitle = it.has("name") ? it.get("name").getAsString() : "";
                duration = it.has("duration_ms") ? it.get("duration_ms").getAsLong() : 0;
                StringBuilder a = new StringBuilder();
                if (it.has("artists")) for (JsonElement ar : it.getAsJsonArray("artists")) {
                    if (a.length() > 0) a.append(", ");
                    a.append(ar.getAsJsonObject().get("name").getAsString());
                }
                nowArtist = a.toString();
            }
        } catch (Exception ignored) {}
    }

    public static void pollAsync() { run(Spotify::poll); }

    /** Fortschritt jetzt (zwischen zwei Abfragen weitergezaehlt). */
    public static long progressNow() {
        if (!playing) return progress;
        return Math.min(duration, progress + (System.currentTimeMillis() - polledAt));
    }
}
