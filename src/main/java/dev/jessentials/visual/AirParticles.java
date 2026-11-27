package dev.jessentials.visual;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustColorTransitionParticleEffect;

import java.util.List;
import java.util.Random;

/**
 * Clean: wenige, gleich kleine Lichtpunkte in Theme-Farben, die ruhig nach oben treiben.
 * Kein Glitzer-Durcheinander, keine Riesen-Punkte.
 */
public class AirParticles extends Feature {
    private final Random rnd = new Random();

    public AirParticles() {
        super("air", "Luft-Partikel", "Ruhige, feine Lichtpunkte in Theme-Farben um dich herum.", Category.VISUALS, false);
        ints("density", "Dichte", 2, List.of(1, 2, 3), List.of("Wenig", "Mittel", "Viel"));
        ints("size", "Größe", 2, List.of(1, 2, 3), List.of("Fein", "Normal", "Größer"));
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.isPaused()) return;
        int dens = i("density", 2);
        // gleichmaessig: alle paar Ticks ein Punkt (Dichte = wie oft)
        int every = dens == 1 ? 4 : dens == 2 ? 2 : 1;
        if (mc.world.getTime() % every != 0) return;
        Gfx.apply();
        float size = i("size", 2) == 1 ? 0.45f : i("size", 2) == 2 ? 0.65f : 0.9f;
        double ang = rnd.nextDouble() * Math.PI * 2, dist = 2.5 + rnd.nextDouble() * 7.5;
        double x = mc.player.getX() + Math.cos(ang) * dist, z = mc.player.getZ() + Math.sin(ang) * dist;
        double y = mc.player.getY() + 0.3 + rnd.nextDouble() * 3.2;
        var fx = new DustColorTransitionParticleEffect(Gfx.ACC1 & 0xFFFFFF, Gfx.ACC2 & 0xFFFFFF, size);
        Particles.spawn(mc, fx, x, y, z, 0, 0.012, 0, 60);
    }
}
