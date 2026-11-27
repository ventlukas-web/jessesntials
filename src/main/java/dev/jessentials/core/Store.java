package dev.jessentials.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Speicher aller Feature-Werte in config/jessentials-features.json.
 * Aufbau: { "<feature-id>": { "on": true, "x": 0.1, "y": 0.2, "<key>": ... }, "_data": { ... } }
 */
public final class Store {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("jessentials-features.json");
    private static JsonObject root;
    private static boolean dirty;
    private static long lastSave;

    private Store() {}

    private static JsonObject root() {
        if (root == null) {
            try {
                if (Files.exists(FILE)) root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            } catch (Exception ignored) {}
            if (root == null) root = new JsonObject();
        }
        return root;
    }

    public static JsonObject section(String id) {
        JsonObject r = root();
        if (!r.has(id) || !r.get(id).isJsonObject()) r.add(id, new JsonObject());
        return r.getAsJsonObject(id);
    }

    public static boolean bool(String id, String key, boolean def) {
        JsonElement e = section(id).get(key);
        try { return e == null ? def : e.getAsBoolean(); } catch (Exception ex) { return def; }
    }

    public static int integer(String id, String key, int def) {
        JsonElement e = section(id).get(key);
        try { return e == null ? def : e.getAsInt(); } catch (Exception ex) { return def; }
    }

    public static float num(String id, String key, float def) {
        JsonElement e = section(id).get(key);
        try { return e == null ? def : e.getAsFloat(); } catch (Exception ex) { return def; }
    }

    public static String str(String id, String key, String def) {
        JsonElement e = section(id).get(key);
        try { return e == null || e.isJsonNull() ? def : e.getAsString(); } catch (Exception ex) { return def; }
    }

    public static boolean has(String id, String key) { return section(id).has(key); }

    public static void put(String id, String key, Object v) {
        JsonObject s = section(id);
        if (v == null) s.remove(key);
        else if (v instanceof Boolean b) s.addProperty(key, b);
        else if (v instanceof Number n) s.addProperty(key, n);
        else if (v instanceof JsonElement j) s.add(key, j);
        else s.addProperty(key, v.toString());
        dirty = true;
    }

    public static JsonElement json(String id, String key) { return section(id).get(key); }

    public static Gson gson() { return GSON; }

    /** Gebuendelt speichern (hoechstens alle 2 s), damit Ziehen im HUD-Editor nicht dauernd schreibt. */
    public static void tick() {
        long now = System.currentTimeMillis();
        if (dirty && now - lastSave > 2000) saveNow();
    }

    public static void saveNow() {
        dirty = false;
        lastSave = System.currentTimeMillis();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(root()));
        } catch (Exception ignored) {}
    }
}
