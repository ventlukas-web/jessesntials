package dev.jessentials.hud;

import dev.jessentials.core.RowsHud;
import net.minecraft.client.MinecraftClient;

import java.util.List;

public class CoordsHud extends RowsHud {
    public CoordsHud() {
        super("coords", "Koordinaten", "XYZ, Blickrichtung und Biom.", true, 0.01f, 0.52f);
        bool("dir", "Richtung", true);
        bool("biome", "Biom", false);
        bool("nether", "Nether-Umrechnung", false);
        bool("hide", "Verstecken (Streamer-Schutz)", false);
    }

    @Override protected String title() { return null; }

    private static String dir(net.minecraft.util.math.Direction d) {
        return switch (d) {
            case NORTH -> "Norden (-Z)";
            case SOUTH -> "Süden (+Z)";
            case EAST -> "Osten (+X)";
            case WEST -> "Westen (-X)";
            default -> d.asString();
        };
    }

    @Override
    protected void rows(MinecraftClient mc, List<Row> out, boolean preview) {
        var p = mc.player;
        if (p == null) { if (preview) out.add(new Row("XYZ", "120 64 -340")); return; }
        boolean hide = b("hide", false);
        int x = (int) Math.floor(p.getX()), y = (int) Math.floor(p.getY()), z = (int) Math.floor(p.getZ());
        out.add(new Row("XYZ", hide ? "versteckt" : x + " " + y + " " + z));
        if (b("dir", true)) out.add(new Row("Blick", dir(p.getHorizontalFacing())));
        if (b("nether", false) && !hide && mc.world != null) {
            boolean inNether = mc.world.getRegistryKey() == net.minecraft.world.World.NETHER;
            out.add(new Row(inNether ? "Oberwelt" : "Nether", inNether ? (x * 8) + " " + (z * 8) : (x / 8) + " " + (z / 8)));
        }
        if (b("biome", false) && mc.world != null) {
            String b = mc.world.getBiome(p.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?");
            out.add(new Row("Biom", b.replace('_', ' ')));
        }
    }
}
