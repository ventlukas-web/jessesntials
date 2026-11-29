package dev.jessentials.hud;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.HudFeature;
import dev.jessentials.core.Ui;
import dev.jessentials.tools.Timers;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.List;

/** Laufende Timer (mit Balken) und die Stoppuhr. Erscheint nur, wenn etwas laeuft. */
public class TimerHud extends HudFeature {
    public TimerHud() {
        super("timers", "Timer & Stoppuhr", "Timer: /timer 5m Name · Stoppuhr: /stopwatch", Category.TOOLS, true, 0.42f, 0.10f);
        action("Fenster öffnen", () -> dev.jessentials.ui.Screens.open(dev.jessentials.ui.TimerScreen::new));
        action("Timer 1 Minute", () -> Timers.add(60, "1 Minute"));
        action("Timer 5 Minuten", () -> Timers.add(300, "5 Minuten"));
        action("Timer 10 Minuten", () -> Timers.add(600, "10 Minuten"));
        action("Timer löschen", Timers::cancelAll);
        action("Stoppuhr Start/Stop", Timers::toggle);
        action("Stoppuhr Runde", Timers::lap);
        action("Stoppuhr Reset", Timers::reset);
    }

    @Override
    public void tick(MinecraftClient mc) { Timers.tick(); }

    @Override
    public boolean listed() { return false; }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        int n = Timers.timers().size() + (Timers.active() ? 1 : 0);
        if (n == 0 && !preview) return null;
        return new int[]{130, Math.max(1, n) * 20 + 6};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        int y = 5;
        long now = System.currentTimeMillis();
        if (Timers.active() || (preview && Timers.timers().isEmpty())) {
            ctx.drawTextWithShadow(tr, "Stoppuhr", 8, y, Gfx.MUTED);
            String t = Timers.fmtMs(Timers.elapsed());
            ctx.drawTextWithShadow(tr, Text.literal(t).styled(s -> s.withBold(true)), w - 6 - tr.getWidth(t) - 1, y, Timers.running() ? Gfx.ACC1 : Gfx.TEXT);
            y += 20;
        }
        List<Timers.Timer> l = Timers.timers();
        for (Timers.Timer t : l) {
            long left = Math.max(0, t.end() - now);
            String name = t.name().length() > 14 ? t.name().substring(0, 13) + "…" : t.name();
            ctx.drawTextWithShadow(tr, name, 8, y, Gfx.MUTED);
            String v = Timers.fmtSec((left + 999) / 1000);
            ctx.drawTextWithShadow(tr, v, w - 6 - tr.getWidth(v), y, left < 10_000 ? Gfx.BAD : Gfx.TEXT);
            Ui.bar(ctx, 8, y + 11, w - 14, 2, t.total() <= 0 ? 0 : left / (float) t.total());
            y += 20;
        }
    }
}
