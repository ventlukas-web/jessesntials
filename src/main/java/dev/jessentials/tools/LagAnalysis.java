package dev.jessentials.tools;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Chat;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Features;
import dev.jessentials.core.Profiler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Lag-Analyse: Bildrate, Ruckler, Zeit pro Feature, RAM, Entities – mit konkreten Tipps. Ausgabe im Chat (/jessi lag). */
public class LagAnalysis extends Feature {
    public LagAnalysis() {
        super("lag", "Lag-Analyse", "Findet heraus, was ruckelt. /jessi lag", Category.TOOLS, true);
        action("Analyse jetzt", LagAnalysis::report);
        action("Messung neu starten", () -> { Profiler.reset(); Chat.info("Lag-Messung neu gestartet."); });
    }

    @Override public boolean hasToggle() { return false; }

    public static List<String> analyze() {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<String> out = new ArrayList<>();
        double[] fs = Profiler.frameStats();
        double avgFps = fs[0] <= 0 ? 0 : 1000.0 / fs[0];
        out.add(String.format(Locale.ROOT, "FPS: Ø %.0f · 1%%-Low %.0f · schlimmster Frame %.1f ms", avgFps, fs[2], fs[1]));
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
        out.add("RAM: " + used + " / " + max + " MB");
        int ents = 0;
        if (mc.world != null) for (var e : mc.world.getEntities()) ents++;
        out.add("Entities in der Nähe: " + ents);
        if (mc.options != null) out.add("Sichtweite: " + mc.options.getViewDistance().getValue() + " Chunks");

        // Teuerste Features (Zeit pro Aufruf)
        double secs = Math.max(1, (System.currentTimeMillis() - Profiler.since) / 1000.0);
        List<Object[]> top = new ArrayList<>();
        for (Map.Entry<String, long[]> e : Profiler.times().entrySet()) {
            long[] v = e.getValue();
            if (v[1] == 0) continue;
            top.add(new Object[]{e.getKey(), v[0] / 1e6 / secs});
        }
        top.sort((a, b) -> Double.compare((double) b[1], (double) a[1]));
        StringBuilder sb = new StringBuilder("Jessentials-Features (ms pro Sekunde): ");
        for (int i = 0; i < Math.min(4, top.size()); i++) {
            String id = (String) top.get(i)[0];
            String name = id;
            for (Feature f : Features.all()) if (f.id.equals(id)) name = f.name;
            sb.append(i == 0 ? "" : ", ").append(name).append(String.format(Locale.ROOT, " %.1f", (double) top.get(i)[1]));
        }
        if (!top.isEmpty()) out.add(sb.toString());

        // Tipps
        List<String> tips = new ArrayList<>();
        if (used > max * 0.85) tips.add("RAM fast voll – im Launcher mehr RAM geben (z. B. 4–6 GB).");
        if (fs[1] > 100) tips.add("Starke Ruckler (>100 ms) – oft Chunk-Laden oder volle RAM.");
        if (mc.options != null && mc.options.getViewDistance().getValue() > 12) tips.add("Sichtweite über 12 – FPS-Optimierung → \"Sichtweite max. 8\".");
        if (ents > 400) tips.add("Sehr viele Entities – Entity-Distanz senken (FPS-Optimierung).");
        if (!top.isEmpty() && (double) top.get(0)[1] > 20) tips.add("Ein Jessentials-Feature braucht viel Zeit – " + top.get(0)[0] + " testweise ausschalten.");
        if (avgFps > 0 && avgFps < 40) tips.add("Niedrige FPS – FPS-Optimierung einschalten, Sodium installieren.");
        if (tips.isEmpty()) tips.add("Alles im grünen Bereich.");
        for (String t : tips) out.add("Tipp: " + t);
        return out;
    }

    public static void report() {
        Chat.info(Text.literal("Lag-Analyse").styled(s -> s.withBold(true).withColor(Gfx.ACC2 & 0xFFFFFF)));
        for (String l : analyze()) Chat.info(l);
    }
}
