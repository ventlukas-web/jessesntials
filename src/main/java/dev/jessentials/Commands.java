package dev.jessentials;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.jessentials.core.Chat;
import dev.jessentials.music.Music;
import dev.jessentials.core.Store;
import dev.jessentials.music.Spotify;
import dev.jessentials.streaming.Advertising;
import dev.jessentials.streaming.Auction;
import dev.jessentials.streaming.Giveaway;
import dev.jessentials.streaming.Payments;
import dev.jessentials.tools.Calc;
import dev.jessentials.tools.LagAnalysis;
import dev.jessentials.tools.Notes;
import dev.jessentials.tools.Screenshot;
import dev.jessentials.tools.Timers;
import dev.jessentials.tools.Waypoints;
import dev.jessentials.ui.CalculatorScreen;
import dev.jessentials.ui.HudEditorScreen;
import dev.jessentials.ui.MenuScreen;
import dev.jessentials.ui.MusicScreen;
import dev.jessentials.ui.SchematicScreen;
import dev.jessentials.ui.Screens;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/** Alle Befehle von Jessentials (nur auf deinem Client). */
final class Commands {
    private Commands() {}

    private static int ok(String msg) { if (msg != null) Chat.info(msg); return 1; }

    static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(literal("jessi")
            .executes(c -> { Screens.open(MenuScreen::new); return 1; })
            .then(literal("hud").executes(c -> { Screens.open(HudEditorScreen::new); return 1; }))
            .then(literal("tasten").executes(c -> { Screens.open(dev.jessentials.ui.KeysScreen::new); return 1; }))
            .then(literal("lag").executes(c -> { LagAnalysis.report(); return 1; }))
            .then(literal("update").executes(c -> { JessiUpdater.checkNow(); return ok("Suche nach Updates … Status im Menü (J)."); }))
            .then(literal("kanal").then(argument("name", StringArgumentType.word()).executes(c -> {
                String ch = JessiConfig.normalizeChannel(StringArgumentType.getString(c, "name"));
                if (ch.isEmpty()) return ok("Ungültiger Kanalname.");
                JessiConfig k = JessiConfig.get();
                k.channel = ch; k.enabled = true; k.save();
                TwitchChat.clear(); TwitchChat.reconnect();
                return ok("Twitch-Chat: verbinde mit " + ch + " …");
            })))
            .then(literal("an").executes(c -> { JessiConfig k = JessiConfig.get(); k.enabled = true; k.save(); Jessentials.hidden = false; TwitchChat.reconnect(); return ok("Twitch-Chat an."); }))
            .then(literal("aus").executes(c -> { JessiConfig k = JessiConfig.get(); k.enabled = false; k.save(); return ok("Twitch-Chat aus."); }))
            .then(literal("leeren").executes(c -> { TwitchChat.clear(); return ok("Twitch-Chat geleert."); })));

