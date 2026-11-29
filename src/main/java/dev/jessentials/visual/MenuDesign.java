package dev.jessentials.visual;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Store;
import dev.jessentials.core.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * Jessi-Design fuer Minecraft selbst: Buttons und Slider, Menue-Hintergruende, Hauptmenue-Hintergrund und Ladebildschirm.
 * Die Mixins fragen hier nach, ob etwas umgestylt werden soll, und lassen hier zeichnen.
 */
public class MenuDesign extends Feature {
    private static MenuDesign self;

    public MenuDesign() {
        super("menudesign", "Menü-Design", "Minecraft-Buttons, Menüs, Hauptmenü und Ladebildschirm im Jessi-Design.", Category.VISUALS, true);
        self = this;
        bool("buttons", "Buttons & Slider", true);
        bool("backgrounds", "Menü-Hintergründe", true);
        bool("title", "Hauptmenü-Hintergrund", true);
        bool("splash", "Ladebildschirm", true);
    }

    @Override public boolean listed() { return false; }

    private static boolean on(String key) {
        try { return self != null && self.isOn() && Store.bool(self.id, key, true); } catch (Throwable t) { return false; }
    }

    public static boolean buttons() { return on("buttons"); }
    public static boolean backgrounds() { return on("backgrounds"); }
    public static boolean title() { return on("title"); }
    public static boolean splash() { return on("splash"); }

    // ---------------------------------------------------------------- Buttons

    public static void button(DrawContext ctx, ClickableWidget w, int mx, int my) {
        if (!w.visible) return;
        Gfx.apply();
        MinecraftClient mc = MinecraftClient.getInstance();
        int x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
        boolean hover = w.active && (w.isHovered() || w.isFocused());
        if (!w.active) Gfx.box(ctx, x, y, bw, bh, Gfx.alpha(0xFF000000 | Gfx.BG, 0xC0), Gfx.LINE);
        else Ui.tile(ctx, x, y, bw, bh, hover, false);
        if (hover) Gfx.sideBar(ctx, x + 1, y, bh, Gfx.ACC1, Gfx.ACC2);
        label(ctx, mc.textRenderer, w.getMessage(), x, y, bw, bh, w.active ? Gfx.TEXT : Gfx.alpha(Gfx.MUTED, 0xA0));
    }

    public static void slider(DrawContext ctx, ClickableWidget w, double value, int mx, int my) {
        if (!w.visible) return;
        Gfx.apply();
        MinecraftClient mc = MinecraftClient.getInstance();
        int x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
        boolean hover = w.active && (w.isHovered() || w.isFocused());
        Gfx.box(ctx, x, y, bw, bh, hover ? Gfx.TILE_HOVER : Gfx.TILE, hover ? Gfx.ACC1 : Gfx.LINE);
        double v = Math.max(0, Math.min(1, value));
        int fill = (int) Math.round((bw - 2) * v);
        if (fill > 2) Gfx.roundGrad(ctx, x + 1, y + 1, fill, bh - 2, Gfx.alpha(Gfx.ACC1, 0x90), Gfx.alpha(Gfx.ACC2, 0x90));
        int hx = x + 1 + Math.max(0, Math.min(bw - 8, fill - 3));
        Gfx.round(ctx, hx, y + 2, 6, bh - 4, 0, hover ? 0xFFFFFFFF : Gfx.TEXT);
        label(ctx, mc.textRenderer, w.getMessage(), x, y, bw, bh, w.active ? Gfx.TEXT : Gfx.MUTED);
    }

    private static void label(DrawContext ctx, TextRenderer tr, Text msg, int x, int y, int w, int h, int col) {
        String s = msg.getString();
        if (tr.getWidth(msg) > w - 8) {
            s = tr.trimToWidth(s, w - 14) + "…";
            ctx.drawTextWithShadow(tr, s, x + (w - tr.getWidth(s)) / 2, y + (h - 8) / 2, col);
        } else ctx.drawTextWithShadow(tr, msg, x + (w - tr.getWidth(msg)) / 2, y + (h - 8) / 2, col);
    }

    // ---------------------------------------------------------------- Hintergruende

