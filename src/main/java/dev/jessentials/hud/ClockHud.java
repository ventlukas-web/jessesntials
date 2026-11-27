package dev.jessentials.hud;

import dev.jessentials.core.RowsHud;
import net.minecraft.client.MinecraftClient;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ClockHud extends RowsHud {
    private static final DateTimeFormatter SEC = DateTimeFormatter.ofPattern("HH:mm:ss"), MIN = DateTimeFormatter.ofPattern("HH:mm");

    public ClockHud() {
        super("clock", "Uhrzeit", "Echte Uhrzeit und optional die Ingame-Zeit.", true, 0.01f, 0.40f);
        bool("seconds", "Sekunden", true);
        bool("world", "Ingame-Zeit", false);
    }

    @Override protected String title() { return null; }

    @Override
    protected void rows(MinecraftClient mc, List<Row> out, boolean preview) {
        out.add(new Row("Uhrzeit", LocalTime.now().format(b("seconds", true) ? SEC : MIN)));
        if (b("world", false) && mc.world != null) {
            long t = (mc.world.getTimeOfDay() / 1000 + 6) % 24, m = (mc.world.getTimeOfDay() % 1000) * 60 / 1000;
            out.add(new Row("Welt", String.format(java.util.Locale.ROOT, "%02d:%02d", t, m)));
        }
    }
}
