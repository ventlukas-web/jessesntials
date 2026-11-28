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
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        float sc = HudFeature.scale();
        // Verschobene HUDs zuerst (Vorrang), dann die mit Standard-Position
        List<HudFeature> order = new ArrayList<>();
        for (HudFeature h : HUDS) if (h.moved()) order.add(h);
        for (HudFeature h : HUDS) if (!h.moved()) order.add(h);
        for (HudFeature h : order) {
            h.drawn = false;
            if (!h.isOn()) continue;
            if (h.ownPass() && !preview) continue;
            long t0 = Profiler.begin();
            try {
                int[] sz = h.measure(mc, preview);
                if (sz != null) {
                    float w = sz[0] * sc, hh = sz[1] * sc;
                    float[] p = h.desired(sw, sh, w, hh);
                    float[] r = Layout.resolveFor(h, p[0], p[1], w, hh, sw, sh);
                    h.drawAt(ctx, mc, r[0], r[1], preview);
                }
            } catch (Throwable ignored) {}
            Profiler.end(h.id, t0);
        }
    }
}
