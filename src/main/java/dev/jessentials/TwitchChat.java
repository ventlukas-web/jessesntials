package dev.jessentials;

import net.minecraft.client.MinecraftClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Liest den Twitch-Chat anonym ueber Twitch-IRC (WebSocket). Kein Login, kein Token noetig.
 * Verbindet automatisch neu, wenn die Verbindung abbricht.
 */
public final class TwitchChat {
    public enum Kind { CHAT, ACTION, EVENT, SYSTEM }

    public enum State { OFF, CONNECTING, CONNECTED, ERROR }

    public static final class Msg {
        public final String id, user, text;
        public final int color;
        public final List<String> badges;
        public final Kind kind;
        public final long time;
        public final boolean mention;
        // Zeilen-Cache fuers HUD
        Object cache;
        int cacheKey = Integer.MIN_VALUE;

        Msg(String id, String user, String text, int color, List<String> badges, Kind kind, boolean mention) {
            this.id = id; this.user = user; this.text = text; this.color = color;
            this.badges = badges; this.kind = kind; this.mention = mention;
            this.time = System.currentTimeMillis();
        }
    }

    private static final int MAX_MSGS = 200;
    private static final List<Msg> MSGS = new ArrayList<>();

    private static volatile WebSocket ws;
    private static volatile boolean connecting;
    private static volatile String connectedTo = "";
    private static volatile long lastAttempt;
    public static volatile State state = State.OFF;

    private TwitchChat() {}

