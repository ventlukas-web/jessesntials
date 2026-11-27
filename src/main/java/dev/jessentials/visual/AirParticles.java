package dev.jessentials.visual;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.util.List;
import java.util.Random;

/** Weiche Lichtpunkte in Theme-Farben, die um dich herum in der Luft treiben, dazu leichter Glitzer. */
public class AirParticles extends Feature {
    private final Random rnd = new Random();

    public AirParticles() {
        super("air", "Luft-Partikel", "Schwebende Lichtpunkte in Theme-Farben um dich herum.", Category.VISUALS, false);
        ints("density", "Dichte", 2, List.of(1, 2, 3), List.of("Wenig", "Mittel", "Viel"));
        bool("sparkle", "Glitzer", true);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.isPaused()) return;
        Gfx.apply();
        int dens = i("density", 2);
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        for (int k = 0; k < dens * 2; k++) {
            double ang = rnd.nextDouble() * Math.PI * 2, dist = 1.5 + rnd.nextDouble() * (6.0 + dens * 3.0);
            float size = rnd.nextFloat() < 0.18f ? 2.4f + rnd.nextFloat() : 0.8f + rnd.nextFloat() * 1.3f;
            var fx = new DustColorTransitionParticleEffect(Gfx.ACC1 & 0xFFFFFF, Gfx.ACC2 & 0xFFFFFF, size);
            Particles.spawn(mc, fx, px + Math.cos(ang) * dist, py - 0.5 + rnd.nextDouble() * 5.0, pz + Math.sin(ang) * dist,
                (rnd.nextDouble() - 0.5) * 0.02, 0.01 + rnd.nextDouble() * 0.02, (rnd.nextDouble() - 0.5) * 0.02, 30 + rnd.nextInt(25));
        }
        if (b("sparkle", true) && mc.world.getTime() % 4 == 0) {
            for (int k = 0; k < dens; k++) {
                double ang = rnd.nextDouble() * Math.PI * 2, dist = 1.0 + rnd.nextDouble() * 8.0;
                Particles.spawn(mc, ParticleTypes.END_ROD, px + Math.cos(ang) * dist, py + rnd.nextDouble() * 4.0, pz + Math.sin(ang) * dist, 0, 0.01, 0, 20);
            }
        }
    }
}
