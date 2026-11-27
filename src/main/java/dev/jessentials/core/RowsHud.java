package dev.jessentials.core;

import dev.jessentials.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** HUD als Karte mit Titel und Zeilen "Name ...... Wert". Unterklassen liefern nur die Zeilen. */
public abstract class RowsHud extends HudFeature {
    public record Row(String left, String right, int color) {
        public Row(String left, String right) { this(left, right, 0); }
    }

    private List<Row> cache = new ArrayList<>();
    private static final int PAD = 6, LH = 11;

    protected RowsHud(String id, String name, String desc, boolean on, float x, float y) { super(id, name, desc, on, x, y); }

    protected RowsHud(String id, String name, String desc, Category cat, boolean on, float x, float y) { super(id, name, desc, cat, on, x, y); }

    /** Titel der Karte; null = ohne Titel (kompakt). */
    protected String title() { return name; }

    protected abstract void rows(MinecraftClient mc, List<Row> out, boolean preview);

    protected int minWidth() { return 70; }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        List<Row> r = new ArrayList<>();
        rows(mc, r, preview);
        cache = r;
        if (r.isEmpty()) return null;
        int w = title() == null ? 0 : tr.getWidth(title()) + 6;
        for (Row row : r) w = Math.max(w, tr.getWidth(row.left()) + (row.right().isEmpty() ? 0 : 12 + tr.getWidth(row.right())));
        w = Math.max(minWidth(), w) + PAD * 2 + 2;
        int h = (title() == null ? 0 : 15) + r.size() * LH + PAD + 3;
        return new int[]{w, h};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        int x = PAD + 2, y = 5;
        if (title() != null) { Ui.title(ctx, tr, title(), x, y, w - x - PAD); y += 15; }
        for (Row r : cache) {
            boolean valueOnly = r.right().isEmpty();
            int c = r.color() != 0 ? r.color() : (valueOnly ? Gfx.TEXT : Gfx.MUTED);
            ctx.drawTextWithShadow(tr, r.left(), x, y, c);
            if (!valueOnly) {
                int vc = r.color() != 0 ? r.color() : Gfx.TEXT;
                ctx.drawTextWithShadow(tr, r.right(), w - PAD - tr.getWidth(r.right()), y, vc);
            }
            y += LH;
        }
    }
}
