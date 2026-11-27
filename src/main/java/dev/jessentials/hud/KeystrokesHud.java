package dev.jessentials.hud;

import dev.jessentials.Gfx;
import dev.jessentials.core.HudFeature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayDeque;

/** WASD, Maustasten mit CPS und Leertaste. Gedrueckte Tasten leuchten im Theme-Verlauf. */
public class KeystrokesHud extends HudFeature {
    private final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private boolean wasL, wasR;
    private static final int S = 20, G = 2;

    public KeystrokesHud() {
        super("keys", "Keystrokes", "Zeigt WASD, Maustasten (CPS) und Leertaste.", true, 0.01f, 0.72f);
        bool("mouse", "Maustasten + CPS", true);
        bool("space", "Leertaste", true);
    }

    @Override protected boolean card() { return false; }

    @Override
    public void tick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.attackKey.isPressed(), r = mc.options.useKey.isPressed();
        if (l && !wasL) left.add(now);
        if (r && !wasR) right.add(now);
        wasL = l; wasR = r;
        while (!left.isEmpty() && now - left.peekFirst() > 1000) left.pollFirst();
        while (!right.isEmpty() && now - right.peekFirst() > 1000) right.pollFirst();
    }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        int h = S * 2 + G;
        if (b("mouse", true)) h += G + 16;
        if (b("space", true)) h += G + 12;
        return new int[]{S * 3 + G * 2, h};
    }

    private static void key(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean down) {
        if (down) Gfx.hgrad(ctx, x, y, x + w, y + h, Gfx.ACC1, Gfx.ACC2);
        else {
            Gfx.round(ctx, x, y, w, h, 2, Gfx.alpha(0xFF000000 | Gfx.BG, 0xB8));
            Gfx.outline(ctx, x, y, w, h, Gfx.LINE);
        }
        ctx.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 7) / 2, down ? 0xFF1A1016 : Gfx.TEXT, !down);
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        var o = mc.options;
        key(ctx, tr, S + G, 0, S, S, "W", o.forwardKey.isPressed());
        key(ctx, tr, 0, S + G, S, S, "A", o.leftKey.isPressed());
        key(ctx, tr, S + G, S + G, S, S, "S", o.backKey.isPressed());
        key(ctx, tr, (S + G) * 2, S + G, S, S, "D", o.rightKey.isPressed());
        int y = (S + G) * 2;
        if (b("mouse", true)) {
            int half = (w - G) / 2;
            key(ctx, tr, 0, y, half, 16, "LMB " + left.size(), o.attackKey.isPressed());
            key(ctx, tr, half + G, y, w - half - G, 16, "RMB " + right.size(), o.useKey.isPressed());
            y += 16 + G;
        }
        if (b("space", true)) key(ctx, tr, 0, y, w, 12, "———", o.jumpKey.isPressed());
    }
}
