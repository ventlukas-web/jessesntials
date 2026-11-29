package dev.jessentials.visual;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.particle.DustColorTransitionParticleEffect;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Jump-Ring aus leuchtenden Kugeln (gleicher Look wie die Luft-Partikel): breitet sich weich aus,
 * dreht sich leicht, Funken steigen auf, dann blendet alles aus. In der 3rd-Person: feine Staubpunkte.
 */
public class JumpRings extends Feature implements dev.jessentials.core.Overlay {
    private static final class Ring {
        double x, y, z; long start; float spin; final double[][] sparks;
        Ring(double x, double y, double z, Random rnd) {
            this.x = x; this.y = y; this.z = z; start = System.currentTimeMillis(); spin = rnd.nextFloat() * 6.28f;
            sparks = new double[10][];
            for (int i = 0; i < sparks.length; i++)
                sparks[i] = new double[]{rnd.nextDouble() * Math.PI * 2, 0.3 + rnd.nextDouble() * 0.6, 0.4 + rnd.nextDouble() * 0.6, rnd.nextDouble()};
        }
    }
    private final List<Ring> rings = new ArrayList<>();
    private final Random rnd = new Random();
    private boolean wasGround = true;
    private static final long LIFE = 650;

    public JumpRings() {
        super("jumprings", "Jump-Ringe", "Ring aus leuchtenden Partikeln beim Springen.", Category.VISUALS, false);
        bool("land", "Auch beim Landen", false);
        ints("size", "Größe", 2, List.of(1, 2, 3), List.of("Klein", "Mittel", "Groß"));
        ints("points", "Partikel", 2, List.of(1, 2, 3), List.of("Wenig", "Mittel", "Viel"));
        bool("sparks", "Aufsteigende Funken", true);
        bool("glow", "Glow", true);
    }

    private int points() { return switch (i("points", 2)) { case 1 -> 16; case 3 -> 40; default -> 26; }; }

    @Override
    public void tick(MinecraftClient mc) {
        var p = mc.player;
        if (p == null || mc.world == null) { rings.clear(); return; }
        boolean ground = p.isOnGround();
        if (wasGround && !ground && p.getVelocity().y > 0.02) rings.add(new Ring(p.getX(), p.getY(), p.getZ(), rnd));
        if (!wasGround && ground && b("land", false)) rings.add(new Ring(p.getX(), p.getY(), p.getZ(), rnd));
        wasGround = ground;
        long now = System.currentTimeMillis();
        rings.removeIf(r -> now - r.start > LIFE);
        while (rings.size() > 4) rings.remove(0);
        // 3rd-Person: keine Bildschirm-Kugeln moeglich -> feine Staubpunkte
        if (rings.isEmpty() || mc.isPaused() || mc.options.getPerspective().isFirstPerson()) return;
        Gfx.apply();
        for (Ring r : rings) {
            float t = (now - r.start) / (float) LIFE;
            double rad = radius(t);
            var fx = new DustColorTransitionParticleEffect(Gfx.ACC1 & 0xFFFFFF, Gfx.ACC2 & 0xFFFFFF, 0.55f);
            int n = points();
            for (int k = 0; k < n; k++) {
                double a = r.spin + t * 0.8 + k * Math.PI * 2 / n;
                Particles.spawn(mc, fx, r.x + Math.cos(a) * rad, r.y + 0.06, r.z + Math.sin(a) * rad, 0, 0, 0, 2);
            }
        }
    }

    private double radius(float t) {
        double maxR = 0.7 + i("size", 2) * 0.35;
        double ease = 1 - Math.pow(1 - t, 3);
        return 0.2 + (maxR - 0.2) * ease;
    }

    @Override
    public void overlay(DrawContext ctx, MinecraftClient mc) {
        if (rings.isEmpty()) return;
        Glow g = Glow.of(mc, ctx);
        if (g == null) return;
        Gfx.apply();
        boolean glow = b("glow", true), sparks = b("sparks", true);
        long now = System.currentTimeMillis();
        int n = points();
        for (Ring r : rings) {
            float t = Math.min(1f, (now - r.start) / (float) LIFE);
            float a = t < 0.15f ? t / 0.15f : 1f - (t - 0.15f) / 0.85f;
            a = (float) Math.pow(Math.max(0, a), 0.8);
            double rad = radius(t);
            for (int k = 0; k < n; k++) {
                double ang = r.spin + t * 0.8 + k * Math.PI * 2 / n;
                double[] s = g.project(r.x + Math.cos(ang) * rad, r.y + 0.08, r.z + Math.sin(ang) * rad);
                if (s == null) continue;
                int col = Gfx.lerp(Gfx.ACC1, Gfx.ACC2, (float) (0.5 + 0.5 * Math.sin(ang * 2 + t * 4)));
                Glow.orb(ctx, (float) s[1], (float) s[2], g.radius(0.55, s[0]), col, a, glow);
            }
            if (!sparks) continue;
            for (double[] sp : r.sparks) {
                double sr = rad * sp[1], up = t * sp[2] * 1.1;
                double[] s = g.project(r.x + Math.cos(sp[0]) * sr, r.y + 0.1 + up, r.z + Math.sin(sp[0]) * sr);
                if (s == null) continue;
                int col = Gfx.lerp(Gfx.ACC1, Gfx.ACC2, (float) sp[3]);
                Glow.orb(ctx, (float) s[1], (float) s[2], g.radius(0.4, s[0]), col, a * 0.85f, glow);
            }
        }
    }
}
