package dev.jessentials.tools;

import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.ui.SchematicScreen;
import dev.jessentials.ui.Screens;

public class SchematicPreview extends Feature {
    public SchematicPreview() {
        super("schematic", "3D-Schematic-Vorschau", ".litematic ansehen, drehen, Materialliste · /schem", Category.TOOLS, true);
        action("Vorschau öffnen", () -> Screens.open(SchematicScreen::new));
    }

    @Override public boolean hasToggle() { return false; }
}
