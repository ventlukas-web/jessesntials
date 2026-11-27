package dev.jessentials.tools;

import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Setting;
import dev.jessentials.core.Store;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;

/**
 * FPS-Optimierung ueber Spieloptionen. Jede Stufe merkt sich den alten Wert und stellt ihn beim Ausschalten zurueck.
 * (Kein Ersatz fuer Sodium, aber spuerbar.)
 */
public class FpsBoost extends Feature {
    public FpsBoost() {
        super("fpsboost", "FPS-Optimierung", "Mehr FPS durch sparsamere Grafik-Optionen. Alte Werte werden gemerkt.", Category.TOOLS, false);
        opt("particles", "Partikel minimal");
        opt("shadows", "Schatten aus");
        opt("clouds", "Wolken aus");
        opt("blend", "Biom-Übergang aus");
        opt("distance", "Sichtweite max. 8");
        opt("entities", "Entity-Distanz 50 %");
        opt("fpslimit", "FPS-Limit aus, VSync aus");
    }

    private void opt(String key, String label) {
        settings.add(Setting.toggle(label, () -> Store.bool(id, key, key.equals("particles") || key.equals("shadows") || key.equals("clouds")),
            v -> { Store.put(id, key, v); apply(); }));
    }

    private boolean on(String key) {
        boolean def = key.equals("particles") || key.equals("shadows") || key.equals("clouds");
        return isOn() && Store.bool(id, key, def);
    }

    @Override public void onEnable() { apply(); }

    @Override public void onDisable() { apply(); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setOrdinal(SimpleOption opt, int ordinal) {
        Object cur = opt.getValue();
        Object[] all = ((Enum<?>) cur).getDeclaringClass().getEnumConstants();
        opt.setValue(all[Math.max(0, Math.min(all.length - 1, ordinal))]);
    }

    private static int ordinal(SimpleOption<?> opt) { return ((Enum<?>) opt.getValue()).ordinal(); }

    /** Merkt den Originalwert beim ersten Einschalten (im Store unter "orig.<key>"). */
    private void remember(String key, String value) { if (!Store.has(id, "orig." + key)) Store.put(id, "orig." + key, value); }

    private String orig(String key) { return Store.str(id, "orig." + key, null); }

    private void forget(String key) { Store.put(id, "orig." + key, null); }

    public void apply() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options == null) return;
        GameOptions o = mc.options;
        try {
            if (on("particles")) { remember("particles", String.valueOf(ordinal(o.getParticles()))); setOrdinal(o.getParticles(), 99); }
            else if (orig("particles") != null) { setOrdinal(o.getParticles(), Integer.parseInt(orig("particles"))); forget("particles"); }

            if (on("shadows")) { remember("shadows", String.valueOf(o.getEntityShadows().getValue())); o.getEntityShadows().setValue(false); }
            else if (orig("shadows") != null) { o.getEntityShadows().setValue(Boolean.parseBoolean(orig("shadows"))); forget("shadows"); }

            if (on("clouds")) { remember("clouds", String.valueOf(ordinal(o.getCloudRenderMode()))); setOrdinal(o.getCloudRenderMode(), 0); }
            else if (orig("clouds") != null) { setOrdinal(o.getCloudRenderMode(), Integer.parseInt(orig("clouds"))); forget("clouds"); }

            if (on("blend")) { remember("blend", String.valueOf(o.getBiomeBlendRadius().getValue())); o.getBiomeBlendRadius().setValue(0); }
            else if (orig("blend") != null) { o.getBiomeBlendRadius().setValue(Integer.parseInt(orig("blend"))); forget("blend"); }

            if (on("distance")) {
                remember("view", String.valueOf(o.getViewDistance().getValue()));
                remember("sim", String.valueOf(o.getSimulationDistance().getValue()));
                o.getViewDistance().setValue(Math.min(o.getViewDistance().getValue(), 8));
                o.getSimulationDistance().setValue(Math.min(o.getSimulationDistance().getValue(), 6));
            } else if (orig("view") != null) {
                o.getViewDistance().setValue(Integer.parseInt(orig("view")));
                if (orig("sim") != null) o.getSimulationDistance().setValue(Integer.parseInt(orig("sim")));
                forget("view"); forget("sim");
            }

            if (on("entities")) { remember("entities", String.valueOf(o.getEntityDistanceScaling().getValue())); o.getEntityDistanceScaling().setValue(0.5); }
            else if (orig("entities") != null) { o.getEntityDistanceScaling().setValue(Double.parseDouble(orig("entities"))); forget("entities"); }

            if (on("fpslimit")) {
                remember("maxfps", String.valueOf(o.getMaxFps().getValue()));
                remember("vsync", String.valueOf(o.getEnableVsync().getValue()));
                o.getMaxFps().setValue(260);
                o.getEnableVsync().setValue(false);
            } else if (orig("maxfps") != null) {
                o.getMaxFps().setValue(Integer.parseInt(orig("maxfps")));
                if (orig("vsync") != null) o.getEnableVsync().setValue(Boolean.parseBoolean(orig("vsync")));
                forget("maxfps"); forget("vsync");
            }
            o.write();
        } catch (Throwable ignored) {}
        Store.saveNow();
    }
}
