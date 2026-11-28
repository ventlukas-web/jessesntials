package dev.jessentials.streaming;

import dev.jessentials.Gfx;
import dev.jessentials.TwitchChat;
import dev.jessentials.core.Category;
import dev.jessentials.core.Chat;
import dev.jessentials.core.HudFeature;
import dev.jessentials.core.Notify;
import dev.jessentials.core.Ui;
import dev.jessentials.tools.Timers;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Giveaway ohne Geld: Teilnahme per Stichwort im Spiel-Chat, per /msg an dich oder im Twitch-Chat.
 * Am Ende werden zufaellig Gewinner gezogen (neu ziehen moeglich). Eigenes HUD.
 */
public class Giveaway extends HudFeature {
    private static Giveaway self;
    private boolean active;
    private String prize = "";
    private long end, total;
    private final LinkedHashSet<String> entrants = new LinkedHashSet<>();
    private final List<String> winners = new ArrayList<>();
    private final Random rnd = new Random();
    private static final String NAME = "[A-Za-z0-9_]{3,16}";
    private static final Pattern[] PM = {
        Pattern.compile("^\\[?\\s*(?<p>" + NAME + ")\\s*(?:->|→|»|>>)\\s*(?:me|mir|you|dich|dir|ich)\\s*\\]?\\s*[:»>]?\\s*(?<m>.*)$", Pattern.CASE_INSENSITIVE),
        Pattern.compile("^\\[?\\s*(?:msg|pm|whisper)?\\s*\\]?\\s*(?:from|von)\\s+(?<p>" + NAME + ")\\s*\\]?\\s*[:»>]\\s*(?<m>.*)$", Pattern.CASE_INSENSITIVE),
        Pattern.compile("^(?<p>" + NAME + ") (?:whispers to you|flüstert dir zu|schreibt dir):\\s*(?<m>.*)$", Pattern.CASE_INSENSITIVE)
    };

    public Giveaway() {
        super("giveaway", "Giveaway", "Teilnahme per Stichwort, /msg oder Twitch · /giveaway start 5m Diamanten", Category.STREAM, true, 0.70f, 0.55f);
        self = this;
        text("prize", "Gewinn", "64 Diamanten");
        text("time", "Dauer", "5m");
        text("keyword", "Stichwort", "join");
        ints("winners", "Anzahl Gewinner", 1, List.of(1, 2, 3, 5), List.of("1", "2", "3", "5"));
        action("Giveaway starten", () -> {
            int sec = Timers.parseDuration(s("time", "5m"));
            String err = start(sec, s("prize", "64 Diamanten"));
            if (err != null) Chat.info(err);
        });
        action("Jetzt ziehen", this::draw);
        action("Neu ziehen", this::reroll);
        action("Abbrechen", this::cancel);
        bool("chat", "Teilnahme im Spiel-Chat", true);
        bool("msg", "Teilnahme per /msg", true);
        bool("twitch", "Teilnahme im Twitch-Chat", true);
        bool("announce", "Ansagen im Chat", true);
    }

    public static Giveaway get() { return self; }

    @Override public boolean listed() { return false; }

    private String kw() { return s("keyword", "join").trim().toLowerCase(Locale.ROOT); }

