package dev.jessentials.core;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Grundbaustein von Jessentials: jedes Feature hat eine ID, einen Namen, einen Bereich, einen An/Aus-Zustand
 * und Einstellungen. Werte werden automatisch im Store gespeichert.
 */
public abstract class Feature {
    public final String id;
    public final String name;
    public final String desc;
    public final Category category;
    private final boolean defaultOn;
    protected final List<Setting> settings = new ArrayList<>();

    protected Feature(String id, String name, String desc, Category category, boolean defaultOn) {
        this.id = id; this.name = name; this.desc = desc; this.category = category; this.defaultOn = defaultOn;
    }

    // ---------------------------------------------------------------- An / Aus

    public boolean isOn() { return Store.bool(id, "on", defaultOn); }

    public void setOn(boolean on) {
        if (on == isOn()) return;
        Store.put(id, "on", on);
        try { if (on) onEnable(); else onDisable(); } catch (Throwable ignored) {}
    }

    public void toggle() { setOn(!isOn()); }

    /** false = Feature hat keinen Schalter (z. B. reine Werkzeuge), im Menue nur Einstellungen/Knoepfe. */
    public boolean hasToggle() { return true; }

    /** In der Modul-Liste zeigen? */
    public boolean listed() { return hasToggle(); }

    // ---------------------------------------------------------------- Lebenszyklus

    /** Einmal beim Start (Events, Befehle registrieren). */
    public void init() {}

    /** Nach dem Laden der Welt/Optionen, wenn das Feature an ist. */
    public void onEnable() {}

    public void onDisable() {}

    /** Nach jeder Aenderung einer Einstellung im Menue. */
    public void changed() {}

    /** Jeden Client-Tick, nur wenn an. */
    public void tick(MinecraftClient mc) {}

    // ---------------------------------------------------------------- Einstellungen

    public List<Setting> settings() { return settings; }

    protected Setting bool(String key, String label, boolean def) {
        Setting s = Setting.toggle(label, () -> Store.bool(id, key, def), v -> Store.put(id, key, v));
        settings.add(s);
        return s;
    }

    protected boolean b(String key, boolean def) { return Store.bool(id, key, def); }

    protected Setting ints(String key, String label, int def, List<Integer> values, List<String> names) {
        Setting s = Setting.choice(label, () -> Store.integer(id, key, def), v -> Store.put(id, key, v), values, names);
        settings.add(s);
        return s;
    }

    protected int i(String key, int def) { return Store.integer(id, key, def); }

    protected Setting text(String key, String label, String def) {
        Setting s = Setting.text(label, () -> Store.str(id, key, def), v -> Store.put(id, key, v));
        settings.add(s);
        return s;
    }

    protected String s(String key, String def) { return Store.str(id, key, def); }

    protected Setting action(String label, Runnable r) {
        Setting s = Setting.action(label, r);
        settings.add(s);
        return s;
    }

    protected Setting custom(Setting s) { settings.add(s); return s; }

    protected static Setting toggleOf(String label, Supplier<Boolean> get, Consumer<Boolean> set) { return Setting.toggle(label, get, set); }
}
