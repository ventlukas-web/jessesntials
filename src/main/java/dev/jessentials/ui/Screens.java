package dev.jessentials.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

import java.util.function.Function;

/** Screens sicher oeffnen – auch aus Befehlen heraus (dort schliesst sich sonst gleich danach der Chat darueber). */
public final class Screens {
    private static Function<Screen, Screen> pending;
    private static int delay;

    private Screens() {}

    /** Oeffnet den Screen; das aktuelle Menue (falls eins offen ist) wird zum Zurueck-Ziel. */
    public static void open(Function<Screen, Screen> make) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Screen cur = mc.currentScreen;
        if (cur instanceof JScreen) { mc.setScreen(make.apply(cur)); return; }
        pending = make; delay = 2;
    }

    public static void tick(MinecraftClient mc) {
        if (pending == null) return;
        if (delay-- > 0) return;
        Function<Screen, Screen> p = pending;
        pending = null;
        Screen cur = mc.currentScreen;
        mc.setScreen(p.apply(cur instanceof net.minecraft.client.gui.screen.ChatScreen ? null : cur));
    }
}
