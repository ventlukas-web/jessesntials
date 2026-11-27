package dev.jessentials.tools;

import dev.jessentials.core.Chat;
import dev.jessentials.core.Notify;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/** Countdown-Timer und eine Stoppuhr mit Runden. */
public final class Timers {
    public record Timer(String name, long end, long total) {}
    private static final List<Timer> TIMERS = new ArrayList<>();
    private static long swStart, swAcc;
    private static boolean swRun;
    private static final List<Long> LAPS = new ArrayList<>();

    private Timers() {}

    public static synchronized void add(int sec, String name) {
        TIMERS.add(new Timer(name == null || name.isBlank() ? fmtSec(sec) : name, System.currentTimeMillis() + sec * 1000L, sec * 1000L));
    }

    public static synchronized int cancelAll() { int n = TIMERS.size(); TIMERS.clear(); return n; }

    public static synchronized List<Timer> timers() { return new ArrayList<>(TIMERS); }

    public static synchronized void tick() {
        long now = System.currentTimeMillis();
        for (Iterator<Timer> it = TIMERS.iterator(); it.hasNext(); ) {
            Timer t = it.next();
            if (now >= t.end()) {
                it.remove();
                Notify.push("Timer fertig", t.name());
                Chat.info("Timer fertig: " + t.name());
            }
        }
    }

    // Stoppuhr
    public static long elapsed() { return swAcc + (swRun ? System.currentTimeMillis() - swStart : 0); }
    public static boolean running() { return swRun; }
    public static boolean active() { return swRun || swAcc > 0; }
    public static List<Long> laps() { return LAPS; }

    public static String start() { if (!swRun) { swStart = System.currentTimeMillis(); swRun = true; } return "Stoppuhr läuft."; }
    public static String stop() { if (swRun) { swAcc = elapsed(); swRun = false; } return "Stoppuhr gestoppt: " + fmtMs(swAcc); }
    public static String lap() { long t = elapsed(); LAPS.add(t); return "Runde " + LAPS.size() + ": " + fmtMs(t); }
    public static String reset() { swRun = false; swAcc = 0; LAPS.clear(); return "Stoppuhr zurückgesetzt."; }
    public static String toggle() { return swRun ? stop() : start(); }

    public static String fmtMs(long ms) {
        long s = ms / 1000;
        if (s >= 3600) return String.format(Locale.ROOT, "%d:%02d:%02d.%d", s / 3600, (s / 60) % 60, s % 60, (ms % 1000) / 100);
        return String.format(Locale.ROOT, "%d:%02d.%d", s / 60, s % 60, (ms % 1000) / 100);
    }

    public static String fmtSec(long sec) {
        if (sec >= 3600) return String.format(Locale.ROOT, "%d:%02d:%02d", sec / 3600, (sec / 60) % 60, sec % 60);
        return String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60);
    }

    /** "90", "90s", "2m", "1h30m" -> Sekunden, -1 wenn ungueltig. */
    public static int parseDuration(String s) {
        if (s == null) return -1;
        s = s.trim().toLowerCase(Locale.ROOT);
        if (s.matches("\\d+")) return Integer.parseInt(s);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*([hms])").matcher(s);
        int total = 0, found = 0;
        while (m.find()) {
            int v = Integer.parseInt(m.group(1));
            total += switch (m.group(2)) { case "h" -> v * 3600; case "m" -> v * 60; default -> v; };
            found++;
        }
        return found == 0 ? -1 : total;
    }
}
