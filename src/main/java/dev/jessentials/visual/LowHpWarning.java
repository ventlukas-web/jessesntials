package dev.jessentials.visual;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Overlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.List;

/** Roter, pulsierender Bildrand + Hinweis und Ton, wenn deine Leben unter die Grenze fallen. */
public class LowHpWarning extends Feature implements Overlay {
    private boolean low;

    public LowHpWarning() {
        super("lowhp", "Low-HP-Warnung", "Warnt mit rotem Rand und Ton bei wenig Leben.", Category.VISUALS, false);
        ints("hp", "Warnen ab", 6, List.of(4, 6, 8, 10), List.of("2 Herzen", "3 Herzen", "4 Herzen", "5 Herzen"));
        bool("sound", "Ton", true);
        bool("text", "Text in der Mitte", true);
    }

    private boolean isLow(MinecraftClient mc) {
        var p = mc.player;
        return p != null && !p.isCreative() && !p.isSpectator() && p.isAlive() && p.getHealth() + p.getAbsorptionAmount() <= i("hp", 6);
    }

    @Override
    public void tick(MinecraftClient mc) {
        boolean now = isLow(mc);
        if (now && !low && b("sound", true) && mc.player != null) mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 1.0f, 0.6f);
        low = now;
    }

    @Override
    public void overlay(DrawContext ctx, MinecraftClient mc) {
        if (!isLow(mc)) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 180.0));
        int a = (int) (60 + 90 * pulse);
        int edge = 28;
        ctx.fillGradient(0, 0, w, edge, Gfx.alpha(0xFFFF2030, a), 0x00FF2030);
        ctx.fillGradient(0, h - edge, w, h, 0x00FF2030, Gfx.alpha(0xFFFF2030, a));
        for (int i = 0; i < edge; i += 2) {
            int ca = a * (edge - i) / edge;
            ctx.fill(i, 0, i + 2, h, Gfx.alpha(0xFFFF2030, ca / 2));
            ctx.fill(w - i - 2, 0, w - i, h, Gfx.alpha(0xFFFF2030, ca / 2));
        }
        if (b("text", true) && mc.player != null) {
            String t = "WENIG LEBEN  " + String.format(java.util.Locale.ROOT, "%.1f", mc.player.getHealth() / 2f) + " ❤";
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal(t).styled(s -> s.withBold(true)),
                (w - mc.textRenderer.getWidth(t) - 4) / 2, h / 2 + 20, Gfx.alpha(0xFFFF5A5A, 155 + (int) (100 * pulse)));
        }
    }
}
