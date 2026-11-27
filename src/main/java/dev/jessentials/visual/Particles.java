package dev.jessentials.visual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleEffect;

/** Partikel direkt ueber den Partikel-Manager erzeugen (unabhaengig von der Partikel-Einstellung) mit eigener Lebensdauer. */
final class Particles {
    private Particles() {}

    static void spawn(MinecraftClient mc, ParticleEffect e, double x, double y, double z, double vx, double vy, double vz, int maxAge) {
        try {
            var p = mc.particleManager.addParticle(e, x, y, z, vx, vy, vz);
            if (p != null && maxAge > 0) p.setMaxAge(maxAge);
        } catch (Throwable ignored) {}
    }
}
