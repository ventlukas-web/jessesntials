package dev.jessentials.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Liste aller Features. Ruft Tick und HUD auf und misst dabei die Zeit jedes Features. */
public final class Features {
    private static final List<Feature> ALL = new ArrayList<>();
    private static final List<HudFeature> HUDS = new ArrayList<>();

    private Features() {}

    public static <T extends Feature> T add(T f) {
        ALL.add(f);
        if (f instanceof HudFeature h) HUDS.add(h);
        return f;
    }

    public static List<Feature> all() { return Collections.unmodifiableList(ALL); }

    public static List<HudFeature> huds() { return Collections.unmodifiableList(HUDS); }

    public static List<Feature> in(Category c) {
        List<Feature> l = new ArrayList<>();
        for (Feature f : ALL) if (f.category == c) l.add(f);
        return l;
    }

    @SuppressWarnings("unchecked")
    public static <T extends Feature> T get(Class<T> type) {
        for (Feature f : ALL) if (type.isInstance(f)) return (T) f;
        return null;
    }

    public static void init() {
        for (Feature f : ALL) {
            try { f.init(); } catch (Throwable t) { System.err.println("[Jessentials] init " + f.id + ": " + t); }
        }
    }

    /** Nach dem Spielstart: eingeschaltete Features aktivieren (z. B. Optionen setzen). */
    public static void started() {
        for (Feature f : ALL) if (f.isOn()) {
            try { f.onEnable(); } catch (Throwable t) { System.err.println("[Jessentials] enable " + f.id + ": " + t); }
        }
    }

    public static void tick(MinecraftClient mc) {
        for (Feature f : ALL) {
            if (!f.isOn() && f.hasToggle()) continue;
            long t0 = Profiler.begin();
            try { f.tick(mc); } catch (Throwable ignored) {}
            Profiler.end(f.id, t0);
        }
        Store.tick();
    }

    /** Alle HUD-Elemente (ausser im HUD-Editor, der zeichnet selbst mit Vorschau). */
    public static void renderHud(DrawContext ctx, MinecraftClient mc, boolean preview) {
        for (Feature f : ALL) {
            if (f instanceof Overlay o && f.isOn() && !preview) {
                long t0 = Profiler.begin();
                try { o.overlay(ctx, mc); } catch (Throwable ignored) {}
                Profiler.end(f.id, t0);
            }
        }
        for (HudFeature h : HUDS) {
            if (h.ownPass() && !preview) continue;
            h.drawn = false;
            if (!h.isOn()) continue;
            long t0 = Profiler.begin();
            try { h.render(ctx, mc, preview); } catch (Throwable ignored) {}
            Profiler.end(h.id, t0);
        }
    }
}
