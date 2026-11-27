package dev.jessentials.tools;

import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.ui.CalculatorScreen;
import dev.jessentials.ui.Screens;

public class Calculator extends Feature {
    public Calculator() {
        super("calc", "Rechner", "Rechner mit Verlauf · /calc oder /calc 5k*3", Category.TOOLS, true);
        action("Rechner öffnen", () -> Screens.open(p -> new CalculatorScreen(p)));
    }

    @Override public boolean hasToggle() { return false; }
}
