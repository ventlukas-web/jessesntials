package dev.jessentials.streaming;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Erkennt eingehende Zahlungen im Chat und meldet sie an die Auktion.
 * Zwei Muster gleichzeitig: WindSMP (englisch) und HugoSMP (deutsch). Beide tolerieren Server-Praefixe
 * ("[Pay] ", "Wind » "), Sonderzeichen vor dem Namen und Bedrock-Namen mit fuehrendem Punkt.
 */
public final class Payments {
    /** WindSMP: "You received $1,500 from Name" */
    public static final String DEFAULT = "^(?:[A-Za-z]{2,12}\\s*[»>:|\\-]+\\s*)?(?:\\[[^\\]]{1,20}\\]\\s*)?You received \\$(?<amount>[0-9][0-9.,]*)\\s*(?<suffix>[KkMmBbTt]?) from [^A-Za-z0-9_.]*(?<player>\\.?[A-Za-z0-9_]{1,16})";
    /** HugoSMP: "Du hast $1.500 von Name erhalten" (deutsch: Punkt = Tausender, Komma = Dezimal) */
    public static final String DEFAULT_DE = "^(?:[A-Za-z]{2,12}\\s*[»>:|\\-]+\\s*)?(?:\\[[^\\]]{1,20}\\]\\s*)?Du hast \\$(?<amount>[0-9][0-9.,]*)\\s*(?<suffix>[KkMmBbTt]?) von [^A-Za-z0-9_.]*(?<player>\\.?[A-Za-z0-9_]{1,16}) erhalten";

    private static Pattern c1, c2;
    private static String f1, f2;
    private static BiConsumer<String, Long> target;
    private static String lastLine = "";
    private static long lastAt;
    public static Supplier<String> pattern = () -> DEFAULT;
    public static Supplier<String> patternDe = () -> DEFAULT_DE;

    private Payments() {}

    public static void register(BiConsumer<String, Long> onPayment) {
        target = onPayment;
        // Server schicken Zahlungen mal als System-, mal als Chat-Nachricht: beides abhoeren, Doppelte filtern
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) check(msg.getString()); });
        ClientReceiveMessageEvents.CHAT.register((msg, sig, sender, params, ts) -> check(msg.getString()));
    }

    private static Pattern compile(String src, boolean de) {
        try {
            if (de) { if (c2 == null || !src.equals(f2)) { c2 = Pattern.compile(src, Pattern.CASE_INSENSITIVE); f2 = src; } return c2; }
            if (c1 == null || !src.equals(f1)) { c1 = Pattern.compile(src, Pattern.CASE_INSENSITIVE); f1 = src; }
            return c1;
        } catch (Exception e) { return null; }
    }

    private static void check(String raw) {
        if (target == null || raw == null) return;
        String text = raw.replaceAll("§.", "").replace('\u00A0', ' ').trim();
        long now = System.currentTimeMillis();
        if (text.equals(lastLine) && now - lastAt < 400) return; // gleiche Zeile doppelt (GAME + CHAT)
        for (int k = 0; k < 2; k++) {
            boolean de = k == 1;
            Pattern p = compile((de ? patternDe : pattern).get(), de);
            if (p == null) continue;
            Matcher m = p.matcher(text);
            if (!m.find()) continue;
            try {
                String suf;
                try { suf = m.group("suffix"); } catch (Exception e) { suf = ""; }
                long amount = parse(m.group("amount"), suf, de);
                if (amount <= 0) continue;
                lastLine = text; lastAt = now;
                target.accept(m.group("player"), amount);
                return;
            } catch (Exception ignored) {}
        }
    }

    /**
     * Zahl + Kuerzel -> Betrag. Englisch: Komma = Tausender, Punkt = Dezimal. Deutsch: Punkt = Tausender, Komma = Dezimal.
     * Mit Kuerzel (k/m/b/t) zaehlt ein einzelnes Trennzeichen mit 1-2 Nachkommastellen immer als Dezimal ("2.5M", "1,5k").
     */
    public static long parse(String num, String suffix, boolean german) {
        String n = num.replaceAll("[.,]$", "");
        boolean hasSuf = suffix != null && !suffix.isEmpty();
        char thou = german ? '.' : ',', dec = german ? ',' : '.';
        int lastSep = Math.max(n.lastIndexOf('.'), n.lastIndexOf(','));
        int sepCount = (int) n.chars().filter(ch -> ch == '.' || ch == ',').count();
        if (hasSuf && sepCount == 1 && n.length() - lastSep - 1 <= 2) {
            n = n.replace(',', '.'); // einzelnes Trennzeichen + Kuerzel = Dezimal
        } else {
            n = n.replace(String.valueOf(thou), "");
            n = n.replace(dec, '.');
        }
        BigDecimal v = new BigDecimal(n);
        long f = switch (suffix == null ? "" : suffix.toLowerCase(Locale.ROOT)) {
            case "k" -> 1_000L; case "m" -> 1_000_000L; case "b" -> 1_000_000_000L; case "t" -> 1_000_000_000_000L; default -> 1L;
        };
        return v.multiply(BigDecimal.valueOf(f)).longValue();
    }

    public static long parse(String num, String suffix) { return parse(num, suffix, false); }

    /** "500k", "1.5m", "2000" -> Betrag, -1 wenn ungueltig. */
    public static long parseAmount(String s) {
        Matcher m = Pattern.compile("^\\$?([0-9][0-9.,]*)\\s*([kKmMbBtT]?)$").matcher(s == null ? "" : s.trim());
        if (!m.find()) return -1;
        try { return parse(m.group(1), m.group(2), false); } catch (Exception e) { return -1; }
    }

    public static String fmt(long v) {
        double a = Math.abs((double) v);
        if (a >= 1e12) return trim(v / 1e12) + "T";
        if (a >= 1e9) return trim(v / 1e9) + "B";
        if (a >= 1e6) return trim(v / 1e6) + "M";
        if (a >= 1e3) return trim(v / 1e3) + "k";
        return Long.toString(v);
    }

    private static String trim(double d) {
        return String.format(Locale.ROOT, "%.2f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
