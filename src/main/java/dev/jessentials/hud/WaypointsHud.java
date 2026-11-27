package dev.jessentials.hud;

import dev.jessentials.core.RowsHud;
import dev.jessentials.tools.Waypoints;
import net.minecraft.client.MinecraftClient;

import java.util.List;

public class WaypointsHud extends RowsHud {
    public WaypointsHud() {
        super("waypoints", "Wegpunkte", "Nächste Wegpunkte mit Richtung und Entfernung. /wp add <Name>", false, 0.01f, 0.20f);
        ints("max", "Anzahl", 5, List.of(3, 5, 8), List.of("3", "5", "8"));
        custom(dev.jessentials.core.Setting.text("Name für neuen Wegpunkt", () -> draft, v -> draft = v));
        action("Hier setzen", () -> {
            String n = draft.isBlank() ? "Punkt " + (Waypoints.all().size() + 1) : draft.trim();
            if (Waypoints.addHere(MinecraftClient.getInstance(), n)) dev.jessentials.core.Notify.push("Wegpunkt gesetzt", n);
            draft = "";
        });
        action("Nächsten löschen", () -> {
            var l = Waypoints.here(MinecraftClient.getInstance());
            if (!l.isEmpty()) Waypoints.remove(l.get(0).name);
        });
        action("Alle löschen", Waypoints::clear);
    }

    private static String draft = "";

    @Override
    protected void rows(MinecraftClient mc, List<Row> out, boolean preview) {
        List<Waypoints.Wp> l = Waypoints.here(mc);
        int max = i("max", 5);
        for (int k = 0; k < Math.min(max, l.size()); k++) {
            Waypoints.Wp w = l.get(k);
            out.add(new Row(w.name, Waypoints.arrow(mc, w) + " " + Math.round(Waypoints.dist(mc, w)) + " m"));
        }
        if (out.isEmpty()) out.add(new Row("/wp add <Name>", ""));
    }
}
