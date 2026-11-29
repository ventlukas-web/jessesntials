package dev.jessentials.visual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import dev.jessentials.Gfx;

/** Gemeinsame Leuchtkugeln: Welt-Punkt auf den Bildschirm projizieren und weich mit Glow zeichnen (nur Ego-Sicht). */
final class Glow {
    final double ex, ey, ez, fx, fy, fz, rx, ry, rz, ux, uy, uz, focal;
    final int w, h;

    private Glow(MinecraftClient mc, DrawContext ctx) {
        var pl = mc.player;
        float td = mc.getRenderTickCounter().getTickProgress(true);
        Vec3d eye = pl.getCameraPosVec(td);
        ex = eye.x; ey = eye.y; ez = eye.z;
        double yaw = Math.toRadians(pl.getYaw(td)), pitch = Math.toRadians(pl.getPitch(td));
        fx = -Math.sin(yaw) * Math.cos(pitch); fy = -Math.sin(pitch); fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -Math.cos(yaw); ry = 0; rz = -Math.sin(yaw);
        ux = ry * fz - rz * fy; uy = rz * fx - rx * fz; uz = rx * fy - ry * fx;
        w = ctx.getScaledWindowWidth(); h = ctx.getScaledWindowHeight();
        focal = (h / 2.0) / Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
    }

    /** null, wenn nicht in Ego-Sicht. */
    static Glow of(MinecraftClient mc, DrawContext ctx) {
        if (mc.player == null || !mc.options.getPerspective().isFirstPerson()) return null;
        return new Glow(mc, ctx);
    }

    /** {tiefe, sx, sy} oder null, wenn hinter der Kamera / ausserhalb. */
    double[] project(double x, double y, double z) {
        double dx = x - ex, dy = y - ey, dz = z - ez;
        double d = dx * fx + dy * fy + dz * fz;
        if (d < 0.3) return null;
        double sx = w / 2.0 + (dx * rx + dy * ry + dz * rz) / d * focal;
        double sy = h / 2.0 - (dx * ux + dy * uy + dz * uz) / d * focal;
        if (sx < -30 || sy < -30 || sx > w + 30 || sy > h + 30) return null;
        return new double[]{d, sx, sy};
    }

    /** Pixel-Radius fuer eine Kugel der Weltgroesse size in Tiefe d. */
    float radius(double size, double d) { return (float) Math.max(0.8, Math.min(7, size * focal * 0.012 / d)); }

    static void orb(DrawContext ctx, float cx, float cy, float r, int col, float a, boolean glow) {
        if (a <= 0.02f) return;
        if (glow) {
            disc(ctx, cx, cy, r * 3.2f, Gfx.alpha(col, (int) (18 * a)));
            disc(ctx, cx, cy, r * 2.2f, Gfx.alpha(col, (int) (34 * a)));
            disc(ctx, cx, cy, r * 1.5f, Gfx.alpha(col, (int) (70 * a)));
        }
        disc(ctx, cx, cy, r, Gfx.alpha(col, (int) (200 * a)));
        disc(ctx, cx, cy, r * 0.45f, Gfx.alpha(Gfx.lerp(col, 0xFFFFFFFF, 0.6f), (int) (230 * a)));
    }

    static void disc(DrawContext ctx, float cx, float cy, float r, int col) {
        if (r < 0.6f) return;
        int ri = Math.max(1, Math.round(r));
        for (int dy = -ri; dy < ri; dy++) {
            double yy = dy + 0.5;
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - yy * yy)));
            if (half <= 0) continue;
            ctx.fill(Math.round(cx) - half, Math.round(cy) + dy, Math.round(cx) + half, Math.round(cy) + dy + 1, col);
        }
    }
}
