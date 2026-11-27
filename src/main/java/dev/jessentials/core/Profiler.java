package dev.jessentials.core;

import java.util.HashMap;
import java.util.Map;

/** Misst, wie viel Zeit jedes Feature pro Frame/Tick braucht, und die Bildrate. Grundlage fuer die Lag-Analyse. */
public final class Profiler {
    private static final Map<String, long[]> TIME = new HashMap<>();   // id -> {Summe ns, Anzahl}
    private static final long[] FRAMES = new long[600];                 // letzte Frame-Zeiten in ns
    private static int fi, fn;
    private static long lastFrame;
    public static long since = System.currentTimeMillis();

    private Profiler() {}

    public static long begin() { return System.nanoTime(); }

    public static synchronized void end(String id, long t0) {
        long d = System.nanoTime() - t0;
        long[] v = TIME.computeIfAbsent(id, k -> new long[2]);
        v[0] += d; v[1]++;
    }

    public static synchronized void frame() {
        long now = System.nanoTime();
        if (lastFrame != 0) {
            FRAMES[fi] = now - lastFrame;
            fi = (fi + 1) % FRAMES.length;
            fn = Math.min(FRAMES.length, fn + 1);
        }
        lastFrame = now;
    }

    public static synchronized Map<String, long[]> times() {
        Map<String, long[]> m = new HashMap<>();
        for (var e : TIME.entrySet()) m.put(e.getKey(), e.getValue().clone());
        return m;
    }

    /** {Durchschnitt ms, schlechtester Frame ms, 1%-Low FPS} der letzten Frames. */
    public static synchronized double[] frameStats() {
        if (fn == 0) return new double[]{0, 0, 0};
        long[] a = new long[fn];
        System.arraycopy(FRAMES, 0, a, 0, fn);
        java.util.Arrays.sort(a);
        double sum = 0;
        for (long v : a) sum += v;
        double avg = sum / fn / 1e6, worst = a[fn - 1] / 1e6;
        int idx = Math.max(0, (int) Math.floor(fn * 0.99) - 1);
        double low = 1000.0 / Math.max(0.001, a[idx] / 1e6);
        return new double[]{avg, worst, low};
    }

    public static synchronized void reset() {
        TIME.clear(); fn = 0; fi = 0; since = System.currentTimeMillis();
    }
}
