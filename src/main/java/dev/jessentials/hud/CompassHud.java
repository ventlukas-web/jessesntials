package dev.jessentials.hud;

import dev.jessentials.Gfx;
import dev.jessentials.core.HudFeature;
import dev.jessentials.tools.Waypoints;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Kompass-Band oben: Himmelsrichtungen, Grad und Wegpunkte als Marker. */
public class CompassHud extends HudFeature {
    private static final String[] DIRS = {"S", "SW", "W", "NW", "N", "NO", "O", "SO"};

    public CompassHud() {
        super("compass", "Kompass", "Kompass-Band mit Grad und Wegpunkt-Markern.", false, 0.38f, 0.02f);
        bool("wps", "Wegpunkte zeigen", true);
    }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) { return new int[]{200, 28}; }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        float yaw = mc.player == null ? 0 : mc.player.getYaw();
        double bear = ((yaw % 360) + 360) % 360;   // 0 = Sueden (Minecraft)
        double range = 90, half = w / 2.0 - 10;
        String deg = Math.round((bear + 180) % 360) + "°";
        ctx.drawText(tr, deg, (w - tr.getWidth(deg)) / 2, 3, Gfx.MUTED, false);
        for (int b = -105; b <= 105; b += 15) {
            double abs = Math.floor(bear / 15) * 15 + b, off = abs - bear;
            if (Math.abs(off) > range) continue;
            int px = (int) Math.round(w / 2.0 + off / range * half);
            int ab = (int) (((Math.round(abs) % 360) + 360) % 360);
            if (ab % 45 == 0) {
                String d = DIRS[ab / 45];
                ctx.drawTextWithShadow(tr, d, px - tr.getWidth(d) / 2, 13, d.equals("N") ? Gfx.ACC1 : Gfx.TEXT);
            } else ctx.fill(px, 15, px + 1, 19, Gfx.alpha(Gfx.MUTED, 0xA0));
        }
        if (b("wps", true) && mc.player != null) {
            for (Waypoints.Wp wp : Waypoints.here(mc)) {
                double dx = wp.x + 0.5 - mc.player.getX(), dz = wp.z + 0.5 - mc.player.getZ();
                double wb = ((Math.toDegrees(Math.atan2(-dx, dz)) % 360) + 360) % 360;
                double off = ((wb - bear + 540) % 360) - 180;
                boolean edge = Math.abs(off) > range;
                int px = (int) Math.round(w / 2.0 + Math.max(-range, Math.min(range, off)) / range * half);
                ctx.fill(px - 1, 22, px + 2, 25, edge ? Gfx.alpha(Gfx.ACC2, 0x70) : Gfx.ACC2);
            }
        }
        Gfx.hgrad(ctx, w / 2 - 6, h - 2, w / 2 + 6, h - 1, Gfx.ACC1, Gfx.ACC2);
    }
}