        // Auktion (auch als /auktion und /action)
        for (String root : new String[]{"auction", "auktion", "action"}) {
            d.register(literal(root)
                .executes(c -> { Auction.get().status(); return 1; })
                .then(literal("start").then(argument("startgebot", StringArgumentType.word()).then(argument("dauer", StringArgumentType.word())
                    .then(argument("item", StringArgumentType.greedyString()).executes(c -> {
                        long st = Payments.parseAmount(StringArgumentType.getString(c, "startgebot"));
                        int sec = Timers.parseDuration(StringArgumentType.getString(c, "dauer"));
                        return ok(Auction.get().start(StringArgumentType.getString(c, "item"), st, sec));
                    })))))
                .then(literal("end").executes(c -> { Auction.get().finish(false); return 1; }))
                .then(literal("cancel").executes(c -> { Auction.get().finish(true); return 1; }))
                .then(literal("status").executes(c -> { Auction.get().status(); return 1; }))
                .then(literal("pause").executes(c -> { Auction.get().pause(true); return 1; }))
                .then(literal("resume").executes(c -> { Auction.get().pause(false); return 1; }))
                .then(literal("stats").executes(c -> { Auction.get().stats(); return 1; }))
                .then(literal("history").executes(c -> { Auction.get().history(); return 1; }))
                .then(literal("tpa").executes(c -> { Auction.get().tpa(false); return 1; }))
                .then(literal("tpahere").executes(c -> { Auction.get().tpa(true); return 1; }))
                .then(literal("reset").executes(c -> { Auction.get().resetBids(); return 1; }))
                .then(literal("next").executes(c -> ok(Auction.get().startNext())))
                .then(literal("queue")
                    .executes(c -> { var q = Auction.get().queue(); Chat.info("Warteschlange: " + q.size()); for (int k = 0; k < q.size(); k++) Chat.info((k + 1) + ". " + q.get(k).item() + " · " + Payments.fmt(q.get(k).start()) + " · " + Timers.fmtSec(q.get(k).sec())); return 1; })
                    .then(literal("clear").executes(c -> { Auction.get().queue().clear(); Chat.info("Warteschlange geleert."); return 1; }))
                    .then(literal("add").then(argument("startgebot", StringArgumentType.word()).then(argument("dauer", StringArgumentType.word())
                        .then(argument("item", StringArgumentType.greedyString()).executes(c -> {
                            String err = Auction.get().enqueue(StringArgumentType.getString(c, "item"), Payments.parseAmount(StringArgumentType.getString(c, "startgebot")),
                                Timers.parseDuration(StringArgumentType.getString(c, "dauer")), 0, 0);
                            return ok(err);
                        }))))))
                .then(literal("extend").then(argument("sekunden", IntegerArgumentType.integer(1, 3600))
                    .executes(c -> { Auction.get().extend(IntegerArgumentType.getInteger(c, "sekunden")); return 1; }))));
        }

        d.register(literal("giveaway")
            .then(literal("start").then(argument("dauer", StringArgumentType.word()).then(argument("gewinn", StringArgumentType.greedyString()).executes(c ->
                ok(Giveaway.get().start(Timers.parseDuration(StringArgumentType.getString(c, "dauer")), StringArgumentType.getString(c, "gewinn")))))))
            .then(literal("end").executes(c -> { Giveaway.get().draw(); return 1; }))
            .then(literal("reroll").executes(c -> { Giveaway.get().reroll(); return 1; }))
            .then(literal("cancel").executes(c -> { Giveaway.get().cancel(); return 1; }))
            .then(literal("list").executes(c -> { Giveaway.get().list(); return 1; })));

        d.register(literal("werbung").executes(c -> { Advertising.send(); return 1; }));

        d.register(literal("notes").executes(c -> { Screens.open(dev.jessentials.ui.NotesScreen::new); return 1; }));
        d.register(literal("note")
            .executes(c -> { Screens.open(dev.jessentials.ui.NotesScreen::new); return 1; })
            .then(literal("add").then(argument("text", StringArgumentType.greedyString()).executes(c -> {
                Notes.add(StringArgumentType.getString(c, "text")); return ok("Notiz " + Notes.all().size() + " gespeichert.");
            })))
            .then(literal("remove").then(argument("nr", IntegerArgumentType.integer(1)).executes(c ->
                ok(Notes.remove(IntegerArgumentType.getInteger(c, "nr") - 1) ? "Notiz gelöscht." : "Diese Notiz gibt es nicht."))))
            .then(literal("clear").executes(c -> { Notes.clear(); return ok("Alle Notizen gelöscht."); }))
            .then(literal("list").executes(c -> {
                if (Notes.all().isEmpty()) return ok("Keine Notizen.");
                for (int i = 0; i < Notes.all().size(); i++) Chat.info((i + 1) + ". " + Notes.all().get(i));
                return 1;
            })));

