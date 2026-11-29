package dev.jessentials.core;

import dev.jessentials.JessiConfig;
import dev.jessentials.Jessentials;
import dev.jessentials.TwitchHud;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sorgt dafuer, dass sich nichts ueberdeckt: Vanilla-Bereiche (Hotbar, Chat, Scoreboard), der Twitch-Chat und
 * alle Jessentials-HUDs bekommen eine Flaeche. Liegt ein HUD auf einer belegten Flaeche, rueckt es an die
 * naechste freie Stelle. Vom Nutzer verschobene HUDs haben Vorrang.
 */
public final class Layout {
    private static final int GAP = 3, STEP = 4;
    /** Belegte Flaechen dieses Frames: {x, y, w, h}. */
    private static final List<float[]> OCC = new ArrayList<>();
    /** Zwischenspeicher, damit die Suche nicht jeden Frame laeuft: id -> {wunschX, wunschY, w, h, ergebnisX, ergebnisY, zeit} */
    private static final Map<String, float[]> CACHE = new HashMap<>();
    private static int occHash;

    private Layout() {}

    public static List<float[]> occupied() { return OCC; }

    private static boolean hit(float x, float y, float w, float h, float[] o) {
        return x < o[0] + o[2] + GAP && x + w + GAP > o[0] && y < o[1] + o[3] + GAP && y + h + GAP > o[1];
    }

    public static boolean free(float x, float y, float w, float h) {
        for (float[] o : OCC) if (hit(x, y, w, h, o)) return false;
        return true;
    }

    /** Naechste freie Stelle um (x, y), ringfoermig nach aussen gesucht. */
    public static float[] findFree(float x, float y, float w, float h, int sw, int sh) {
        if (free(x, y, w, h)) return new float[]{x, y};
        int maxR = sw + sh;
        for (int r = STEP; r < maxR; r += STEP) {
            for (int d = -r; d <= r; d += STEP) {
                float[][] c = {{x + d, y - r}, {x + d, y + r}, {x - r, y + d}, {x + r, y + d}};
                for (float[] p : c) {
                    if (p[0] < 0 || p[1] < 0 || p[0] + w > sw || p[1] + h > sh) continue;
                    if (free(p[0], p[1], w, h)) return p;
                }
            }
        }
        return new float[]{x, y};
    }

    /** Position fuer ein HUD bestimmen und die Flaeche als belegt eintragen. */
    /** HUDs duerfen uebereinander liegen (Einstellung in "HUD allgemein", Standard an). */
    public static boolean overlapAllowed() { return Store.bool("hud", "overlap", true); }

    public static float[] resolveFor(HudFeature f, float x, float y, float w, float h, int sw, int sh) {
        // Uebereinander erlaubt: kein HUD weicht aus, jedes bleibt genau an seiner Stelle
        if (overlapAllowed()) {
            OCC.add(new float[]{x, y, w, h});
            return new float[]{x, y};
        }
        float[] c = CACHE.get(f.id);
        long now = System.currentTimeMillis();
        float[] r;
        if (c != null && c[0] == x && c[1] == y && c[2] == w && c[3] == h && c[7] == occHash && now - (long) c[6] < 250
            && free(c[4], c[5], w, h)) {
            r = new float[]{c[4], c[5]};
        } else {
            r = findFree(x, y, w, h, sw, sh);
            CACHE.put(f.id, new float[]{x, y, w, h, r[0], r[1], now, occHash});
        }
        OCC.add(new float[]{r[0], r[1], w, h});
        return r;
    }

    /** Neuer Frame: Vanilla-Bereiche und Twitch-Chat eintragen. */
    public static void begin(DrawContext ctx, MinecraftClient mc, boolean editor) {
        OCC.clear();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        // Hotbar + Leben/Hunger/Ruestung/XP
        OCC.add(new float[]{sw / 2f - 92, sh - 50, 184, 50});
        // Vanilla-Chat unten links (nur wenn er gerade etwas zeigt oder offen ist)
        if (mc.inGameHud != null && (mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen || recentChat(mc))) {
            int cw = Math.min(sw / 2, 320);
            OCC.add(new float[]{0, sh - 50 - 92, cw + 4, 92});
        }
        // Vanilla-Scoreboard rechts (wenn das eigene Scoreboard aus ist)
        float[] sb = vanillaScoreboard(mc, sw, sh);
        if (sb != null) OCC.add(sb);
        // Twitch-Chat (eigenes HUD, hat Vorrang)
        if (JessiConfig.get().enabled && !Jessentials.hidden && TwitchHud.visibleRecently()) OCC.add(new float[]{TwitchHud.bx, TwitchHud.by, TwitchHud.bw, TwitchHud.bh});
        int hsh = 17;
        for (float[] o : OCC) hsh = hsh * 31 + (int) o[0] * 7 + (int) o[1] * 13 + (int) o[2] * 3 + (int) o[3];
        occHash = hsh;
    }

    private static long chatSeen;

    private static boolean recentChat(MinecraftClient mc) {
        return System.currentTimeMillis() - chatSeen < 10_000; // Vanilla blendet Chat-Zeilen nach ~10 s aus
    }

    /** Vom Chat-Event aufgerufen: im Vanilla-Chat ist gerade etwas zu sehen. */
    public static void chatActivity() { chatSeen = System.currentTimeMillis(); }

    private static float[] vanillaScoreboard(MinecraftClient mc, int sw, int sh) {
        if (mc.world == null) return null;
        var sbHud = Features.get(dev.jessentials.hud.ScoreboardHud.class);
        if (sbHud != null && sbHud.isOn()) return null;
        var sb = mc.world.getScoreboard();
        var obj = sb.getObjectiveForSlot(net.minecraft.scoreboard.ScoreboardDisplaySlot.SIDEBAR);
        if (obj == null) return null;
        int n = 0, w = mc.textRenderer.getWidth(obj.getDisplayName());
        for (var e : sb.getScoreboardEntries(obj)) {
            if (e.hidden()) continue;
            if (++n > 15) break;
            var name = net.minecraft.scoreboard.Team.decorateName(sb.getScoreHolderTeam(e.owner()), e.name());
            w = Math.max(w, mc.textRenderer.getWidth(name) + 12 + mc.textRenderer.getWidth(String.valueOf(e.value())));
        }
        float h = (n + 1) * 9 + 2;
        float bottom = sh / 2f + h / 3f;
        return new float[]{sw - w - 4, bottom - h, w + 4, h};
    }
}
