package dev.jessentials.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.jessentials.core.Store;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

/** Wegpunkte pro Dimension, gespeichert im Store. */
public final class Waypoints {
    public static final class Wp {
        public String name, dim;
        public int x, y, z;
        Wp(String name, String dim, int x, int y, int z) { this.name = name; this.dim = dim; this.x = x; this.y = y; this.z = z; }
    }

    private static List<Wp> list;

    private Waypoints() {}

    public static List<Wp> all() {
        if (list == null) {
            list = new ArrayList<>();
            JsonElement e = Store.json("_data", "waypoints");
            if (e != null && e.isJsonArray()) for (JsonElement el : e.getAsJsonArray()) {
                try {
                    JsonObject o = el.getAsJsonObject();
                    list.add(new Wp(o.get("name").getAsString(), o.get("dim").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()));
                } catch (Exception ignored) {}
            }
        }
        return list;
    }

    private static void save() {
        JsonArray a = new JsonArray();
        for (Wp w : all()) {
            JsonObject o = new JsonObject();
            o.addProperty("name", w.name); o.addProperty("dim", w.dim);
            o.addProperty("x", w.x); o.addProperty("y", w.y); o.addProperty("z", w.z);
            a.add(o);
        }
        Store.put("_data", "waypoints", a);
        Store.saveNow();
    }

    public static String dim(MinecraftClient mc) {
        return mc.world == null ? "" : mc.world.getRegistryKey().getValue().toString();
    }

    public static boolean add(MinecraftClient mc, String name, int x, int y, int z) {
        if (mc.world == null || name.isBlank()) return false;
        remove(name);
        all().add(new Wp(name.trim(), dim(mc), x, y, z));
        save();
        return true;
    }

    public static boolean addHere(MinecraftClient mc, String name) {
        if (mc.player == null) return false;
        return add(mc, name, (int) Math.floor(mc.player.getX()), (int) Math.floor(mc.player.getY()), (int) Math.floor(mc.player.getZ()));
    }

    public static boolean remove(String name) {
        boolean r = all().removeIf(w -> w.name.equalsIgnoreCase(name.trim()));
        if (r) save();
        return r;
    }

    public static void clear() { all().clear(); save(); }

    /** Wegpunkte der aktuellen Dimension, naechste zuerst. */
    public static List<Wp> here(MinecraftClient mc) {
        List<Wp> l = new ArrayList<>();
        String d = dim(mc);
        for (Wp w : all()) if (w.dim.equals(d)) l.add(w);
        if (mc.player != null) l.sort((a, b) -> Double.compare(dist(mc, a), dist(mc, b)));
        return l;
    }

    public static double dist(MinecraftClient mc, Wp w) {
        if (mc.player == null) return 0;
        double dx = w.x + 0.5 - mc.player.getX(), dy = w.y - mc.player.getY(), dz = w.z + 0.5 - mc.player.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Pfeil relativ zur Blickrichtung. */
    public static String arrow(MinecraftClient mc, Wp w) {
        if (mc.player == null) return "";
        double dx = w.x + 0.5 - mc.player.getX(), dz = w.z + 0.5 - mc.player.getZ();
        double target = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = ((target - mc.player.getYaw()) % 360 + 540) % 360 - 180;
        String[] a = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
        int idx = (int) Math.round(((rel + 360) % 360) / 45.0) % 8;
        return a[idx];
    }
}
