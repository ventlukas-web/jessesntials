package dev.jessentials.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import dev.jessentials.core.Store;

import java.util.ArrayList;
import java.util.List;

/** Notizen (Liste von Texten), gespeichert im Store. */
public final class Notes {
    private static List<String> list;

    private Notes() {}

    public static List<String> all() {
        if (list == null) {
            list = new ArrayList<>();
            JsonElement e = Store.json("_data", "notes");
            if (e != null && e.isJsonArray()) for (JsonElement el : e.getAsJsonArray()) list.add(el.getAsString());
        }
        return list;
    }

    private static void save() {
        JsonArray a = new JsonArray();
        for (String s : all()) a.add(s);
        Store.put("_data", "notes", a);
        Store.saveNow();
    }

    public static void add(String s) { if (s != null && !s.isBlank()) { all().add(s.trim()); save(); } }

    public static boolean remove(int index) {
        if (index < 0 || index >= all().size()) return false;
        all().remove(index); save(); return true;
    }

    public static void clear() { all().clear(); save(); }
}
