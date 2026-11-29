package dev.jessentials.music;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Apple Music ueber die App auf dem PC, ohne Login und ohne Apple-Entwicklerkonto.
 * macOS: Musik-App per AppleScript (Playlists, Lieder, Steuerung, Lautstaerke).
 * Windows: Apple-Music-App (oder iTunes) ueber die Windows-Mediensteuerung (Jetzt laeuft + Steuerung).
 */
public final class AppleMusic {
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "jessentials-applemusic"); t.setDaemon(true); return t; });
    private static final String OS = System.getProperty("os.name", "").toLowerCase();
    public static final boolean MAC = OS.contains("mac"), WIN = OS.contains("win");

    public static volatile String status = MAC || WIN ? "Apple Music: App öffnen und etwas abspielen." : "Apple Music geht nur unter Windows und macOS.";
    public static volatile List<Spotify.Playlist> playlists = new ArrayList<>();
    public static volatile List<Spotify.Track> tracks = new ArrayList<>();
    public static volatile String openPlaylist = null;
    public static volatile String nowTitle = "", nowArtist = "";
    public static volatile boolean playing;
    public static volatile int volume = -1;
    public static volatile long progress, duration, polledAt;

    private AppleMusic() {}

    public static boolean supported() { return MAC || WIN; }
    /** Playlists gibt es nur am Mac (Windows-App bietet keine Schnittstelle dafuer). */
    public static boolean hasPlaylists() { return MAC; }

    private static void run(Runnable r) { POOL.execute(() -> { try { r.run(); } catch (Throwable t) { status = "Apple Music: Fehler (" + t.getClass().getSimpleName() + ")."; } }); }

    // ---------------------------------------------------------------- macOS: AppleScript

    private static String osa(String script) {
        try {
            Process p = new ProcessBuilder("osascript", "-e", script).redirectErrorStream(false).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String err = new String(p.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor(8, TimeUnit.SECONDS);
            if (p.exitValue() != 0) {
                if (err.contains("-1743") || err.toLowerCase().contains("not authorized"))
                    status = "Erlaube in Systemeinstellungen → Datenschutz → Automation die Steuerung von „Musik“.";
                return null;
            }
            return out.strip();
        } catch (Exception e) { return null; }
    }

    private static final String RUNNING = "if application \"Music\" is running then\ntell application \"Music\"\n";
    private static final String END = "\nend tell\nend if\nreturn \"off\"";

    private static long secMs(String s) {
        try { return (long) (Double.parseDouble(s.trim().replace(',', '.')) * 1000); } catch (Exception e) { return 0; }
    }

    private static boolean idOk(String id) { return id != null && id.matches("[0-9A-Fa-f]{1,32}"); }

    // ---------------------------------------------------------------- Windows: Mediensteuerung (ein dauerhafter PowerShell-Prozess)

    private static final String PS = String.join("\n",
        "$ErrorActionPreference = 'SilentlyContinue'",
        "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8",
        "[Console]::InputEncoding = [System.Text.Encoding]::UTF8",
        "Add-Type -AssemblyName System.Runtime.WindowsRuntime",
        "$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]",
        "function Await($op, [Type]$t) { $task = $asTask.MakeGenericMethod($t).Invoke($null, @($op)); $null = $task.Wait(4000); $task.Result }",
        "$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]",
        "$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]",
        "$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])",
        "while ($true) {",
        "  $l = [Console]::In.ReadLine()",
        "  if ($l -eq $null) { break }",
        "  $out = 'none'",
        "  $s = $mgr.GetSessions() | Where-Object { $_.SourceAppUserModelId -match 'Apple|iTunes' } | Select-Object -First 1",
        "  if ($s -ne $null) {",
        "    switch ($l) {",
        "      'toggle' { $null = Await ($s.TryTogglePlayPauseAsync()) ([bool]); $out = 'ok' }",
        "      'next' { $null = Await ($s.TrySkipNextAsync()) ([bool]); $out = 'ok' }",
        "      'prev' { $null = Await ($s.TrySkipPreviousAsync()) ([bool]); $out = 'ok' }",
        "      default {",
        "        $p = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])",
        "        $st = [int]$s.GetPlaybackInfo().PlaybackStatus",
        "        $tl = $s.GetTimelineProperties()",
        "        $out = 'np' + \"`t\" + $st + \"`t\" + $p.Title + \"`t\" + $p.Artist + \"`t\" + [long]$tl.Position.TotalMilliseconds + \"`t\" + [long]$tl.EndTime.TotalMilliseconds + \"`t\" + $tl.LastUpdatedTime.ToUnixTimeMilliseconds()",
        "      }",
        "    }",
        "  }",
        "  [Console]::Out.WriteLine(($out -replace \"[`r`n]\", ' '))",
        "  [Console]::Out.Flush()",
        "}");

    private static Process ps;
    private static BufferedWriter psIn;
    private static final LinkedBlockingQueue<String> psOut = new LinkedBlockingQueue<>();

    private static synchronized String win(String cmd) {
        try {
            if (ps == null || !ps.isAlive()) {
                Path f = Files.createTempFile("jessentials-applemusic", ".ps1");
                Files.writeString(f, "﻿" + PS, StandardCharsets.UTF_8);
                f.toFile().deleteOnExit();
                ps = new ProcessBuilder("powershell.exe", "-NoProfile", "-NoLogo", "-NonInteractive", "-WindowStyle", "Hidden",
                    "-ExecutionPolicy", "Bypass", "-File", f.toString()).redirectErrorStream(true).start();
                psIn = new BufferedWriter(new OutputStreamWriter(ps.getOutputStream(), StandardCharsets.UTF_8));
                psOut.clear();
                Process mine = ps;
                Thread t = new Thread(() -> {
                    try (BufferedReader r = new BufferedReader(new InputStreamReader(mine.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = r.readLine()) != null) {
                            line = line.replace("﻿", "");
                            if (line.equals("none") || line.equals("ok") || line.startsWith("np\t")) psOut.offer(line);
                        }
                    } catch (Exception ignored) {}
                }, "jessentials-applemusic-ps");
                t.setDaemon(true);
                t.start();
            }
            psOut.clear();
            psIn.write(cmd);
            psIn.newLine();
            psIn.flush();
            // erster Aufruf laedt WinRT, das dauert etwas
            String r = psOut.poll(12, TimeUnit.SECONDS);
            if (r == null) { ps.destroyForcibly(); ps = null; status = "Apple Music: Windows-Mediensteuerung antwortet nicht."; }
            return r;
        } catch (Exception e) {
            if (ps != null) ps.destroyForcibly();
            ps = null;
            status = "Apple Music: PowerShell nicht verfügbar.";
            return null;
        }
    }

    // ---------------------------------------------------------------- gemeinsame Befehle

    /** Apple Music oeffnen. */
    public static void open() {
        run(() -> {
            try {
                if (MAC) new ProcessBuilder("open", "-a", "Music").start();
                else if (WIN) new ProcessBuilder("explorer.exe", "shell:AppsFolder\\AppleInc.AppleMusicWin_nzyj5cx40ttqa!App").start();
                status = "Apple Music wird geöffnet …";
            } catch (Exception e) { status = "Apple Music konnte nicht geöffnet werden."; }
        });
    }

    public static void poll() {
        if (MAC) {
            String r = osa(RUNNING
                + "set s to player state as string\n"
                + "if s is \"stopped\" then return \"stopped\"\n"
                + "set t to current track\n"
                + "return s & tab & (name of t) & tab & (artist of t) & tab & (duration of t) & tab & player position & tab & sound volume" + END);
            polledAt = System.currentTimeMillis();
            if (r == null) return;
            if (r.equals("off")) { playing = false; nowTitle = ""; nowArtist = ""; status = "Apple Music ist nicht geöffnet."; return; }
            if (r.equals("stopped")) { playing = false; nowTitle = ""; nowArtist = ""; status = "Apple Music: nichts läuft."; return; }
            String[] p = r.split("\t", -1);
            if (p.length < 6) return;
            playing = p[0].equals("playing");
            nowTitle = p[1]; nowArtist = p[2];
            duration = secMs(p[3]); progress = secMs(p[4]);
            try { volume = Integer.parseInt(p[5].trim()); } catch (Exception ignored) {}
            status = "Apple Music verbunden.";
        } else if (WIN) {
            String r = win("np");
            long now = System.currentTimeMillis();
            polledAt = now;
            if (r == null) return;
            if (!r.startsWith("np\t")) { playing = false; nowTitle = ""; nowArtist = ""; status = "Apple Music: App öffnen und etwas abspielen."; return; }
            String[] p = r.split("\t", -1);
            if (p.length < 8) return;
            playing = "4".equals(p[1]); // 4 = Playing
            nowTitle = p[2];
            String a = p[3];
            int dash = a.indexOf(" — ");
            nowArtist = dash > 0 ? a.substring(0, dash) : a; // Windows-App meldet "Kuenstler — Album"
            long pos = parseLong(p[4]), end = parseLong(p[5]), upd = parseLong(p[6]);
            duration = end;
            progress = playing && upd > 0 ? Math.min(end, pos + Math.max(0, now - upd)) : pos;
            status = "Apple Music verbunden.";
        }
    }

    private static long parseLong(String s) { try { return Long.parseLong(s.trim()); } catch (Exception e) { return 0; } }

    public static void pollAsync() { run(AppleMusic::poll); }

    public static void toggle() {
        run(() -> {
            if (MAC) osa("tell application \"Music\" to playpause");
            else if (WIN && "none".equals(win("toggle"))) { status = "Apple Music: App öffnen und etwas abspielen."; return; }
            playing = !playing;
            status = playing ? "Spielt." : "Pausiert.";
            poll();
        });
    }

    public static void next() { run(() -> { if (MAC) osa("tell application \"Music\" to next track"); else if (WIN) win("next"); status = "Nächstes Lied."; poll(); }); }

    public static void previous() { run(() -> { if (MAC) osa("tell application \"Music\" to previous track"); else if (WIN) win("prev"); status = "Vorheriges Lied."; poll(); }); }

    public static void setVolume(int v) {
        int vv = Math.max(0, Math.min(100, v));
        run(() -> {
            if (MAC) { osa("tell application \"Music\" to set sound volume to " + vv); volume = vv; status = "Lautstärke " + vv + " %"; }
            else status = "Lautstärke unter Windows bitte in der Apple-Music-App einstellen.";
        });
    }

    public static void volume(int delta) { setVolume((volume < 0 ? 50 : volume) + delta); }

    public static void loadPlaylists() {
        if (!MAC) { status = "Playlists gehen nur am Mac – unter Windows: Steuerung und „Jetzt läuft“."; return; }
        run(() -> {
            String r = osa(RUNNING
                + "set out to \"\"\n"
                + "repeat with p in (every user playlist whose special kind is none)\n"
                + "set out to out & (persistent ID of p) & tab & (name of p) & tab & (count of tracks of p) & linefeed\n"
                + "end repeat\n"
                + "return out" + END);
            if (r == null) { status = "Playlists nicht ladbar."; return; }
            if (r.equals("off")) { status = "Apple Music ist nicht geöffnet."; return; }
            List<Spotify.Playlist> l = new ArrayList<>();
            for (String line : r.split("\\R")) {
                String[] p = line.split("\t", -1);
                if (p.length < 3 || !idOk(p[0])) continue;
                l.add(new Spotify.Playlist(p[0], p[1], (int) parseLong(p[2])));
            }
            playlists = l;
            status = l.size() + " Playlists geladen.";
        });
    }

    public static void openPlaylist(String id) {
        if (!MAC || !idOk(id)) return;
        openPlaylist = id;
        tracks = new ArrayList<>();
        run(() -> {
            String r = osa(RUNNING
                + "set p to (first user playlist whose persistent ID is \"" + id + "\")\n"
                + "set ns to name of every track of p\n"
                + "set ars to artist of every track of p\n"
                + "set out to \"\"\n"
                + "repeat with i from 1 to (count of ns)\n"
                + "if i > 500 then exit repeat\n"
                + "set out to out & (item i of ns) & tab & (item i of ars) & linefeed\n"
                + "end repeat\n"
                + "return out" + END);
            if (r == null || r.equals("off")) { status = "Lieder nicht ladbar."; return; }
            List<Spotify.Track> l = new ArrayList<>();
            for (String line : r.split("\\R")) {
                if (line.isEmpty()) continue;
                String[] p = line.split("\t", -1);
                l.add(new Spotify.Track(String.valueOf(l.size() + 1), p[0], p.length > 1 ? p[1] : ""));
            }
            if (id.equals(openPlaylist)) { tracks = l; status = l.size() + " Lieder."; }
        });
    }

    public static void play(String id, int position) {
        if (!MAC || !idOk(id)) return;
        run(() -> {
            String pl = "(first user playlist whose persistent ID is \"" + id + "\")";
            osa("tell application \"Music\" to play " + (position >= 0 ? "track " + (position + 1) + " of " + pl : pl));
            status = "Spielt.";
            poll();
        });
    }

    public static long progressNow() {
        if (!playing) return progress;
        return Math.min(duration, progress + (System.currentTimeMillis() - polledAt));
    }
}
