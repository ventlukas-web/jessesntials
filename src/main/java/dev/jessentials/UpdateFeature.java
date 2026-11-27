package dev.jessentials;

import dev.jessentials.core.Category;
import dev.jessentials.core.Chat;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Setting;

/** Auto-Update ueber GitHub-Releases (ventlukas-web/jessesntials). */
public class UpdateFeature extends Feature {
    public UpdateFeature() {
        super("update", "Auto-Update", "Lädt neue Versionen automatisch (wirkt beim nächsten Start).", Category.SERVER, true);
        custom(Setting.action("Jetzt prüfen", () -> { JessiUpdater.checkNow(); Chat.info("Suche nach Updates …"); }));
        custom(Setting.action("Status anzeigen", () -> Chat.info("Update: " + JessiUpdater.status)));
    }

    @Override public boolean listed() { return false; }

    @Override public boolean isOn() { return JessiConfig.get().autoUpdate; }

    @Override
    public void setOn(boolean on) {
        JessiConfig c = JessiConfig.get();
        c.autoUpdate = on;
        c.save();
        if (on) JessiUpdater.checkNow();
    }
}
