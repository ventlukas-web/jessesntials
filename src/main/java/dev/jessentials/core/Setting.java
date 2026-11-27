package dev.jessentials.core;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Eine Einstellung eines Features. Werte liegen nicht hier, sondern werden ueber get/set gelesen und geschrieben
 * (im FeatureStore oder einer anderen Config). So zeigt das Menue jede Einstellung gleich an.
 */
public final class Setting {
    public enum Kind { TOGGLE, CHOICE, TEXT, ACTION }

    public final Kind kind;
    public final String label;
    final Supplier<Object> get;
    final Consumer<Object> set;
    /** CHOICE: moegliche Werte (in Reihenfolge) und ihre Anzeige. */
    public final List<?> values;
    public final List<String> names;
    /** ACTION: was beim Klick passiert. */
    public final Runnable action;

    private Setting(Kind kind, String label, Supplier<Object> get, Consumer<Object> set, List<?> values, List<String> names, Runnable action) {
        this.kind = kind; this.label = label; this.get = get; this.set = set;
        this.values = values; this.names = names; this.action = action;
    }

    public static Setting toggle(String label, Supplier<Boolean> get, Consumer<Boolean> set) {
        return new Setting(Kind.TOGGLE, label, get::get, v -> set.accept((Boolean) v), null, null, null);
    }

    public static <T> Setting choice(String label, Supplier<T> get, Consumer<T> set, List<T> values, List<String> names) {
        @SuppressWarnings("unchecked") Consumer<Object> c = v -> set.accept((T) v);
        return new Setting(Kind.CHOICE, label, get::get, c, values, names, null);
    }

    public static Setting text(String label, Supplier<String> get, Consumer<String> set) {
        return new Setting(Kind.TEXT, label, get::get, v -> set.accept((String) v), null, null, null);
    }

    public static Setting action(String label, Runnable action) {
        return new Setting(Kind.ACTION, label, () -> null, v -> {}, null, null, action);
    }

    public boolean on() { return Boolean.TRUE.equals(get.get()); }

    public String text() { Object v = get.get(); return v == null ? "" : v.toString(); }

    public void setText(String s) { set.accept(s); }

    public void flip() { set.accept(!on()); }

    /** Anzeige des aktuellen CHOICE-Werts. */
    public String shown() {
        int i = index();
        return i >= 0 && names != null && i < names.size() ? names.get(i) : String.valueOf(get.get());
    }

    private int index() {
        Object v = get.get();
        if (values == null) return -1;
        for (int i = 0; i < values.size(); i++) if (values.get(i).equals(v)) return i;
        return -1;
    }

    /** Naechster CHOICE-Wert (am Ende wieder von vorne). */
    public void next() {
        if (values == null || values.isEmpty()) return;
        int i = index();
        set.accept(values.get((i + 1) % values.size()));
    }
}
