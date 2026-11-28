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

    /** Groesse dieses Frames (vor Skalierung), von measure() gesetzt. */
    private int[] lastSize;

    /** Phase 1: Groesse ermitteln. null = nichts zu zeichnen. */
    public final int[] measure(MinecraftClient mc, boolean preview) {
        lastSize = size(mc, mc.textRenderer, preview);
        if (lastSize == null || lastSize[0] <= 0 || lastSize[1] <= 0) lastSize = null;
        return lastSize;
    }

    /** Wunsch-Position in GUI-Pixeln (gespeichert oder Standard). */
    public float[] desired(int sw, int sh, float w, float h) {
        float x = Math.max(0, Math.min(sw - w, px() * sw));
        float y = Math.max(0, Math.min(sh - h, py() * sh));
        return new float[]{x, y};
    }

    /** Vom Nutzer verschoben? (dann hat die Position Vorrang beim Ausweichen) */
    public boolean moved() { return Store.has(id, "x"); }

    /** Phase 2: an der (kollisionsfreien) Stelle zeichnen. */
    public final void drawAt(DrawContext ctx, MinecraftClient mc, float x, float y, boolean preview) {
        drawn = false;
        if (lastSize == null) return;
        float s = scale();
        bx = x; by = y; bw = lastSize[0] * s; bh = lastSize[1] * s; drawn = true;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(s, s);
        if (card()) Ui.card(ctx, 0, 0, lastSize[0], lastSize[1]);
        paint(ctx, mc, mc.textRenderer, lastSize[0], lastSize[1], preview);
        m.popMatrix();
    }

    /** Einzeln zeichnen (ohne Ausweichen), z. B. fuer das Scoreboard. */
    public final void render(DrawContext ctx, MinecraftClient mc, boolean preview) {
        drawn = false;
        int[] sz = measure(mc, preview);
        if (sz == null) return;
        float s = scale();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        float[] p = desired(sw, sh, sz[0] * s, sz[1] * s);
        float[] r = Layout.resolveFor(this, p[0], p[1], sz[0] * s, sz[1] * s, sw, sh);
        drawAt(ctx, mc, r[0], r[1], preview);
    }

    // Kleine Hilfen fuer Unterklassen
    protected static int text() { return Gfx.TEXT; }
    protected static int muted() { return Gfx.MUTED; }
}
