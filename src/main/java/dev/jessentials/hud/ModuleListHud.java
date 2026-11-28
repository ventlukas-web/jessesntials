package dev.jessentials.hud;

import dev.jessentials.Gfx;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Features;
import dev.jessentials.core.HudFeature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Liste aller eingeschalteten Features, rechtsbuendig, Farben im Theme-Verlauf. */
public class ModuleListHud extends HudFeature {
    private List<String> cache = new ArrayList<>();

    public ModuleListHud() {
        super("modlist", "Modul-Liste", "Zeigt alle eingeschalteten Features.", true, 0.86f, 0.10f);
        bool("huds", "HUDs mitzählen", false);
    }

    @Override protected boolean card() { return false; }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        List<String> l = new ArrayList<>();
        boolean huds = b("huds", false);
        for (Feature f : Features.all()) {
            if (f == this || !f.listed() || !f.isOn()) continue;
            if (!huds && f instanceof HudFeature) continue;
            l.add(f.name);
        }
        if (l.isEmpty() && preview) l.add("Modul-Liste");
        l.sort((a, b) -> tr.getWidth(b) - tr.getWidth(a));
        cache = l;
        if (l.isEmpty()) return null;
        int w = 0;
        for (String s : l) w = Math.max(w, tr.getWidth(s) + 10);
        return new int[]{w, l.size() * 12};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        int n = Math.max(1, cache.size() - 1);
        for (int i = 0; i < cache.size(); i++) {
            String s = cache.get(i);
            int tw = tr.getWidth(s) + 10, x = w - tw, y = i * 12;
            int col = Gfx.lerp(Gfx.ACC1, Gfx.ACC2, (float) i / n);
            Gfx.round(ctx, x, y, tw, 11, 0, Gfx.alpha(0xFF000000 | Gfx.BG, 0xB0));
            if (Gfx.R() < 3) ctx.fill(w - 2, y, w, y + 11, col);
            else Gfx.round(ctx, w - 3, y + 3, 2, 5, 0, col);
            ctx.drawTextWithShadow(tr, s, x + 4, y + 2, col);
        }
    }
}
