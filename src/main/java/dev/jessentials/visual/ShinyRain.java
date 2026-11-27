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

/** Glaenzender Regen: helle, glitzernde Tropfen, funkelnde Spritzer und schimmernde Pfuetzen-Ringe (nur Client-Partikel). */
public class ShinyRain extends Feature {
    private final Random rnd = new Random();
    private final List<double[]> puddles = new ArrayList<>();
    private static final int DROP_A = 0xEAF6FF, DROP_B = 0x9CCBF5;

    public ShinyRain() {
        super("shinyrain", "Glänzender Regen", "Regen glitzert: helle Tropfen, Funkeln und Pfützen-Ringe.", Category.VISUALS, false);
        ints("density", "Dichte", 2, List.of(1, 2, 3), List.of("Wenig", "Mittel", "Viel"));
        bool("puddles", "Pfützen-Ringe", true);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.isPaused()) return;
        float g = mc.world.getRainGradient(1f);
        if (g < 0.15f) { puddles.clear(); return; }
        int n = (int) Math.ceil(i("density", 2) * 7 * g);
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        for (int k = 0; k < n; k++) {
            double ang = rnd.nextDouble() * Math.PI * 2, dist = 0.5 + rnd.nextDouble() * 11.0;
            int bx = (int) Math.floor(px + Math.cos(ang) * dist), bz = (int) Math.floor(pz + Math.sin(ang) * dist);
            int top = mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
            if (top <= mc.world.getBottomY()) continue;
            if (!mc.world.getBiome(new BlockPos(bx, top, bz)).value().hasPrecipitation()) continue;
            double x = bx + rnd.nextDouble(), z = bz + rnd.nextDouble();
            double y0 = Math.min(top + 9.0, py + 7.0 + rnd.nextDouble() * 3.0);
            if (y0 > top + 0.3) {
                Particles.spawn(mc, new DustColorTransitionParticleEffect(DROP_A, DROP_B, 0.55f), x, y0, z, 0, -0.95, 0,
                    Math.max(2, (int) ((y0 - top) / 0.95)));
            }
            // Funkeln beim Aufprall
            if (rnd.nextInt(3) == 0) Particles.spawn(mc, ParticleTypes.END_ROD, x, top + 0.05, z, 0, 0.02, 0, 6);
            else Particles.spawn(mc, ParticleTypes.RAIN, x, top + 0.02, z, 0, 0, 0, 0);
            if (b("puddles", true) && puddles.size() < 40 && rnd.nextInt(3) == 0) puddles.add(new double[]{x, top + 0.03, z, 0});
        }
        for (Iterator<double[]> it = puddles.iterator(); it.hasNext(); ) {
            double[] r = it.next();
            double rad = 0.08 + r[3] * 0.06;
            for (int k = 0; k < 10; k++) {
                double a = k * Math.PI * 2 / 10;
                Particles.spawn(mc, new DustColorTransitionParticleEffect(0xFFFFFF, 0xBFE0FF, 0.35f), r[0] + Math.cos(a) * rad, r[1], r[2] + Math.sin(a) * rad, 0, 0, 0, 2);
            }
            if (++r[3] > 7) it.remove();
        }
    }
}
