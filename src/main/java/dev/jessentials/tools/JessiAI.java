package dev.jessentials.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Notify;
import dev.jessentials.core.Setting;
import dev.jessentials.core.Store;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Jessentials AI: KI-Assistent im Chat (/ai oder /ki) ueber die Claude API mit eigenem API-Key
 * (uebernommen aus dem Toasty Client). Beantwortet allgemeine Fragen und Fragen zu Jessentials.
 * Der Key wird nie angezeigt (Stream-sicher). Netzwerk nur, wenn eine Frage gestellt wird.
 */
public class JessiAI extends Feature {
    static final String NAME = "Jessentials AI";
    private static final String WISSEN = "/assets/jessentials/ai/wissen.txt";
    private static final URI API = URI.create("https://api.anthropic.com/v1/messages");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    static final List<String> MODELS = List.of("claude-haiku-5-5", "claude-sonnet-5-5", "claude-opus-5-5");

    private record Msg(String role, String text) {}
    private static final List<Msg> history = new ArrayList<>();
    private static volatile boolean busy;
    private static String knowledge;
    private static String draft = "", keyDraft = "";

    public JessiAI() {
        super("ai", "Jessentials AI", "KI im Chat (Claude): /ai <Frage> – auch zu allen Jessentials-Features.", Category.TOOLS, true);
        custom(Setting.text("Frage", () -> draft, v -> draft = v));
        action("Fragen", () -> {
            if (draft.isBlank()) return;
            String q = draft; draft = "";
            MinecraftClient.getInstance().setScreen(null);
            ask(q);
        });
        // Key-Feld bleibt leer (Stream-sicher): Einfuegen speichert, angezeigt wird er nie
        custom(Setting.text("API-Key einfügen (wird nie angezeigt)", () -> keyDraft, v -> {
            keyDraft = "";
            if (v != null && v.trim().length() > 20) setKey(v);
        }));
        custom(Setting.action("Key-Status", () -> say(hasKey() ? "API-Key ist gespeichert." : "Noch kein API-Key (console.anthropic.com).")));
        custom(Setting.action("API-Key löschen", () -> setKey("")));
        custom(Setting.choice("Modell", () -> model(), v -> Store.put(id, "model", v), MODELS, List.of("Haiku (schnell)", "Sonnet", "Opus (stark)")));
        action("Neues Gespräch", JessiAI::reset);
        action("Hilfe im Chat", JessiAI::help);
    }

    @Override public boolean listed() { return false; }

    private static String key() { return Store.str("ai", "key", ""); }

    static String model() { return Store.str("ai", "model", "claude-haiku-5-5"); }

    public static boolean hasKey() { return !key().isBlank(); }

    static void setKey(String k) {
        Store.put("ai", "key", k == null ? "" : k.trim());
        Store.saveNow();
        Notify.push(NAME, hasKey() ? "API-Key gespeichert" : "API-Key entfernt");
    }

    static void reset() { history.clear(); say("Neues Gespräch gestartet."); }