    /** Ruhiger Jessi-Hintergrund mit langsam treibenden, weichen Lichtflecken. alpha < 255 = ueber der Welt. */
    public static void background(DrawContext ctx, int w, int h, int alpha) {
        Gfx.apply();
        int bg = 0xFF000000 | Gfx.BG;
        int top = Gfx.lerp(bg, Gfx.ACC1, 0.10f), bottom = Gfx.lerp(bg, Gfx.ACC2, 0.16f);
        ctx.fillGradient(0, 0, w, h, Gfx.alpha(top, alpha), Gfx.alpha(bottom, alpha));
        if (alpha < 200) return; // ueber der Welt nur getoent
        double t = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 6; i++) {
            double px = (0.15 + 0.7 * hash(i)) * w + Math.sin(t * 0.07 + i * 1.7) * w * 0.08;
            double py = (0.15 + 0.7 * hash(i + 20)) * h + Math.cos(t * 0.05 + i * 2.3) * h * 0.08;
            float r = (float) (Math.min(w, h) * (0.12 + 0.12 * hash(i + 40)));
            int col = Gfx.lerp(Gfx.ACC1, Gfx.ACC2, (float) hash(i + 60));
            for (int k = 4; k >= 1; k--) disc(ctx, (float) px, (float) py, r * k / 4f, Gfx.alpha(col, 7 + (4 - k) * 3));
        }
        // feine Punkte
        for (int i = 0; i < 160; i++) {
            int px = (int) (hash(i + 1000) * w + Math.sin(t * 0.4 + i) * 3), py = (int) ((hash(i + 2000) * h - t * (4 + 10 * hash(i + 3000))) % h);
            if (py < 0) py += h;
            int col = Gfx.lerp(Gfx.ACC1, Gfx.ACC2, (float) hash(i + 4000));
            if (i % 5 == 0) { // groessere, leuchtende Punkte
                int a = (int) (90 + 70 * Math.sin(t * 1.3 + i));
                ctx.fill(px - 2, py - 1, px + 3, py + 2, Gfx.alpha(col, 30));
                ctx.fill(px - 1, py - 2, px + 2, py + 3, Gfx.alpha(col, 30));
                ctx.fill(px, py, px + 2, py + 2, Gfx.alpha(col, a));
            } else ctx.fill(px, py, px + 1, py + 1, Gfx.alpha(col, 70 + (int) (60 * hash(i + 5000))));
        }
        // Vignette
        int v = Math.max(20, h / 5);
        ctx.fillGradient(0, 0, w, v, 0x66000000, 0x00000000);
        ctx.fillGradient(0, h - v, w, h, 0x00000000, 0x77000000);
    }

    private static double hash(int i) { long x = i * 2654435761L; x ^= x >>> 13; return (x & 0xFFFF) / 65535.0; }

    private static void disc(DrawContext ctx, float cx, float cy, float r, int col) {
        int ri = Math.max(1, Math.round(r)), step = Math.max(1, ri / 40);
        for (int dy = -ri; dy < ri; dy += step) {
            double yy = dy + step / 2.0;
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - yy * yy)));
            if (half > 0) ctx.fill(Math.round(cx) - half, Math.round(cy) + dy, Math.round(cx) + half, Math.round(cy) + dy + step, col);
        }
    }

    // ---------------------------------------------------------------- Ladebildschirm

    /** Ladebildschirm: Hintergrund, grosses Logo, Fortschritt. alpha fuer das Ausblenden am Ende. */
    public static void splash(DrawContext ctx, int w, int h, float progress, float alpha) {
        if (alpha <= 0.01f) return;
        Gfx.apply();
        int a = (int) (255 * Math.max(0, Math.min(1, alpha)));
        int bg = 0xFF000000 | Gfx.BG;
        ctx.fillGradient(0, 0, w, h, Gfx.alpha(Gfx.lerp(bg, Gfx.ACC1, 0.08f), a), Gfx.alpha(Gfx.lerp(bg, Gfx.ACC2, 0.14f), a));
        if (a < 30) return;
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        String name = "JESSENTIALS";
        int tw = tr.getWidth(Text.literal(name).styled(s -> s.withBold(true)));
        float sc = Math.max(2f, Math.min(6f, w * 0.55f / tw));
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(w / 2f, h / 2f - 18);
        m.scale(sc, sc);
        int cx = -tw / 2, n = name.length() - 1;
        for (int i = 0; i < name.length(); i++) {
            Text ch = Text.literal(String.valueOf(name.charAt(i))).styled(s -> s.withBold(true));
            ctx.drawTextWithShadow(tr, ch, cx, -4, Gfx.alpha(Gfx.lerp(Gfx.ACC1, Gfx.ACC2, (float) i / n), a));
            cx += tr.getWidth(ch);
        }
        m.popMatrix();
        String sub = "by JessiTTV";
        ctx.drawTextWithShadow(tr, sub, (w - tr.getWidth(sub)) / 2, (int) (h / 2f - 18 + 6 * sc), Gfx.alpha(Gfx.MUTED, a));
        int bw = Math.min(w - 40, (int) (tw * sc)), bx = (w - bw) / 2, by = (int) (h / 2f - 18 + 6 * sc + 18);
        Gfx.round(ctx, bx, by, bw, 6, 0, Gfx.alpha(0xFFFFFFFF, Math.min(a, 0x22)));
        int fw = Math.round(bw * Math.max(0, Math.min(1, progress)));
        if (fw > 2) Gfx.roundGrad(ctx, bx, by, fw, 6, Gfx.alpha(Gfx.ACC1, a), Gfx.alpha(Gfx.ACC2, a));
    }
}
