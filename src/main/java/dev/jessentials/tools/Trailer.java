package dev.jessentials.tools;

import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Store;
import dev.jessentials.ui.Screens;
import dev.jessentials.ui.TrailerScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.TitleScreen;

/** Trailer mit eigener Phonk-Musik: einmal beim ersten Start, danach per Knopf oder /jessi trailer. */
public class Trailer extends Feature {
    public Trailer() {
        super("trailer", "Trailer beim Start", "An = Trailer beim Spielstart (einmalig oder immer). Aus = nie automatisch.", Category.SERVER, true);
        action("Trailer jetzt abspielen", () -> Screens.open(TrailerScreen::new));
        bool("everyStart", "Bei jedem Spielstart", false);
    }

    @Override public boolean listed() { return false; }

    private static boolean shownThisRun;

    @Override
    public void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof TitleScreen) || shownThisRun || !isOn()) return;
            boolean first = !Store.bool(id, "played", false);
            if (!first && !b("everyStart", false)) return;
            shownThisRun = true;
            Store.put(id, "played", true);
            Store.saveNow();
            client.execute(() -> client.setScreen(new TrailerScreen(screen)));
        });
    }
}
