package dev.jessentials.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/** Frei waehlbare Tasten, die ein Feature an/aus schalten (gespeichert im Store unter "_keys"). */
public final class FeatureKeys {
    private static final Map<String, Boolean> DOWN = new HashMap<>();

    private FeatureKeys() {}

    public static int get(Feature f) { return Store.integer("_keys", f.id, -1); }

    public static void set(Feature f, int code) {
        Store.put("_keys", f.id, code < 0 ? null : code);
        Store.saveNow();
    }

    public static String name(int code) {
        if (code < 0) return "–";
        try { return InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString(); }
        catch (Throwable t) { return "Taste " + code; }
    }

    /** Jeden Tick: gedrueckte Feature-Tasten ausloesen (nur ingame, nicht in Menues oder im Chat). */
    public static void tick(MinecraftClient mc) {
        if (mc.currentScreen != null || mc.player == null) { DOWN.clear(); return; }
        long win = mc.getWindow().getHandle();
        for (Feature f : Features.all()) {
            int code = get(f);
            if (code < 0 || !f.hasToggle()) continue;
            boolean down = GLFW.glfwGetKey(win, code) == GLFW.GLFW_PRESS;
            boolean was = DOWN.getOrDefault(f.id, false);
            if (down && !was) {
                f.toggle();
                f.changed();
                Chat.bar(f.name + (f.isOn() ? " an" : " aus"));
            }
            DOWN.put(f.id, down);
        }
    }
}
