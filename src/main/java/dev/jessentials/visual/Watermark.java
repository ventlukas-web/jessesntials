package dev.jessentials.visual;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.HudFeature;
import dev.jessentials.core.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** "JESSENTIALS"-Wasserzeichen ingame (verschiebbar) und oben rechts in allen Menues. */
public class Watermark extends HudFeature {
    public Watermark() {
        super("watermark", "Wasserzeichen", "Jessentials-Schriftzug ingame und in Menüs.", Category.VISUALS, true, 0.005f, 0.005f);
        bool("menus", "In allen Menüs", true);
        bool("ingame", "Ingame anzeigen", true);
        bool("sub", "\"by JessiTTV\" zeigen", true);
    }

    @Override public boolean listed() { return false; }

    @Override protected boolean card() { return false; }

    @Override
    public void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
                if (!isOn() || !b("menus", true)) return;
                if (s instanceof dev.jessentials.ui.JScreen) return; // eigene Screens haben schon das Logo
                TextRenderer tr = client.textRenderer;
                String t = "JESSENTIALS";
                int x = s.width - tr.getWidth(t) - 6, tw = tr.getWidth(t);
                for (var e : s.children())
                    if (e instanceof net.minecraft.client.gui.widget.ClickableWidget cw && cw.visible
                        && cw.getX() < x + tw + 2 && cw.getX() + cw.getWidth() > x - 2 && cw.getY() < 16 && cw.getY() + cw.getHeight() > 3) return;
                Gfx.apply();
                Ui.gradient(ctx, tr, t, x, 5);
            }));
    }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        if (!b("ingame", true) && !preview) return null;
        int w = tr.getWidth("JESSENTIALS") + 4;
        if (b("sub", true)) w = Math.max(w, tr.getWidth("by JessiTTV") + 4);
        return new int[]{w, b("sub", true) ? 20 : 10};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        Ui.gradient(ctx, tr, "JESSENTIALS", 2, 1);
        if (b("sub", true)) ctx.drawTextWithShadow(tr, "by JessiTTV", 2, 11, Gfx.alpha(Gfx.MUTED, 0xD0));
    }
}
