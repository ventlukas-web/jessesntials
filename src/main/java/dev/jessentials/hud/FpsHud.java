package dev.jessentials.hud;

import dev.jessentials.Gfx;
import dev.jessentials.core.RowsHud;
import net.minecraft.client.MinecraftClient;

import java.util.List;

public class FpsHud extends RowsHud {
    public FpsHud() {
        super("fps", "FPS", "Bilder pro Sekunde, optional Ping.", true, 0.01f, 0.46f);
        bool("ping", "Ping anzeigen", true);
    }

    @Override protected String title() { return null; }

    @Override
    protected void rows(MinecraftClient mc, List<Row> out, boolean preview) {
        int fps = mc.getCurrentFps();
        out.add(new Row("FPS", String.valueOf(fps), fps < 30 ? Gfx.BAD : 0));
        if (b("ping", true) && mc.getNetworkHandler() != null && mc.player != null) {
            var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (e != null) out.add(new Row("Ping", e.getLatency() + " ms", e.getLatency() > 150 ? Gfx.BAD : 0));
        }
    }
}
