package dev.jessentials.core;

import dev.jessentials.ui.HudEditorScreen;
import dev.jessentials.ui.Screens;

import java.util.List;

/** Allgemeine HUD-Einstellungen (Groesse, Hintergrund) und der HUD-Editor. */
public class HudSettings extends Feature {
    public HudSettings() {
        super("hud", "HUD allgemein", "Größe und Hintergrund aller HUDs, HUDs verschieben.", Category.HUD, true);
        custom(Setting.choice("HUD-Größe", () -> Store.num("hud", "scale", 1.0f), v -> Store.put("hud", "scale", v),
            List.of(0.75f, 1.0f, 1.25f, 1.5f), List.of("75 %", "100 %", "125 %", "150 %")));
        custom(Setting.choice("Hintergrund", () -> Store.integer("hud", "bg", 65), v -> Store.put("hud", "bg", v),
            List.of(0, 35, 50, 65, 80, 95), List.of("0 %", "35 %", "50 %", "65 %", "80 %", "95 %")));
        custom(Setting.toggle("HUDs übereinander erlauben", () -> Store.bool("hud", "overlap", true), v -> Store.put("hud", "overlap", v)));
        action("HUDs verschieben", () -> Screens.open(HudEditorScreen::new));
        action("Alle Positionen zurücksetzen", () -> { for (HudFeature h : Features.huds()) h.resetPos(); });
    }

    @Override public boolean hasToggle() { return false; }
}