    @Override
    public void init() {
        ClientReceiveMessageEvents.CHAT.register((msg, signed, sender, params, ts) -> {
            if (!active || !b("chat", true) || sender == null) return;
            String text = msg.getString().toLowerCase(Locale.ROOT);
            if (!kw().isEmpty() && text.contains(kw())) MinecraftClient.getInstance().execute(() -> enter(sender.name(), "Chat"));
        });
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (overlay || !active) return;
            String t = msg.getString();
            if (b("msg", true)) for (Pattern p : PM) {
                Matcher m = p.matcher(t.trim());
                if (m.find()) {
                    String body = m.group("m").toLowerCase(Locale.ROOT);
                    if (kw().isEmpty() || body.contains(kw())) { String pl = m.group("p"); MinecraftClient.getInstance().execute(() -> enter(pl, "/msg")); }
                    return;
                }
            }
            // Server ohne signierten Chat: Spieler-Chat kommt als Systemnachricht "<Name> text" oder "Name: text"
            if (b("chat", true) && !kw().isEmpty()) {
                Matcher m = Pattern.compile("^(?:\\[[^\\]]*\\]\\s*)*<?(" + NAME + ")>?\\s*[:»>]?\\s+(.*)$").matcher(t.trim());
                if (m.find() && m.group(2).toLowerCase(Locale.ROOT).contains(kw())) { String pl = m.group(1); MinecraftClient.getInstance().execute(() -> enter(pl, "Chat")); }
            }
        });
        TwitchChat.LISTENERS.add(m -> {
            if (!active || !b("twitch", true) || kw().isEmpty()) return;
            String body = m.text.toLowerCase(Locale.ROOT);
            if (body.contains(kw()) || body.contains("!" + kw())) MinecraftClient.getInstance().execute(() -> enter("twitch:" + m.user, "Twitch"));
        });
    }

    private void say(String s) { if (b("announce", true)) Chat.say(s); else Chat.info(s); }

    private String myName() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player == null ? "mir" : mc.player.getName().getString();
    }

    public String start(int sec, String prize) {
        if (active) return "Es läuft schon ein Giveaway.";
        if (sec < 10) return "Dauer ungültig (mindestens 10 s, z. B. 5m).";
        if (prize == null || prize.isBlank()) return "Gewinn fehlt.";
        this.prize = prize.trim();
        total = sec * 1000L;
        end = System.currentTimeMillis() + total;
        entrants.clear(); winners.clear();
        active = true;
        if (!isOn()) setOn(true);
        List<String> how = new ArrayList<>();
        if (b("chat", true)) how.add("\"" + kw() + "\" in den Chat");
        if (b("msg", true)) how.add("/msg " + myName() + " " + kw());
        if (b("twitch", true)) how.add("!" + kw() + " im Twitch-Chat");
        say("GIVEAWAY: " + this.prize + " | " + Timers.fmtSec(sec) + " | Mitmachen: " + String.join(" oder ", how));
        Notify.push("Giveaway gestartet", this.prize);
        return null;
    }

    private void enter(String name, String via) {
        if (!active || name == null || name.isBlank()) return;
        if (name.equalsIgnoreCase(myName())) return;
        if (entrants.add(name)) Notify.push("Teilnehmer #" + entrants.size(), name.replace("twitch:", "") + " (" + via + ")");
    }

    private static String shown(String n) { return n.startsWith("twitch:") ? n.substring(7) + " (Twitch)" : n; }

    public void draw() {
        if (!active && winners.isEmpty()) { Chat.info("Kein Giveaway aktiv."); return; }
        active = false;
        winners.clear();
        List<String> pool = new ArrayList<>(entrants);
        if (pool.isEmpty()) { say("Giveaway beendet: " + prize + " – keine Teilnehmer."); return; }
        int n = Math.min(i("winners", 1), pool.size());
        for (int k = 0; k < n; k++) winners.add(pool.remove(rnd.nextInt(pool.size())));
        List<String> names = new ArrayList<>();
        for (String w : winners) names.add(shown(w));
        say("GEWINNER " + prize + ": " + String.join(", ", names) + "! (" + entrants.size() + " Teilnehmer)");
        Notify.push("Gewinner!", String.join(", ", names), Gfx.LIVE);
    }

    public void reroll() {
        if (winners.isEmpty()) { Chat.info("Noch keine Gewinner gezogen."); return; }
        List<String> pool = new ArrayList<>(entrants);
        pool.removeAll(winners);
        if (pool.isEmpty()) { Chat.info("Keine weiteren Teilnehmer zum Neu-Ziehen."); return; }
        String w = pool.get(rnd.nextInt(pool.size()));
        winners.add(w);
        say("Neu gezogen für " + prize + ": " + shown(w) + "!");
        Notify.push("Neu gezogen", shown(w), Gfx.LIVE);
    }

    public void cancel() {
        if (!active) { Chat.info("Kein Giveaway aktiv."); return; }
        active = false;
        say("Giveaway abgebrochen: " + prize + ".");
    }

    public void list() {
        List<String> l = new ArrayList<>();
        for (String e : entrants) l.add(shown(e));
        Chat.info(entrants.size() + " Teilnehmer: " + (l.isEmpty() ? "–" : String.join(", ", l)));
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (active && System.currentTimeMillis() >= end) draw();
    }

    // ---------------------------------------------------------------- HUD

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        if (!active && !preview) return null;
        int shown = Math.min(5, entrants.size());
        return new int[]{150, 62 + shown * 10};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        long left = active ? Math.max(0, end - System.currentTimeMillis()) : 180_000;
        Ui.title(ctx, tr, "GIVEAWAY", 8, 5, w - 14);
        ctx.drawTextWithShadow(tr, tr.trimToWidth(active ? prize : "64 Diamanten", w - 16), 8, 19, Gfx.TEXT);
        String t = Timers.fmtSec((left + 999) / 1000);
        ctx.drawTextWithShadow(tr, t, 8, 31, left < 10_000 ? Gfx.BAD : Gfx.ACC1);
        String c = entrants.size() + " Teilnehmer";
        ctx.drawText(tr, c, w - 6 - tr.getWidth(c), 31, Gfx.ACC2, false);
        Ui.bar(ctx, 8, 42, w - 14, 2, total <= 0 ? 1 : left / (float) total);
        ctx.drawText(tr, tr.trimToWidth("Stichwort: " + kw(), w - 16), 8, 48, Gfx.MUTED, false);
        int y = 60;
        List<String> l = new ArrayList<>(entrants);
        for (int k = Math.max(0, l.size() - 5); k < l.size(); k++) {
            ctx.drawText(tr, tr.trimToWidth(shown(l.get(k)), w - 16), 8, y, Gfx.TEXT, false);
            y += 10;
        }
    }
}
