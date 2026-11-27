package dev.jessentials;

import net.minecraft.client.gui.DrawContext;

/**
 * Jessentials-Design: Verlauf aus zwei Theme-Farben auf dunklem Grund (Standard "Jessi": Rosa -> Pfirsich),
 * kantige Karten (kleiner Radius), Verlaufs-Leiste links, eckige Schalter.
 * Bewusst anders als Toasty/Floons (dort: Lila-Blau, voll rund, Wolken-Look).
 */
public final class Gfx {
    // Farben des aktiven Themes (werden pro Frame aus JessiTheme gesetzt)
    public static int ACC1 = 0xFFFF6FB5;
    public static int ACC2 = 0xFFFFB38A;
    public static int BG = 0x1A1016;               // RGB, Alpha kommt von der Einstellung
    public static int PANEL = 0xF21A1016;
    public static int TILE = 0xFF241A20;
    public static int TILE_HOVER = 0xFF30232B;
    public static int OFF = 0xFF3A2E35;
    public static final int LINE = 0x22FFFFFF;
    public static int TEXT = 0xFFFFF0F6;
    public static int MUTED = 0xFFB89AA8;
    private static JessiTheme applied;
    public static final int LIVE = 0xFF3EE08F;
    public static final int WAIT = 0xFFFFC94D;
    public static final int BAD = 0xFFFF5A5A;

    private Gfx() {}

    /** Aktives Theme uebernehmen (billig, nur bei Wechsel wird gerechnet). */
    public static void apply() {
        JessiTheme t = JessiTheme.current();
        if (t.equals(applied)) return;
        applied = t;
        ACC1 = t.acc1(); ACC2 = t.acc2();
        BG = t.bg() & 0xFFFFFF;
        PANEL = 0xF2000000 | BG;
        TILE = lerp(0xFF000000 | BG, 0xFFFFFFFF, 0.06f);
        TILE_HOVER = lerp(0xFF000000 | BG, 0xFFFFFFFF, 0.12f);
        OFF = lerp(0xFF000000 | BG, 0xFFFFFFFF, 0.16f);
        TEXT = t.text(); MUTED = t.muted();
    }

    /** Kennung, damit gecachte Chat-Zeilen beim Theme-Wechsel neu gebaut werden. */
    public static int themeKey() { return applied == null ? 0 : applied.hashCode(); }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
            | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static int alpha(int col, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (col & 0xFFFFFF);
    }

    private static int inset(int r, int i) {
        double dy = r - i - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    /** Rechteck mit kleinem Radius, ohne Ueberlappung (gleichmaessige Transparenz). */
    public static void round(DrawContext c, int x, int y, int w, int h, int r, int col) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            c.fill(x + in, y + i, x + w - in, y + i + 1, col);
            c.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, col);
        }
        c.fill(x, y + r, x + w, y + h - r, col);
    }

    /** Waagrechter Verlauf (Spalte fuer Spalte). */
    public static void hgrad(DrawContext c, int x1, int y1, int x2, int y2, int left, int right) {
        int w = Math.max(1, x2 - x1);
        int step = Math.max(1, w / 48); // hoechstens ~48 Fuellungen pro Verlauf
        for (int i = 0; i < w; i += step) {
            c.fill(x1 + i, y1, x1 + Math.min(w, i + step), y2, lerp(left, right, w <= 1 ? 0 : i / (float) (w - 1)));
        }
    }

    /** Senkrechter Verlauf. */
    public static void vgrad(DrawContext c, int x1, int y1, int x2, int y2, int top, int bottom) {
        c.fillGradient(x1, y1, x2, y2, top, bottom);
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + 1, col);
        c.fill(x, y + h - 1, x + w, y + h, col);
        c.fill(x, y + 1, x + 1, y + h - 1, col);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
    }

    /** Eckiger Schalter im Sunset-Look (16 x 8). */
    public static void toggle(DrawContext c, int x, int y, boolean on) {
        if (on) {
            hgrad(c, x, y, x + 16, y + 8, ACC1, ACC2);
            c.fill(x + 9, y + 1, x + 15, y + 7, TEXT);
        } else {
            c.fill(x, y, x + 16, y + 8, OFF);
            c.fill(x + 1, y + 1, x + 7, y + 7, MUTED);
        }
    }
}
