package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.core.Ui;
import dev.jessentials.tools.Timers;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Timer & Stoppuhr: links die Stoppuhr (gross, Runden), rechts Timer (Schnellwahl, eigene Dauer, laufende Timer). */
public class TimerScreen extends JScreen {
    private TextFieldWidget dur, name;
    private int px, py, pw, ph, half;

    public TimerScreen(Screen parent) { super("Timer & Stoppuhr", parent); }

    @Override
    protected void build() {
        pw = Math.min(460, width - 20); ph = Math.min(280, height - 16);
        px = (width - pw) / 2; py = (height - ph) / 2; half = (pw - 42) / 2;
        int lx = px + 14, rx = px + 28 + half;
        // Stoppuhr
        int sy = py + 92;
        int bw = (half - 8) / 3;
        button(() -> Timers.running() ? "Stopp" : "Start", Timers::toggle, lx, sy, bw, 18, () -> ACCENT);
        button("Runde", Timers::lap, lx + bw + 4, sy, bw, 18, PLAIN);
        button("Reset", Timers::reset, lx + 2 * (bw + 4), sy, half - 2 * (bw + 4), 18, PLAIN);
        // Timer
        int ty = py + 44, qb = (half - 12) / 4;
        int[] q = {60, 300, 600, 1800};
        String[] ql = {"1 min", "5 min", "10 min", "30 min"};
        for (int i = 0; i < 4; i++) {
            final int sec = q[i]; final String l = ql[i];
            button(l, () -> Timers.add(sec, l), rx + i * (qb + 4), ty, qb, 18, PLAIN);
        }
        dur = field(rx, ty + 24, 52, 18, "", 10, null);
        dur.setPlaceholder(Text.literal("2m30s"));
        name = field(rx + 56, ty + 24, half - 56 - 54, 18, "", 40, null);
        name.setPlaceholder(Text.literal("Name"));
        button("Start", () -> {
            int s = Timers.parseDuration(dur.getText());
            if (s > 0) { Timers.add(s, name.getText()); dur.setText(""); name.setText(""); }
        }, rx + half - 50, ty + 24, 50, 18, ACCENT);
        button("Alle Timer löschen", Timers::cancelAll, rx, py + ph - 26, half, 18, PLAIN);
        button("Fertig", this::close, lx, py + ph - 26, half, 18, ACCENT);
    }

    @Override
    protected void background(DrawContext ctx, int mx, int my) {
        panel(ctx, px, py, pw, ph);
        ctx.fill(px + 21 + half, py + 30, px + 22 + half, py + ph - 32, Gfx.LINE);
    }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        logo(ctx, px + 14, py + 10);
        ctx.drawText(textRenderer, "Timer & Stoppuhr", px + 14 + logoW() + 8, py + 10, Gfx.MUTED, false);
        int lx = px + 14, rx = px + 28 + half;
        ctx.drawText(textRenderer, "— STOPPUHR", lx, py + 30, Gfx.MUTED, false);
        ctx.drawText(textRenderer, "— TIMER", rx, py + 30, Gfx.MUTED, false);
        // grosse Stoppuhr-Anzeige
        String t = Timers.fmtMs(Timers.elapsed());
        int tw = textRenderer.getWidth(Text.literal(t).styled(s -> s.withBold(true)));
        float sc = Math.min(3f, (half - 4) / (float) Math.max(1, tw));
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(lx + half / 2f, py + 66);
        m.scale(sc, sc);
        ctx.drawTextWithShadow(textRenderer, Text.literal(t).styled(s -> s.withBold(true)), -tw / 2, -4, Timers.running() ? Gfx.ACC1 : Gfx.TEXT);
        m.popMatrix();
        // Runden
        List<Long> laps = Timers.laps();
        int y = py + 118, maxY = py + ph - 34;
        for (int i = laps.size() - 1; i >= 0 && y + 10 <= maxY; i--) {
            String l = "Runde " + (i + 1);
            String v = Timers.fmtMs(laps.get(i) - (i > 0 ? laps.get(i - 1) : 0)) + "  (" + Timers.fmtMs(laps.get(i)) + ")";
            ctx.drawText(textRenderer, l, lx, y, Gfx.MUTED, false);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(v, half - 60), lx + half - textRenderer.getWidth(textRenderer.trimToWidth(v, half - 60)), y, Gfx.TEXT, false);
            y += 11;
        }
        // laufende Timer
        long now = System.currentTimeMillis();
        int ty = py + 94;
        List<Timers.Timer> ts = Timers.timers();
        if (ts.isEmpty()) ctx.drawText(textRenderer, "Kein Timer aktiv.", rx, ty, Gfx.MUTED, false);
        for (Timers.Timer tm : ts) {
            if (ty + 18 > maxY) break;
            long left = Math.max(0, tm.end() - now);
            String v = Timers.fmtSec((left + 999) / 1000);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(tm.name(), half - textRenderer.getWidth(v) - 8), rx, ty, Gfx.TEXT, false);
            ctx.drawText(textRenderer, v, rx + half - textRenderer.getWidth(v), ty, left < 10_000 ? Gfx.BAD : Gfx.ACC2, false);
            Ui.bar(ctx, rx, ty + 10, half, 2, tm.total() <= 0 ? 0 : left / (float) tm.total());
            ty += 18;
        }
    }
}
