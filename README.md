# Jessentials – by JessiTTV (Fabric 1.21.11)

Twitch-Chat von JessiTTV ingame als eigenes HUD – für HugoSMP. Design "Jessi" (Rosa → Pfirsich), Themes-Tab mit 8 Themes + eigenem Theme. Kein Gambling (HugoSMP-Regel).

- **J** – Einstellungen (Kanal, Größe, Breite, Zeilen, Hintergrund, Ausblenden …), HUD dort mit der Maus verschieben
- **H** – Chat-HUD ein-/ausblenden
- `/jessi` – Einstellungen · `/jessi kanal <name>` · `/jessi an|aus` · `/jessi leeren` · `/jessi update`

**Auto-Update:** Beim Spielstart prüft die Mod das Release "latest" in diesem Repo (SHA-256-Vergleich), lädt die neue Jar und tauscht sie aus – sofort oder beim Beenden. Kopien im Launcher-Ordner (z. B. Norisk) werden mit aktualisiert. Abschaltbar im Menü (J) → Auto-Update. Log: `config/jessentials-update.log`.

Build: GitHub Actions (`.github/workflows/build.yml`) → Jar unter Releases "latest".
