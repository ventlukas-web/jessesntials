package dev.jessentials.streaming;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Chat;
import dev.jessentials.core.HudFeature;
import dev.jessentials.core.Notify;
import dev.jessentials.core.Ui;
import dev.jessentials.tools.Timers;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Auktion ("Action"): Gebote sind Zahlungen an dich, mehrere Zahlungen eines Spielers addieren sich.
 * Countdown-Ansagen, Anti-Snipe, Mindest-Erhoehung, Rueckzahlungs-Liste am Ende und ein eigenes HUD.
 */
public class Auction extends HudFeature {
    private static Auction self;
    private boolean active;
    private String item = "";
    private long startBid, end;
    private final Map<String, Long> bids = new LinkedHashMap<>();
    private String bestName;
    private long best;
    private final boolean[] said = new boolean[4];
    private static final int[] MARKS = {60, 30, 10, 5};
    private final List<String> feed = new ArrayList<>();

    public Auction() {
        super("auction", "Auktion", "Gebote = Zahlungen an dich · /auction start 500k 2m Elytra", Category.STREAM, true, 0.70f, 0.30f);
        self = this;
        text("item", "Item", "Elytra");
        text("start", "Startgebot", "100k");
        text("time", "Dauer", "2m");
        action("Auktion starten", () -> {
            long st = Payments.parseAmount(s("start", "100k"));
            int sec = Timers.parseDuration(s("time", "2m"));
            String err = start(s("item", "Elytra"), st, sec);
            if (err != null) Chat.info(err);
        });
        action("Beenden (Gewinner)", () -> finish(false));
        action("Abbrechen", () -> finish(true));
        action("+30 Sekunden", () -> extend(30));
        bool("announce", "Ansagen im Chat", true);
        bool("countdown", "Countdown 60/30/10/5 s", true);
        bool("antisnipe", "Anti-Snipe", true);
        ints("snipeWindow", "Anti-Snipe Fenster", 10, List.of(5, 10, 15, 20), List.of("5 s", "10 s", "15 s", "20 s"));
        ints("snipeTo", "Anti-Snipe Zeit", 15, List.of(10, 15, 20, 30), List.of("10 s", "15 s", "20 s", "30 s"));
        ints("minRaise", "Mindest-Erhöhung", 0, List.of(0, 1000, 10000, 50000, 100000), List.of("keine", "1k", "10k", "50k", "100k"));
        text("pattern", "Zahlungs-Muster (Regex)", Payments.DEFAULT);
        Payments.pattern = () -> s("pattern", Payments.DEFAULT);
    }

    public static Auction get() { return self; }

    @Override public boolean listed() { return false; }

    @Override
    public void init() { Payments.register((p, a) -> MinecraftClient.getInstance().execute(() -> onPayment(p, a))); }

    private void say(String s) {
        if (b("announce", true)) Chat.say(s);
        else Chat.info(s);
    }

    public String start(String item, long startBid, int sec) {
        if (active) return "Es läuft schon eine Auktion.";
        if (item == null || item.isBlank()) return "Item fehlt.";
        if (startBid < 0) return "Startgebot ungültig (z. B. 500k).";
        if (sec < 10) return "Dauer ungültig (mindestens 10 s, z. B. 2m).";
        this.item = item.trim(); this.startBid = startBid;
        end = System.currentTimeMillis() + sec * 1000L;
        bids.clear(); feed.clear(); best = 0; bestName = null;
        java.util.Arrays.fill(said, false);
        active = true;
        if (!isOn()) setOn(true);
        say("AUKTION: " + this.item + " | Start " + Payments.fmt(startBid) + " | " + Timers.fmtSec(sec) + " | Bieten = /pay an mich (Zahlungen addieren sich)");
        Notify.push("Auktion gestartet", this.item);
        return null;
    }

    public boolean active() { return active; }

    public long nextMin() {
        long raise = i("minRaise", 0);
        return bestName == null ? startBid : best + Math.max(1, raise);
    }

    private void onPayment(String player, long amount) {
        if (!active) return; // keine Auktion: Zahlung wird ignoriert
        long total = bids.merge(player, amount, Long::sum);
        feed.add(0, player + " +" + Payments.fmt(amount));
        while (feed.size() > 4) feed.remove(feed.size() - 1);
        if (total >= nextMin() || (player.equals(bestName) && total > best)) {
            boolean newLeader = !player.equals(bestName);
            best = total; bestName = player;
            if (newLeader) say("Höchstgebot: " + Payments.fmt(total) + " von " + player);
            else Chat.info(player + " erhöht auf " + Payments.fmt(total));
            Notify.push("Neues Gebot", player + " · " + Payments.fmt(total));
            long left = end - System.currentTimeMillis();
            if (b("antisnipe", true) && left < i("snipeWindow", 10) * 1000L) {
                end = System.currentTimeMillis() + i("snipeTo", 15) * 1000L;
                Chat.info("Anti-Snipe: Zeit wieder auf " + i("snipeTo", 15) + " s.");
            }
        } else {
            Chat.info(player + " hat " + Payments.fmt(total) + " geboten – zu wenig (mindestens " + Payments.fmt(nextMin()) + ").");
        }
    }

