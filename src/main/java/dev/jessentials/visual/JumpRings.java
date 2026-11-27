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
 * Clean Jump-Ring: beim Absprung ein einziger, duenner Ring aus gleichmaessig verteilten feinen Punkten,
 * der sich ruhig ausbreitet und verschwindet. Kurze Lebensdauer, damit keine Spur stehen bleibt.
 */
public class JumpRings extends Feature {
    private record Ring(double x, double y, double z, int[] age) {}
    private final List<Ring> rings = new ArrayList<>();
    private boolean wasGround = true;
    private static final int STEPS = 7, POINTS = 36;

    public JumpRings() {
        super("jumprings", "Jump-Ringe", "Dünner, sauberer Ring am Boden beim Springen.", Category.VISUALS, false);
        bool("land", "Auch beim Landen", false);
        ints("size", "Größe", 2, List.of(1, 2, 3), List.of("Klein", "Mittel", "Groß"));
    }

    @Override
    public void tick(MinecraftClient mc) {
        var p = mc.player;
        if (p == null || mc.world == null) { rings.clear(); return; }
        boolean ground = p.isOnGround();
        if (wasGround && !ground && p.getVelocity().y > 0.02) rings.add(new Ring(p.getX(), p.getY(), p.getZ(), new int[]{0}));
        if (!wasGround && ground && b("land", false)) rings.add(new Ring(p.getX(), p.getY(), p.getZ(), new int[]{0}));
        wasGround = ground;
        if (rings.isEmpty() || mc.isPaused()) return;

        Gfx.apply();
        double maxR = 0.7 + i("size", 2) * 0.35;
        for (Iterator<Ring> it = rings.iterator(); it.hasNext(); ) {
            Ring r = it.next();
            int age = r.age()[0]++;
            float t = (age + 1) / (float) STEPS;
            double ease = 1 - (1 - t) * (1 - t);                 // schnell raus, weich auslaufen
            double rad = 0.25 + (maxR - 0.25) * ease;
            int from = Gfx.lerp(Gfx.ACC1, Gfx.ACC2, t) & 0xFFFFFF;
            var fx = new DustColorTransitionParticleEffect(from, Gfx.ACC2 & 0xFFFFFF, 0.55f);
            for (int k = 0; k < POINTS; k++) {
                double a = k * Math.PI * 2 / POINTS;
                Particles.spawn(mc, fx, r.x() + Math.cos(a) * rad, r.y() + 0.06, r.z() + Math.sin(a) * rad, 0, 0, 0, 2);
            }
            if (age + 1 >= STEPS) it.remove();
        }
        while (rings.size() > 3) rings.remove(0);
    }
}
