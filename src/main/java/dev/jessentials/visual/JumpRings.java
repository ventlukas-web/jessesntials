package dev.jessentials.visual;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustColorTransitionParticleEffect;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Jump-Ringe: beim Absprung (und optional beim Landen) breitet sich ein leuchtender Ring am Boden aus.
 * Mehrere Ringe gleichzeitig moeglich, damit auch schnelles Springen sauber aussieht.
 */
public class JumpRings extends Feature {
    private record Ring(double x, double y, double z, int[] age) {}
    private final List<Ring> rings = new ArrayList<>();
    private boolean wasGround = true;
    private double lastY;

    public JumpRings() {
        super("jumprings", "Jump-Ringe", "Leuchtender Ring am Boden beim Springen.", Category.VISUALS, false);
        bool("land", "Auch beim Landen", true);
        ints("size", "Größe", 2, List.of(1, 2, 3), List.of("Klein", "Mittel", "Groß"));
    }

    @Override
    public void tick(MinecraftClient mc) {
        var p = mc.player;
        if (p == null || mc.world == null) { rings.clear(); return; }
        boolean ground = p.isOnGround();
        double vy = p.getY() - lastY;
        lastY = p.getY();
        // Absprung: eben noch am Boden, jetzt in der Luft und auf dem Weg nach oben
        if (wasGround && !ground && (p.getVelocity().y > 0.02 || vy > 0.02)) rings.add(new Ring(p.getX(), p.getY(), p.getZ(), new int[]{0}));
        // Landung
        if (!wasGround && ground && b("land", true)) rings.add(new Ring(p.getX(), p.getY(), p.getZ(), new int[]{0}));
        wasGround = ground;
        if (rings.isEmpty() || mc.isPaused()) return;

        Gfx.apply();
        float scale = 0.6f + i("size", 2) * 0.35f;
        var fx = new DustColorTransitionParticleEffect(Gfx.ACC1 & 0xFFFFFF, Gfx.ACC2 & 0xFFFFFF, 1.2f);
        for (Iterator<Ring> it = rings.iterator(); it.hasNext(); ) {
            Ring r = it.next();
            int age = r.age()[0]++;
            double rad = (0.35 + age * 0.17) * scale;
            int pts = 20 + age * 2;
            for (int k = 0; k < pts; k++) {
                double a = k * Math.PI * 2 / pts;
                Particles.spawn(mc, fx, r.x() + Math.cos(a) * rad, r.y() + 0.12, r.z() + Math.sin(a) * rad, 0, 0.003, 0, 5);
            }
            if (age >= 9) it.remove();
        }
        while (rings.size() > 6) rings.remove(0);
    }
}