    public void extend(int sec) {
        if (!active) { Chat.info("Keine Auktion aktiv."); return; }
        end += sec * 1000L;
        Chat.info("Auktion +" + sec + " s.");
    }

    public void finish(boolean cancel) {
        if (!active) { Chat.info("Keine Auktion aktiv."); return; }
        active = false;
        if (cancel) {
            say("Auktion abgebrochen: " + item + ". Alle Gebote werden zurückgezahlt.");
            refunds(null);
            return;
        }
        if (bestName == null) { say("Auktion beendet: " + item + " – keine Gebote."); return; }
        say("VERKAUFT: " + item + " an " + bestName + " für " + Payments.fmt(best) + "!");
        Notify.push("Verkauft!", bestName + " · " + Payments.fmt(best), Gfx.LIVE);
        refunds(bestName);
    }

    /** Liste aller, die zurueckbekommen (mit Klick zum Eintragen von /pay). */
    private void refunds(String winner) {
        boolean any = false;
        for (Map.Entry<String, Long> e : bids.entrySet()) {
            if (e.getKey().equals(winner)) continue;
            any = true;
            String cmd = "/pay " + e.getKey() + " " + e.getValue();
            MutableText t = Text.literal(e.getKey() + " " + Payments.fmt(e.getValue()) + "  ").styled(s -> s.withColor(Gfx.TEXT & 0xFFFFFF))
                .append(Text.literal("[Zurückzahlen]").styled(s -> s.withColor(Gfx.ACC2 & 0xFFFFFF).withBold(true)
                    .withClickEvent(new ClickEvent.SuggestCommand(cmd))
                    .withHoverEvent(new HoverEvent.ShowText(Text.literal(cmd)))));
            Chat.info(t);
        }
        if (any) Chat.info("Klick trägt /pay ein – Enter drückst du selbst.");
    }

    public void status() {
        if (!active) { Chat.info("Keine Auktion aktiv."); return; }
        Chat.info(item + " | noch " + Timers.fmtSec(Math.max(0, (end - System.currentTimeMillis()) / 1000)) + " | Höchstgebot "
            + (bestName == null ? "–" : Payments.fmt(best) + " von " + bestName) + " | " + bids.size() + " Bieter");
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (!active) return;
        long left = (end - System.currentTimeMillis() + 999) / 1000;
        if (b("countdown", true)) for (int k = 0; k < MARKS.length; k++) {
            if (!said[k] && left <= MARKS[k] && left > MARKS[k] - 2) {
                said[k] = true;
                say("Auktion " + item + ": noch " + MARKS[k] + " s! Höchstgebot " + (bestName == null ? Payments.fmt(startBid) + " (Start)" : Payments.fmt(best)));
            }
        }
        if (left <= 0) finish(false);
    }

    // ---------------------------------------------------------------- HUD

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        if (!active && !preview) return null;
        int rows = Math.min(3, bids.size());
        return new int[]{150, 74 + rows * 10 + (feed.isEmpty() ? 0 : 4)};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        String it = active ? item : "Elytra";
        long left = active ? Math.max(0, end - System.currentTimeMillis()) : 90_000;
        long total = active ? Math.max(1, end - System.currentTimeMillis() + 1) : 1;
        Ui.title(ctx, tr, "AUKTION", 8, 5, w - 14);
        ctx.drawTextWithShadow(tr, tr.trimToWidth(it, w - 16), 8, 19, Gfx.TEXT);
        String t = Timers.fmtSec((left + 999) / 1000);
        var big = ctx.getMatrices();
        big.pushMatrix();
        big.translate(8, 31);
        big.scale(2f, 2f);
        ctx.drawTextWithShadow(tr, t, 0, 0, left < 10_000 ? Gfx.BAD : Gfx.ACC1);
        big.popMatrix();
        Ui.bar(ctx, 8, 50, w - 14, 2, Math.min(1f, left / 120_000f));
        String bestTxt = bestName == null ? "Start " + Payments.fmt(active ? startBid : 100_000) : Payments.fmt(best) + " · " + bestName;
        ctx.drawTextWithShadow(tr, tr.trimToWidth(bestTxt, w - 16), 8, 56, Gfx.ACC2);
        ctx.drawText(tr, "nächstes: " + Payments.fmt(active ? nextMin() : 100_000), 8, 66, Gfx.MUTED, false);
        List<Map.Entry<String, Long>> top = new ArrayList<>(bids.entrySet());
        top.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        int y = 78;
        for (int k = 0; k < Math.min(3, top.size()); k++) {
            var e = top.get(k);
            String v = Payments.fmt(e.getValue());
            ctx.drawText(tr, tr.trimToWidth((k + 1) + ". " + e.getKey(), w - 20 - tr.getWidth(v)), 8, y, k == 0 ? Gfx.TEXT : Gfx.MUTED, false);
            ctx.drawText(tr, v, w - 6 - tr.getWidth(v), y, k == 0 ? Gfx.TEXT : Gfx.MUTED, false);
            y += 10;
        }
    }
}
