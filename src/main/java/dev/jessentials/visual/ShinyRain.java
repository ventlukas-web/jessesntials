package dev.jessentials.visual;

import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Realistischer, glaenzender Regen (nur Client-Partikel, zusaetzlich zum normalen Regen):
 * - in der Luft: lange, schmale Tropfen-Streifen aus mehreren Lichtpunkten, die schnell und leicht schraeg im Wind fallen,
 *   in drei Tiefen (nah = groesser und schneller, fern = feiner), dazu echte Wassertropfen, die mit Schwerkraft fallen
 * - am Boden: funkelnde Spritzer, feiner Spruehnebel und schimmernde Pfuetzen-Ringe
 */
public class ShinyRain extends Feature {
    private final Random rnd = new Random();
    private final List<double[]> puddles = new ArrayList<>();
    // Wind: Richtung aendert sich langsam, Staerke schwankt in Boeen
    private double windAngle = Math.random() * Math.PI * 2, windPhase;
    private static final int[][] COLORS = {
        {0xF2FAFF, 0xB9DCF7},   // hell, glaenzend
        {0xDCEFFF, 0x9CC8EE},
        {0xC9E2F7, 0x86B4DD}    // etwas dunkler fuer Tiefe
    };

    public ShinyRain() {
        super("shinyrain", "Glänzender Regen", "Realistischer Regen: Streifen im Wind, echte Tropfen, Spritzer, Pfützen.", Category.VISUALS, false);
        ints("density", "Dichte", 2, List.of(1, 2, 3), List.of("Wenig", "Mittel", "Viel"));
        bool("wind", "Wind (schräger Regen)", true);
        bool("drops", "Echte Wassertropfen", true);
        bool("puddles", "Pfützen-Ringe", true);
        bool("mist", "Sprühnebel am Boden", true);
    }

    private boolean rainsAt(MinecraftClient mc, int bx, int top, int bz) {
        return mc.world.getBiome(new BlockPos(bx, top, bz)).value().hasPrecipitation();
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.isPaused()) return;
        float g = mc.world.getRainGradient(1f);
        if (g < 0.15f) { puddles.clear(); return; }
        int dens = i("density", 2);
        double px = mc.player.getX(), py = mc.player.getEyeY(), pz = mc.player.getZ();

        // Wind langsam veraendern
        windPhase += 0.02;
        windAngle += (rnd.nextDouble() - 0.5) * 0.01;
        double gust = b("wind", true) ? 0.10 + 0.08 * Math.sin(windPhase) + (mc.world.isThundering() ? 0.12 : 0) : 0;
        double wx = Math.cos(windAngle) * gust, wz = Math.sin(windAngle) * gust;

        // ---- Streifen in der Luft (drei Tiefen) ----
        int streaks = (int) Math.ceil(dens * 9 * g);
        for (int k = 0; k < streaks; k++) {
            int layer = rnd.nextInt(10) < 4 ? 0 : (rnd.nextInt(10) < 6 ? 1 : 2);     // 0 = nah, 2 = fern
            double dist = layer == 0 ? 1.5 + rnd.nextDouble() * 4 : layer == 1 ? 5 + rnd.nextDouble() * 6 : 11 + rnd.nextDouble() * 8;
            double ang = rnd.nextDouble() * Math.PI * 2;
            double x = px + Math.cos(ang) * dist, z = pz + Math.sin(ang) * dist;
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            int top = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
            if (top <= mc.world.getBottomY() || !rainsAt(mc, bx, top, bz)) continue;
            double y = Math.max(top + 1.0, py + 3.0 + rnd.nextDouble() * 6.0);
            if (y <= top + 0.5) continue;
            double speed = layer == 0 ? 1.45 : layer == 1 ? 1.25 : 1.05;
            float size = layer == 0 ? 0.42f : layer == 1 ? 0.32f : 0.24f;
            int[] c = COLORS[layer];
            var fx = new DustColorTransitionParticleEffect(c[0], c[1], size);
            int life = Math.max(2, (int) ((y - top) / speed));
            // Ein Streifen = 4 Punkte uebereinander, die gemeinsam fallen -> wirkt wie ein langer Tropfen
            double len = layer == 0 ? 0.55 : 0.4;
            for (int s = 0; s < 4; s++) {
                double off = s * len / 3.0;
                Particles.spawn(mc, fx, x - wx * off * 2, y + off, z - wz * off * 2, wx, -speed, wz, life);
            }
        }

        // ---- Echte Wassertropfen (fallen mit Schwerkraft, platschen am Boden) ----
        if (b("drops", true)) {
            int drops = (int) Math.ceil(dens * 3 * g);
            for (int k = 0; k < drops; k++) {
                double ang = rnd.nextDouble() * Math.PI * 2, dist = 1 + rnd.nextDouble() * 7;
                double x = px + Math.cos(ang) * dist, z = pz + Math.sin(ang) * dist;
                int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
                int top = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
                if (top <= mc.world.getBottomY() || !rainsAt(mc, bx, top, bz)) continue;
                double y = Math.max(top + 1.5, py + 1.0 + rnd.nextDouble() * 3.0);
                Particles.spawn(mc, ParticleTypes.FALLING_WATER, x, y, z, 0, 0, 0, 0);
            }
        }

        // ---- Boden: Spritzer, Funkeln, Nebel, Pfuetzen ----
        int ground = (int) Math.ceil(dens * 6 * g);
        for (int k = 0; k < ground; k++) {
            double ang = rnd.nextDouble() * Math.PI * 2, dist = 0.5 + rnd.nextDouble() * 10.0;
            int bx = (int) Math.floor(px + Math.cos(ang) * dist), bz = (int) Math.floor(pz + Math.sin(ang) * dist);
            int top = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
            if (top <= mc.world.getBottomY() || !rainsAt(mc, bx, top, bz)) continue;
            double x = bx + rnd.nextDouble(), z = bz + rnd.nextDouble();
            Particles.spawn(mc, ParticleTypes.SPLASH, x, top + 0.05, z, (rnd.nextDouble() - 0.5) * 0.1, 0.15, (rnd.nextDouble() - 0.5) * 0.1, 0);
            if (rnd.nextInt(4) == 0) Particles.spawn(mc, ParticleTypes.END_ROD, x, top + 0.06, z, 0, 0.015, 0, 5);
            if (b("mist", true) && rnd.nextInt(5) == 0)
                Particles.spawn(mc, new DustColorTransitionParticleEffect(0xE8F2FA, 0xCFE0EE, 1.6f), x, top + 0.15, z, wx * 0.3, 0.004, wz * 0.3, 18);
            if (b("puddles", true) && puddles.size() < 45 && rnd.nextInt(3) == 0) puddles.add(new double[]{x, top + 0.03, z, 0});
        }
        for (Iterator<double[]> it = puddles.iterator(); it.hasNext(); ) {
            double[] r = it.next();
            double rad = 0.08 + r[3] * 0.06;
            for (int k = 0; k < 10; k++) {
                double a = k * Math.PI * 2 / 10;
                Particles.spawn(mc, new DustColorTransitionParticleEffect(0xFFFFFF, 0xBFE0FF, 0.33f), r[0] + Math.cos(a) * rad, r[1], r[2] + Math.sin(a) * rad, 0, 0, 0, 2);
            }
            if (++r[3] > 7) it.remove();
        }
    }
}