    // ---------------------------------------------------------------- Befehle

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        for (String name : new String[]{"ai", "ki"}) {
            d.register(ClientCommandManager.literal(name)
                .executes(c -> { help(); return 1; })
                .then(ClientCommandManager.literal("hilfe").executes(c -> { help(); return 1; }))
                .then(ClientCommandManager.literal("reset").executes(c -> { reset(); return 1; }))
                .then(ClientCommandManager.literal("key").then(ClientCommandManager.argument("key", StringArgumentType.greedyString())
                    .executes(c -> { setKey(StringArgumentType.getString(c, "key")); return 1; })))
                .then(ClientCommandManager.literal("model")
                    .executes(c -> { say("Modell: " + model()); return 1; })
                    .then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(c -> {
                        Store.put("ai", "model", StringArgumentType.getString(c, "name")); say("Modell: " + model()); return 1; })))
                .then(ClientCommandManager.argument("frage", StringArgumentType.greedyString())
                    .executes(c -> { ask(StringArgumentType.getString(c, "frage")); return 1; })));
        }
    }

    static void help() {
        say("Frag mich alles, auch zu Jessentials:");
        line("/ai <Frage>", "Frage stellen (auch /ki)");
        line("/ai reset", "neues Gespräch");
        line("/ai key <key>", "Claude-API-Key setzen (besser im Menü: Tools → Jessentials AI)");
        line("/ai model <name>", "Modell wechseln");
        if (!hasKey()) say("Noch kein API-Key: auf console.anthropic.com erstellen und im Menü einfügen.");
    }

    // ---------------------------------------------------------------- Fragen

    public static void ask(String q) {
        if (!hasKey()) { say("Kein API-Key. Erstelle einen auf console.anthropic.com und füge ihn im Menü ein (Tools → Jessentials AI)."); return; }
        if (busy) { say("Moment, ich denke noch über die letzte Frage nach."); return; }
        busy = true;
        MinecraftClient mc = MinecraftClient.getInstance();
        chat(Text.literal("Du: ").styled(s -> s.withColor(Gfx.MUTED & 0xFFFFFF)).append(Text.literal(q).styled(s -> s.withColor(Gfx.TEXT & 0xFFFFFF))));
        say("denkt nach …");

        history.add(new Msg("user", q));
        trim();

        JsonObject body = new JsonObject();
        body.addProperty("model", model());
        body.addProperty("max_tokens", 600);
        body.addProperty("system", system());
        JsonArray arr = new JsonArray();
        for (Msg m : history) { JsonObject o = new JsonObject(); o.addProperty("role", m.role()); o.addProperty("content", m.text()); arr.add(o); }
        body.add("messages", arr);

        HttpRequest req = HttpRequest.newBuilder(API).timeout(Duration.ofSeconds(60))
            .header("x-api-key", key()).header("anthropic-version", "2023-06-01").header("content-type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8)).build();

        HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).whenComplete((res, err) -> {
            String answer = null, error = null;
            if (err != null) error = "Keine Verbindung zur KI.";
            else {
                try { answer = parse(res); } catch (RuntimeException e) { error = e.getMessage(); }
            }
            final String a = answer, e = error;
            mc.execute(() -> {
                busy = false;
                if (e != null) {
                    if (!history.isEmpty()) history.remove(history.size() - 1);
                    say(e);
                    return;
                }
                history.add(new Msg("assistant", a));
                trim();
                print(a);
            });
        });
    }

    private static String parse(HttpResponse<String> r) {
        JsonObject j;
        try { j = JsonParser.parseString(r.body()).getAsJsonObject(); }
        catch (Exception e) { throw new RuntimeException("Unerwartete Antwort (HTTP " + r.statusCode() + ")"); }
        if (r.statusCode() != 200) {
            if (r.statusCode() == 401) throw new RuntimeException("API-Key ungültig. Im Menü neu einfügen.");
            if (r.statusCode() == 429) throw new RuntimeException("Zu viele Anfragen, kurz warten.");
            String m = "HTTP " + r.statusCode();
            if (j.has("error") && j.getAsJsonObject("error").has("message")) m = j.getAsJsonObject("error").get("message").getAsString();
            throw new RuntimeException(m);
        }
        StringBuilder sb = new StringBuilder();
        for (JsonElement el : j.getAsJsonArray("content")) {
            JsonObject b = el.getAsJsonObject();
            if ("text".equals(b.get("type").getAsString())) sb.append(b.get("text").getAsString());
        }
        return sb.toString().trim();
    }

    private static void trim() {
        while (history.size() > 12) history.remove(0);
        while (!history.isEmpty() && !"user".equals(history.get(0).role())) history.remove(0);
    }

    private static String system() {
        MinecraftClient mc = MinecraftClient.getInstance();
        String player = mc.getSession() != null ? mc.getSession().getUsername() : "unbekannt";
        ServerInfo s = mc.getCurrentServerEntry();
        return "Du bist " + NAME + ", ein KI-Assistent direkt im Minecraft-Chat (Java Edition 1.21.11, Fabric), eingebaut in die Mod Jessentials von JessiTTV.\n"
            + "Du beantwortest allgemeine Fragen zu jedem Thema, besonders zu Minecraft, und Fragen zu Jessentials.\n\n"
            + "Regeln:\n"
            + "- Antworte in der Sprache der Frage, standardmäßig Deutsch, locker und freundlich.\n"
            + "- Kurz halten: meist 1 bis 5 Sätze, die Antwort steht im Minecraft-Chat. Länger nur, wenn ausdrücklich gewünscht.\n"
            + "- Kein Markdown (keine **, #, Tabellen, Codeblöcke). Aufzählungen als einfache Zeilen mit \"- \".\n"
            + "- Du bist kein Programmier-Assistent; bei Code-Wünschen kurz erklären statt lange Programme zu schreiben.\n"
            + "- Erfinde keine Server-Daten (Preise, Ränge, Regeln, Spielerstände, Server-Befehle). Wenn du etwas nicht sicher weißt, sag das.\n"
            + "- Zu Jessentials nur das Wissen unten nutzen. Steht etwas nicht drin, sag ehrlich, dass du es nicht weißt, und verweise auf das Menü (Taste J).\n"
            + "- Keine Tipps zum Cheaten, zum Umgehen von Server-Regeln oder zu Glücksspiel.\n"
            + "- Es kann sein, dass gerade gestreamt wird: nenne nie API-Keys, Passwörter oder private Daten.\n\n"
            + "Spieler: " + player + "\nAktueller Server: " + (s != null ? s.address : "keiner (Einzelspieler oder Menü)") + "\n\n"
            + "=== Jessentials-Wissen ===\n" + knowledge() + "\n=== Ende ===";
    }

    private static String knowledge() {
        if (knowledge != null) return knowledge;
        StringBuilder sb = new StringBuilder();
        try (InputStream in = JessiAI.class.getResourceAsStream(WISSEN)) {
            if (in != null) sb.append(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (Exception ignored) {}
        return knowledge = sb.toString();
    }

    // ---------------------------------------------------------------- Ausgabe

    private static void print(String answer) {
        String clean = answer.replace("**", "").replace("__", "").replace("`", "")
            .replaceAll("(?m)^#{1,6}\\s*", "").replaceAll("(?m)^\\s*[*•]\\s+", "- ").trim();
        boolean first = true;
        for (String l : clean.split("\n")) {
            if (l.isBlank()) continue;
            MutableText t = Text.literal(l).styled(s -> s.withColor(Gfx.TEXT & 0xFFFFFF));
            chat(first ? prefix().append(t) : Text.literal("  ").append(t));
            first = false;
        }
    }

    private static MutableText prefix() {
        Gfx.apply();
        return Text.literal(NAME).styled(s -> s.withColor(Gfx.ACC1 & 0xFFFFFF).withBold(true))
            .append(Text.literal(" » ").styled(s -> s.withColor(Gfx.ACC2 & 0xFFFFFF).withBold(false)));
    }

    private static void say(String s) { chat(prefix().append(Text.literal(s).styled(st -> st.withColor(Gfx.MUTED & 0xFFFFFF)))); }

    private static void line(String cmd, String desc) {
        chat(Text.literal("  " + cmd).styled(s -> s.withColor(Gfx.ACC1 & 0xFFFFFF))
            .append(Text.literal(" – " + desc).styled(s -> s.withColor(Gfx.MUTED & 0xFFFFFF))));
    }

    private static void chat(Text t) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.inGameHud != null) mc.inGameHud.getChatHud().addMessage(t);
    }
}
