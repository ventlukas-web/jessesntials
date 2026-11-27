package dev.jessentials.core;

import dev.jessentials.Gfx;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Zeichen-Bausteine im Jessentials-Design (kantige Karten, Verlaufs-Leiste, Theme-Farben). */
public final class Ui {
    private Ui() {}

    /** HUD-Karte: dunkler Grund (Deckkraft aus HUD-Einstellung), Verlaufs-Leiste links, feiner Rand. */
    public static void card(DrawContext ctx, int x, int y, int w, int h) {
        Gfx.apply();
        int a = Math.round(Store.integer("hud", "bg", 65) * 2.55f);
        Gfx.round(ctx, x, y, w, h, 2, (a << 24) | Gfx.BG);
        Gfx.vgrad(ctx, x, y + 1, x + 2, y + h - 1, Gfx.ACC1, Gfx.ACC2);
    }

    /** Ueberschrift einer Karte: Theme-Farbe, fett, mit feiner Verlaufslinie darunter. */
    public static void title(DrawContext ctx, TextRenderer tr, String t, int x, int y, int w) {
        ctx.drawTextWithShadow(tr, Text.literal(t).styled(s -> s.withBold(true)), x, y, Gfx.ACC1);
        Gfx.hgrad(ctx, x, y + 10, x + w, y + 11, Gfx.alpha(Gfx.ACC1, 0xB0), Gfx.alpha(Gfx.ACC2, 0));
    }

    /** Text mit Farbverlauf (Theme-Farbe 1 -> 2). */
    public static int gradient(DrawContext ctx, TextRenderer tr, String s, int x, int y) {
        int cx = x, n = Math.max(1, s.length() - 1);
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            ctx.drawTextWithShadow(tr, ch, cx, y, Gfx.lerp(Gfx.ACC1, Gfx.ACC2, (float) i / n));
            cx += tr.getWidth(ch);
        }
        return cx - x;
    }

    /** Kleiner Status-Chip (z. B. LIVE). */
    public static int chip(DrawContext ctx, TextRenderer tr, String s, int x, int y, int col) {
        int w = tr.getWidth(s) + 8;
        ctx.fill(x, y, x + w, y + 11, Gfx.alpha(col, 0x40));
        ctx.fill(x, y, x + 1, y + 11, col);
        ctx.drawText(tr, s, x + 5, y + 2, col, false);
        return w;
    }

    /** Kachel-Button im Menue-Look. accent = Verlauf; hover = hellerer Grund + Theme-Rand. */
    public static void tile(DrawContext ctx, int x, int y, int w, int h, boolean hover, boolean accent) {
        if (accent) {
            Gfx.hgrad(ctx, x, y, x + w, y + h, hover ? Gfx.lerp(Gfx.ACC1, 0xFFFFFFFF, 0.15f) : Gfx.ACC1, Gfx.ACC2);
            return;
        }
        ctx.fill(x, y, x + w, y + h, hover ? Gfx.TILE_HOVER : Gfx.TILE);
        Gfx.outline(ctx, x, y, w, h, hover ? Gfx.ACC1 : Gfx.LINE);
    }

    /** Waagrechter Fortschrittsbalken 0..1 im Verlauf. */
    public static void bar(DrawContext ctx, int x, int y, int w, int h, float f) {
        ctx.fill(x, y, x + w, y + h, 0x30FFFFFF);
        int fw = Math.round(w * Math.max(0, Math.min(1, f)));
        if (fw > 0) Gfx.hgrad(ctx, x, y, x + fw, y + h, Gfx.ACC1, Gfx.ACC2);
    }
}
