package dev.jessentials.visual;

import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;

public class NoFog extends Feature {
    private static NoFog self;

    public NoFog() {
        super("nofog", "NoFog", "Entfernt den Nebel (Weitsicht, Wasser, Lava).", Category.VISUALS, false);
        self = this;
    }

    /** Vom Mixin aufgerufen. */
    public static float far(float orig, boolean end) {
        try {
            if (self != null && self.isOn()) return end ? 1.0e7f + 1f : 1.0e7f;
        } catch (Throwable ignored) {}
        return orig;
    }
}
