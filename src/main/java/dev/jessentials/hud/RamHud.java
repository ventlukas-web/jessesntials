package dev.jessentials.hud;

import dev.jessentials.Gfx;
import dev.jessentials.core.HudFeature;
import dev.jessentials.core.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class RamHud extends HudFeature {
    public RamHud() {
        super("ram", "RAM", "Belegter Arbeitsspeicher von Minecraft.", false, 0.01f, 0.58f);
    }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) { return new int[]{110, 24}; }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
        float f = max <= 0 ? 0 : used / (float) max;
        ctx.drawTextWithShadow(tr, "RAM", 8, 4, Gfx.MUTED);
        String v = used + " / " + max + " MB";
        ctx.drawTextWithShadow(tr, v, w - 6 - tr.getWidth(v), 4, f > 0.9f ? Gfx.BAD : Gfx.TEXT);
        Ui.bar(ctx, 8, 16, w - 14, 3, f);
    }
}
