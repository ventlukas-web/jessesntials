# Jessentials – by JessiTTV (Fabric 1.21.11)

Die Mod von JessiTTV für **HugoSMP**. Eigenes Feature-System, Jessi-Design mit Themes. **Kein Gambling** (HugoSMP-Regel).

**Tasten:** J = Menü · H = Twitch-Chat ein/aus · F9 = Screenshot ohne HUD · (frei belegbar: HUDs verschieben, Fullbright)

| Bereich | Features |
|---|---|
| Chat | Twitch-Chat-HUD für twitch.tv/ichbinesjessi (anonym, Abzeichen, Subs/Raids, Erwähnungen) |
| HUD | Uhrzeit, FPS/Ping, Koordinaten, Keystrokes, Modul-Liste, RAM, Kompass, Armor HUD, Item-Zähler, Wegpunkte, Notizen, eigenes Scoreboard, HUD-Editor |
| Visuals | Fullbright, NoFog, Anti-Leak (Netherite-Blöcke + Chat-Schutz), Luft-Partikel, Jump-Ringe, glänzender Regen, Low-HP-Warnung, Wasserzeichen |
| Stream | Auktion, Giveaway, Werbung (ohne Auto-Werbung) |
| Tools | Rechner, Timer & Stoppuhr, Screenshot-Tool, 3D-Schematic-Vorschau, Lag-Analyse, FPS-Optimierung |
| Musik | Spotify-Playlists ingame (eigene Spotify-App, Premium für Steuerung) |
| Server | Beitreten-Button (HugoSMP / hugosmp.net), Auto-Update |

**Befehle:** `/jessi` · `/jessi hud` · `/jessi lag` · `/jessi kanal <name>` · `/auction start 500k 2m Elytra` (auch `/action`, `/auktion`) · `/auction end|cancel|extend 30|status` · `/giveaway start 5m 64 Diamanten` · `/giveaway end|reroll|cancel|list` · `/werbung` · `/note add <Text>` · `/wp add <Name>` · `/timer 5m Name` · `/stopwatch` · `/calc 5k*3` · `/shot` · `/schem` · `/spotify`

**Auktion:** Gebote sind Zahlungen an dich. Das Zahlungs-Muster (Regex) ist im Menü einstellbar (Stream → Auktion), weil jeder Server die Zahlungs-Nachricht anders schreibt.

**Spotify:** developer.spotify.com → App anlegen → Redirect URI `http://127.0.0.1:43827/callback` → Client-ID im Menü (Musik → Spotify) eintragen → „Mit Spotify verbinden“.

**Auto-Update:** prüft beim Start das Release „latest“ in diesem Repo und tauscht die Jar aus (auch Kopien im Launcher-Ordner, z. B. Norisk). Log: `config/jessentials-update.log`.
