package dev.jessentials.streaming;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Erkennt eingehende Zahlungen im Chat (Muster je Server einstellbar) und meldet sie an die Auktion. */
public final class Payments {
    public static final String DEFAULT = "^You received \\$(?<amount>[0-9][0-9.,]*)\\s*(?<suffix>[KkMmBbTt]?) from (?<player>\\.?[A-Za-z0-9_]{1,16})\\.?$";
    private static Pattern compiled;
    private static String compiledFrom;
    private static BiConsumer<String, Long> target;
    public static java.util.function.Supplier<String> pattern = () -> DEFAULT;

    private Payments() {}

    public static void register(BiConsumer<String, Long> onPayment) {
        target = onPayment;
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) check(msg.getString()); });
    }

    private static void check(String text) {
        if (target == null) return;
        String src = pattern.get();
        try {
            if (compiled == null || !src.equals(compiledFrom)) { compiled = Pattern.compile(src); compiledFrom = src; }
        } catch (Exception e) { return; }
        Matcher m = compiled.matcher(text.trim());
        if (!m.find()) return;
        try {
            String suf;
            try { suf = m.group("suffix"); } catch (Exception e) { suf = ""; }
            long amount = parse(m.group("amount"), suf);
            target.accept(m.group("player"), amount);
        } catch (Exception ignored) {}
    }

    /** "1,500" / "2.5" + k/m/b/t -> Betrag. Komma = Tausender, Punkt = Dezimal. */
    public static long parse(String num, String suffix) {
        BigDecimal v = new BigDecimal(num.replace(",", "").replaceAll("\\.$", ""));
        long f = switch (suffix == null ? "" : suffix.toLowerCase(Locale.ROOT)) {
            case "k" -> 1_000L; case "m" -> 1_000_000L; case "b" -> 1_000_000_000L; case "t" -> 1_000_000_000_000L; default -> 1L;
        };
        return v.multiply(BigDecimal.valueOf(f)).longValue();
    }

    /** "500k", "1.5m", "2000" -> Betrag, -1 wenn ungueltig. */
    public static long parseAmount(String s) {
        Matcher m = Pattern.compile("^\\$?([0-9][0-9.,]*)\\s*([kKmMbBtT]?)$").matcher(s == null ? "" : s.trim());
        if (!m.find()) return -1;
        try { return parse(m.group(1), m.group(2)); } catch (Exception e) { return -1; }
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