    public static void start() {
        ScheduledExecutorService ex = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "jessentials-twitch");
            t.setDaemon(true);
            return t;
        });
        ex.scheduleWithFixedDelay(() -> {
            try { ensure(); } catch (Throwable ignored) {}
        }, 1, 2, TimeUnit.SECONDS);
    }

    // ---------------------------------------------------------------- Nachrichten

    public static synchronized List<Msg> snapshot() {
        return new ArrayList<>(MSGS);
    }

    public static synchronized void clear() {
        MSGS.clear();
    }

    /** Andere Features (z. B. Giveaway) bekommen jede neue Chat-Nachricht. */
    public static final java.util.List<java.util.function.Consumer<Msg>> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static synchronized void add(Msg m) {
        if (m.kind == Kind.CHAT || m.kind == Kind.ACTION) for (var l : LISTENERS) { try { l.accept(m); } catch (Throwable ignored) {} }
        MSGS.add(m);
        while (MSGS.size() > MAX_MSGS) MSGS.remove(0);
        if (JessiConfig.get().mirrorToChat && m.kind != Kind.SYSTEM) {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.execute(() -> {
                if (mc.inGameHud != null) mc.inGameHud.getChatHud().addMessage(TwitchHud.chatLine(m));
            });
        }
    }

    public static void system(String text) {
        add(new Msg("", "", text, 0xFFAAAAAA, List.of(), Kind.SYSTEM, false));
    }

    private static synchronized void removeUser(String login) {
        MSGS.removeIf(m -> m.user.equalsIgnoreCase(login));
    }

    private static synchronized void removeId(String id) {
        if (id == null || id.isEmpty()) return;
        MSGS.removeIf(m -> id.equals(m.id));
    }

    // ---------------------------------------------------------------- Verbindung

    /** Verbindung sofort neu aufbauen (z. B. nach Kanalwechsel). */
    public static void reconnect() {
        close("reconnect");
        lastAttempt = 0;
    }

    private static void close(String why) {
        WebSocket w = ws;
        ws = null;
        connectedTo = "";
        if (w != null) {
            try { w.sendClose(WebSocket.NORMAL_CLOSURE, why); } catch (Exception ignored) {}
            try { w.abort(); } catch (Exception ignored) {}
        }
    }

    private static void ensure() {
        JessiConfig c = JessiConfig.get();
        String ch = JessiConfig.normalizeChannel(c.channel);
        if (!c.enabled || ch.isEmpty()) {
            if (ws != null) close("off");
            state = State.OFF;
            return;
        }
        if (ws != null && !ch.equals(connectedTo)) close("switch");
        if (ws != null || connecting) return;

        long now = System.currentTimeMillis();
        if (now - lastAttempt < 5000) return; // nicht spammen, wenn Twitch nicht erreichbar ist
        lastAttempt = now;

        connecting = true;
        state = State.CONNECTING;
        final String channel = ch;
        HttpClient.newHttpClient().newWebSocketBuilder()
            .buildAsync(URI.create("wss://irc-ws.chat.twitch.tv:443"), new WebSocket.Listener() {
                private final StringBuilder buf = new StringBuilder();

                @Override
                public void onOpen(WebSocket w) {
                    w.sendText("CAP REQ :twitch.tv/tags twitch.tv/commands", true);
                    w.sendText("PASS SCHMOOPIIE", true);
                    w.sendText("NICK justinfan" + (10000 + (int) (Math.random() * 80000)), true);
                    w.sendText("JOIN #" + channel, true);
                    ws = w;
                    connectedTo = channel;
                    connecting = false;
                    w.request(1);
                }

                @Override
                public CompletionStage<?> onText(WebSocket w, CharSequence data, boolean last) {
                    buf.append(data);
                    if (last) {
                        String all = buf.toString();
                        buf.setLength(0);
                        for (String l : all.split("\r?\n")) {
                            if (!l.isEmpty()) {
                                try { handle(w, l, channel); } catch (Exception ignored) {}
                            }
                        }
                    }
                    w.request(1);
                    return null;
                }

                @Override
                public CompletionStage<?> onClose(WebSocket w, int code, String reason) {
                    if (ws == w) {
                        ws = null;
                        state = JessiConfig.get().enabled ? State.CONNECTING : State.OFF;
                    }
                    connecting = false;
                    return null;
                }

                @Override
                public void onError(WebSocket w, Throwable e) {
                    if (ws == w) ws = null;
                    connecting = false;
                    state = State.ERROR;
                }
            }).exceptionally(e -> {
                connecting = false;
                ws = null;
                state = State.ERROR;
                return null;
            });
    }

    // ---------------------------------------------------------------- IRC-Parser

    private static void handle(WebSocket w, String line, String channel) {
        String rest = line;
        String rawTags = "";
        if (rest.startsWith("@")) {
            int sp = rest.indexOf(' ');
            if (sp < 0) return;
            rawTags = rest.substring(1, sp);
            rest = rest.substring(sp + 1);
        }
        String prefix = "";
        if (rest.startsWith(":")) {
            int sp = rest.indexOf(' ');
            if (sp < 0) return;
            prefix = rest.substring(1, sp);
            rest = rest.substring(sp + 1);
        }
        String trailing = null;
        int t = rest.indexOf(" :");
        if (t >= 0) {
            trailing = rest.substring(t + 2);
            rest = rest.substring(0, t);
        } else if (rest.startsWith(":")) {
            trailing = rest.substring(1);
            rest = "";
        }
        String[] params = rest.trim().split(" ");
        String cmd = params.length > 0 ? params[0] : "";
        Map<String, String> tags = parseTags(rawTags);

        switch (cmd) {
            case "PING" -> w.sendText("PONG :" + (trailing == null ? "tmi.twitch.tv" : trailing), true);
            case "JOIN" -> {
                if (prefix.startsWith("justinfan")) {
                    state = State.CONNECTED;
                    system("Verbunden mit twitch.tv/" + channel);
                }
            }
            case "PRIVMSG" -> {
                if (trailing == null) return;
                String login = prefix.contains("!") ? prefix.substring(0, prefix.indexOf('!')) : prefix;
                String user = tags.getOrDefault("display-name", "");
                if (user.isEmpty()) user = login;
                Kind kind = Kind.CHAT;
                String text = trailing;
                if (text.startsWith("\u0001ACTION ")) {
                    kind = Kind.ACTION;
                    text = text.substring(8);
                    if (text.endsWith("\u0001")) text = text.substring(0, text.length() - 1);
                }
                add(new Msg(tags.getOrDefault("id", ""), user, clean(text), nameColor(tags.get("color"), login),
                    badges(tags.get("badges")), kind, isMention(text)));
            }
            case "USERNOTICE" -> {
                if (!JessiConfig.get().showEvents) return;
                String sys = tags.getOrDefault("system-msg", "");
                String txt = sys;
                if (trailing != null && !trailing.isEmpty()) txt = sys.isEmpty() ? trailing : sys + " – " + trailing;
                if (txt.isEmpty()) return;
                String login = tags.getOrDefault("login", "");
                String user = tags.getOrDefault("display-name", login);
                add(new Msg(tags.getOrDefault("id", ""), user, clean(txt), nameColor(tags.get("color"), login),
                    badges(tags.get("badges")), Kind.EVENT, false));
            }
            case "CLEARCHAT" -> {
                if (trailing != null && !trailing.isEmpty()) removeUser(trailing);
                else { clear(); system("Der Chat wurde von einem Moderator geleert."); }
            }
            case "CLEARMSG" -> removeId(tags.get("target-msg-id"));
            case "NOTICE" -> { if (trailing != null) system(clean(trailing)); }
            case "RECONNECT" -> close("server-reconnect");
            default -> { }
        }
    }

    private static Map<String, String> parseTags(String raw) {
        Map<String, String> m = new HashMap<>();
        if (raw == null || raw.isEmpty()) return m;
        for (String kv : raw.split(";")) {
            int eq = kv.indexOf('=');
            if (eq < 0) m.put(kv, "");
            else m.put(kv.substring(0, eq), unescape(kv.substring(eq + 1)));
        }
        return m;
    }

    private static String unescape(String v) {
        if (v.indexOf('\\') < 0) return v;
        StringBuilder sb = new StringBuilder(v.length());
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '\\' && i + 1 < v.length()) {
                char n = v.charAt(++i);
                switch (n) {
                    case 's' -> sb.append(' ');
                    case ':' -> sb.append(';');
                    case '\\' -> sb.append('\\');
                    case 'r', 'n' -> sb.append(' ');
                    default -> sb.append(n);
                }
            } else sb.append(c);
        }
        return sb.toString();
    }

    private static List<String> badges(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String b : raw.split(",")) {
            int sl = b.indexOf('/');
            String name = sl >= 0 ? b.substring(0, sl) : b;
            if (name.equals("founder")) name = "subscriber";
            if (!out.contains(name)) out.add(name);
        }
        return out;
    }

    /** Minecraft-Formatcodes (§) aus Twitch-Text entfernen, damit niemand Farben/Obfuscation reinschmuggelt. */
    private static String clean(String s) {
        return s.replace('§', '?');
    }

    private static boolean isMention(String text) {
        try {
            String name = MinecraftClient.getInstance().getSession().getUsername();
            if (name == null || name.length() < 3) return false;
            return text.toLowerCase().contains(name.toLowerCase());
        } catch (Exception e) {
            return false;
        }
    }

    // Twitch-Standardfarben fuer Nutzer ohne eigene Namensfarbe
    private static final int[] DEFAULT_COLORS = {
        0xFF0000, 0x0000FF, 0x00FF00, 0xB22222, 0xFF7F50, 0x9ACD32, 0xFF4500, 0x2E8B57,
        0xDAA520, 0xD2691E, 0x5F9EA0, 0x1E90FF, 0xFF69B4, 0x8A2BE2, 0x00FF7F
    };

    private static int nameColor(String hex, String login) {
        int rgb;
        try {
            if (hex != null && hex.startsWith("#") && hex.length() == 7) rgb = Integer.parseInt(hex.substring(1), 16);
            else rgb = DEFAULT_COLORS[Math.floorMod(login.hashCode(), DEFAULT_COLORS.length)];
        } catch (Exception e) {
            rgb = 0xFFFFFF;
        }
        // zu dunkle Farben auf dem dunklen HUD aufhellen
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        double lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
        if (lum < 0.45) {
            r = (r + 255) / 2; g = (g + 255) / 2; b = (b + 255) / 2;
        }
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
