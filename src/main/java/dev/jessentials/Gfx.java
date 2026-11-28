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

    /** Eckenradius aus den Design-Einstellungen (0 = eckig). */
    public static int R() {
        try { return Math.max(0, Math.min(12, JessiConfig.get().radius)); } catch (Throwable t) { return 4; }
    }

    private static int clampR(int r, int w, int h) { return Math.max(0, Math.min(r, Math.min(w, h) / 2)); }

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
        r = clampR(R(), w, h);   // Radius kommt immer aus der Einstellung "Ecken"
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

    /** Rahmen, folgt dem eingestellten Eckenradius. */
    public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
        int r = clampR(R(), w, h);
        if (r <= 1) {
            c.fill(x, y, x + w, y + 1, col);
            c.fill(x, y + h - 1, x + w, y + h, col);
            c.fill(x, y + 1, x + 1, y + h - 1, col);
            c.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
            return;
        }
        c.fill(x + r, y, x + w - r, y + 1, col);
        c.fill(x + r, y + h - 1, x + w - r, y + h, col);
        c.fill(x, y + r, x + 1, y + h - r, col);
        c.fill(x + w - 1, y + r, x + w, y + h - r, col);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i), next = i + 1 < r ? inset(r, i + 1) : 0;
            int a = Math.min(in, next), b = Math.max(in, next) + 1;
            c.fill(x + a, y + i, x + b, y + i + 1, col);
            c.fill(x + w - b, y + i, x + w - a, y + i + 1, col);
            c.fill(x + a, y + h - 1 - i, x + b, y + h - i, col);
            c.fill(x + w - b, y + h - 1 - i, x + w - a, y + h - i, col);
        }
    }

    /** Waagrechter Verlauf mit abgerundeten Ecken (z. B. Akzent-Knoepfe). */
    public static void roundGrad(DrawContext c, int x, int y, int w, int h, int left, int right) {
        int r = clampR(R(), w, h);
        if (r == 0) { hgrad(c, x, y, x + w, y + h, left, right); return; }
        hgrad(c, x, y + r, x + w, y + h - r, left, right);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            float f0 = in / (float) Math.max(1, w - 1), f1 = (w - in) / (float) Math.max(1, w - 1);
            int l = lerp(left, right, f0), rr = lerp(left, right, f1);
            hgrad(c, x + in, y + i, x + w - in, y + i + 1, l, rr);
            hgrad(c, x + in, y + h - 1 - i, x + w - in, y + h - i, l, rr);
        }
    }

    private static void roundFixed(DrawContext c, int x, int y, int w, int h, int r, int col) {
        r = clampR(r, w, h);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            c.fill(x + in, y + i, x + w - in, y + i + 1, col);
            c.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, col);
        }
        c.fill(x, y + r, x + w, y + h - r, col);
    }

    private static void roundGradFixed(DrawContext c, int x, int y, int w, int h, int r, int left, int right) {
        r = clampR(r, w, h);
        hgrad(c, x, y + r, x + w, y + h - r, left, right);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            hgrad(c, x + in, y + i, x + w - in, y + i + 1, lerp(left, right, in / (float) w), lerp(left, right, (w - in) / (float) w));
            hgrad(c, x + in, y + h - 1 - i, x + w - in, y + h - i, lerp(left, right, in / (float) w), lerp(left, right, (w - in) / (float) w));
        }
    }

    /** Gefuellte Flaeche + Rahmen, beides mit dem eingestellten Radius. */
    public static void box(DrawContext c, int x, int y, int w, int h, int fill, int border) {
        round(c, x, y, w, h, 0, fill);
        if (border != 0) outline(c, x, y, w, h, border);
    }

    /** Senkrechte Akzent-Leiste links, beginnt/endet unterhalb der Rundung. */
    public static void sideBar(DrawContext c, int x, int y, int h, int top, int bottom) {
        int r = clampR(R(), 4, h);
        int pad = Math.max(1, r);
        c.fillGradient(x, y + pad, x + 2, y + h - pad, top, bottom);
    }

    /** Eckiger Schalter im Sunset-Look (16 x 8). */
    public static void toggle(DrawContext c, int x, int y, boolean on) {
        if (R() >= 3) {
            // Pille mit runden Enden und rundem Knopf
            if (on) roundGradFixed(c, x, y, 16, 8, 4, ACC1, ACC2); else roundFixed(c, x, y, 16, 8, 4, OFF);
            roundFixed(c, on ? x + 9 : x + 1, y + 1, 6, 6, 3, on ? TEXT : MUTED);
            return;
        }
        if (on) {
            hgrad(c, x, y, x + 16, y + 8, ACC1, ACC2);
            c.fill(x + 9, y + 1, x + 15, y + 7, TEXT);
        } else {
            c.fill(x, y, x + 16, y + 8, OFF);
            c.fill(x + 1, y + 1, x + 7, y + 7, MUTED);
        }
    }
}
