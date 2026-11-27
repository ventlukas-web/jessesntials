package dev.jessentials.core;

import dev.jessentials.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Feature mit eigenem HUD-Element. Die Basis kuemmert sich um Position (verschiebbar im HUD-Editor),
 * Groesse (globale HUD-Groesse), Karte im Jessi-Design und die Flaeche fuer den Editor.
 */
public abstract class HudFeature extends Feature {
    /** Standard-Position als Anteil der Bildschirmgroesse. */
    private final float defX, defY;
    /** Zuletzt gezeichnete Flaeche in GUI-Pixeln: x, y, w, h (nach Skalierung). */
    public float bx, by, bw, bh;
    public boolean drawn;

    protected HudFeature(String id, String name, String desc, boolean defaultOn, float defX, float defY) {
        super(id, name, desc, Category.HUD, defaultOn);
        this.defX = defX; this.defY = defY;
    }

    protected HudFeature(String id, String name, String desc, Category cat, boolean defaultOn, float defX, float defY) {
        super(id, name, desc, cat, defaultOn);
        this.defX = defX; this.defY = defY;
    }

    /** Breite und Hoehe des Inhalts (vor Skalierung). Null = nichts zeichnen. */
    protected abstract int[] size(MinecraftClient mc, TextRenderer tr, boolean preview);

    /** Inhalt bei (0,0) zeichnen; die Karte ist schon gezeichnet, wenn card() true liefert. */
    protected abstract void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview);

    /** true = wird nicht im normalen HUD-Durchlauf gezeichnet, sondern an eigener Stelle (z. B. Scoreboard). */
    public boolean ownPass() { return false; }

    /** Karte (Hintergrund) automatisch zeichnen? */
    protected boolean card() { return true; }

    public float px() { return Store.num(id, "x", defX); }
    public float py() { return Store.num(id, "y", defY); }

    public void moveTo(float fx, float fy) {
        Store.put(id, "x", Math.max(0f, Math.min(1f, fx)));
        Store.put(id, "y", Math.max(0f, Math.min(1f, fy)));
    }

    public void resetPos() { Store.put(id, "x", null); Store.put(id, "y", null); }

    public static float scale() { return Store.num("hud", "scale", 1.0f); }

    /** Wird vom HUD-Renderer aufgerufen. */
    public final void render(DrawContext ctx, MinecraftClient mc, boolean preview) {
        drawn = false;
        TextRenderer tr = mc.textRenderer;
        int[] sz = size(mc, tr, preview);
        if (sz == null || sz[0] <= 0 || sz[1] <= 0) return;
        float s = scale();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        float w = sz[0] * s, h = sz[1] * s;
        float x = Math.max(0, Math.min(sw - w, px() * sw));
        float y = Math.max(0, Math.min(sh - h, py() * sh));
        bx = x; by = y; bw = w; bh = h; drawn = true;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(s, s);
        if (card()) Ui.card(ctx, 0, 0, sz[0], sz[1]);
        paint(ctx, mc, tr, sz[0], sz[1], preview);
        m.popMatrix();
    }

    // Kleine Hilfen fuer Unterklassen
    protected static int text() { return Gfx.TEXT; }
    protected static int muted() { return Gfx.MUTED; }
}