        d.register(literal("wp")
            .then(literal("add").then(argument("name", StringArgumentType.word())
                .executes(c -> ok(Waypoints.addHere(MinecraftClient.getInstance(), StringArgumentType.getString(c, "name")) ? "Wegpunkt gesetzt." : "Nicht möglich."))
                .then(argument("x", IntegerArgumentType.integer()).then(argument("y", IntegerArgumentType.integer()).then(argument("z", IntegerArgumentType.integer())
                    .executes(c -> ok(Waypoints.add(MinecraftClient.getInstance(), StringArgumentType.getString(c, "name"),
                        IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "y"), IntegerArgumentType.getInteger(c, "z")) ? "Wegpunkt gesetzt." : "Nicht möglich.")))))))
            .then(literal("remove").then(argument("name", StringArgumentType.word()).executes(c ->
                ok(Waypoints.remove(StringArgumentType.getString(c, "name")) ? "Wegpunkt gelöscht." : "Wegpunkt nicht gefunden."))))
            .then(literal("clear").executes(c -> { Waypoints.clear(); return ok("Alle Wegpunkte gelöscht."); }))
            .then(literal("list").executes(c -> {
                if (Waypoints.all().isEmpty()) return ok("Keine Wegpunkte.");
                for (Waypoints.Wp w : Waypoints.all()) Chat.info(w.name + ": " + w.x + " " + w.y + " " + w.z + " (" + w.dim + ")");
                return 1;
            })));

        d.register(literal("timer")
            .executes(c -> { Screens.open(dev.jessentials.ui.TimerScreen::new); return 1; })
            .then(literal("cancel").executes(c -> ok(Timers.cancelAll() + " Timer gelöscht.")))
            .then(argument("dauer", StringArgumentType.word())
                .executes(c -> timer(StringArgumentType.getString(c, "dauer"), null))
                .then(argument("name", StringArgumentType.greedyString()).executes(c -> timer(StringArgumentType.getString(c, "dauer"), StringArgumentType.getString(c, "name"))))));

        d.register(literal("stopwatch")
            .executes(c -> { Screens.open(dev.jessentials.ui.TimerScreen::new); return 1; })
            .then(literal("toggle").executes(c -> ok(Timers.toggle())))
            .then(literal("start").executes(c -> ok(Timers.start())))
            .then(literal("stop").executes(c -> ok(Timers.stop())))
            .then(literal("lap").executes(c -> ok(Timers.lap())))
            .then(literal("reset").executes(c -> ok(Timers.reset()))));

        d.register(literal("calc")
            .executes(c -> { Screens.open(CalculatorScreen::new); return 1; })
            .then(argument("ausdruck", StringArgumentType.greedyString()).executes(c -> {
                String e = StringArgumentType.getString(c, "ausdruck");
                return ok(e + " = " + Calc.fmt(Calc.eval(e)));
            })));

        d.register(literal("shot").executes(c -> { Screenshot.take(true); return 1; })
            .then(literal("hud").executes(c -> { Screenshot.take(false); return 1; })));

        d.register(literal("schem").executes(c -> { Screens.open(SchematicScreen::new); return 1; }));

        for (String cmd : new String[]{"musik", "music", "spotify", "applemusic"}) {
            final String c0 = cmd;
            d.register(literal(cmd)
                .executes(c -> {
                    if (c0.equals("spotify")) Store.put("music", "source", 1);
                    if (c0.equals("applemusic")) Store.put("music", "source", 2);
                    Screens.open(MusicScreen::new); return 1;
                })
                .then(literal("login").executes(c -> { Music.connect(); return ok(Music.status()); }))
                .then(literal("play").executes(c -> { Music.toggle(); return 1; }))
                .then(literal("pause").executes(c -> { Music.toggle(); return 1; }))
                .then(literal("next").executes(c -> { Music.next(); return 1; }))
                .then(literal("prev").executes(c -> { Music.previous(); return 1; }))
                .then(literal("vol").then(argument("prozent", IntegerArgumentType.integer(0, 100)).executes(c -> {
                    Music.setVolume(IntegerArgumentType.getInteger(c, "prozent")); return 1;
                }))));
        }
    }

    private static int timer(String dur, String name) {
        int sec = Timers.parseDuration(dur);
        if (sec <= 0) return ok("Dauer ungültig, z. B. 90s, 5m oder 1h.");
        Timers.add(sec, name);
        return ok("Timer gestartet: " + (name == null ? Timers.fmtSec(sec) : name + " (" + Timers.fmtSec(sec) + ")"));
    }
}
