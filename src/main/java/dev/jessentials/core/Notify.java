package dev.jessentials.core;

import dev.jessentials.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Kleine Hinweis-Karten oben rechts, die reinfahren und nach ein paar Sekunden verschwinden. */
public final class Notify {
    private record Card(String title, String text, int color, long at) {}
    private static final List<Card> CARDS = new ArrayList<>();
    private static final long LIFE = 3600;

    private Notify() {}

    public static synchronized void push(String title, String text) { push(title, text, 0); }

    public static synchronized void push(String title, String text, int color) {
        CARDS.add(new Card(title, text, color, System.currentTimeMillis()));
        while (CARDS.size() > 5) CARDS.remove(0);
    }

    public static synchronized void render(DrawContext ctx, MinecraftClient mc) {
        if (CARDS.isEmpty()) return;
        long now = System.currentTimeMillis();
        CARDS.removeIf(c -> now - c.at > LIFE);
        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int y = 6;
        for (Card c : CARDS) {
            long el = now - c.at;
            float in = Math.min(1f, el / 220f), out = el > LIFE - 300 ? (LIFE - el) / 300f : 1f;
            float ease = 1f - (1f - in) * (1f - in);
            int w = Math.max(tr.getWidth(c.title) , tr.getWidth(c.text)) + 18;
            int h = 26;
            int sh = ctx.getScaledWindowHeight();
            while (y + h < sh - 4 && !Layout.free(sw - 6 - w, y, w, h)) y += 4;   // belegten HUDs ausweichen
            Layout.occupied().add(new float[]{sw - 6 - w, y, w, h});
            int x = (int) (sw - 6 - w + (1f - ease) * (w + 10));
            int a = (int) (255 * Math.max(0, Math.min(1, out)));
            if (a < 10) continue;
            int acc = c.color != 0 ? c.color : Gfx.ACC1;
            Gfx.round(ctx, x, y, w, h, 2, Gfx.alpha(0xFF000000 | Gfx.BG, a * 235 / 255));
            Gfx.sideBar(ctx, x, y, h, Gfx.alpha(acc, a), Gfx.alpha(acc, a));
            ctx.drawTextWithShadow(tr, Text.literal(c.title).styled(s -> s.withBold(true)), x + 8, y + 4, Gfx.alpha(acc, a));
            ctx.drawTextWithShadow(tr, c.text, x + 8, y + 15, Gfx.alpha(Gfx.TEXT, a));
            y += h + 4;
        }
    }
}
