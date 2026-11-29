package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.tools.Notes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.util.List;

/** Notizen-Fenster: neue Notiz schreiben (Enter oder Knopf), Liste mit Loeschen pro Notiz, Seiten. */
public class NotesScreen extends JScreen {
    private static int page;
    private TextFieldWidget input;
    private int px, py, pw, ph, rows;

    public NotesScreen(Screen parent) { super("Notizen", parent); }

    @Override
    protected void build() {
        pw = Math.min(380, width - 20); ph = Math.min(300, height - 16);
        px = (width - pw) / 2; py = (height - ph) / 2;
        input = field(px + 14, py + 30, pw - 28 - 76, 18, "", 200, null);
        input.setPlaceholder(net.minecraft.text.Text.literal("Neue Notiz …"));
        setInitialFocus(input);
        button("Hinzufügen", this::add, px + pw - 14 - 72, py + 30, 72, 18, ACCENT);

        List<String> n = Notes.all();
        int y0 = py + 58, rowH = 20;
        rows = Math.max(1, (py + ph - 34 - y0) / rowH);
        int pages = Math.max(1, (n.size() + rows - 1) / rows);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int k = 0; k < rows; k++) {
            int i = page * rows + k;
            if (i >= n.size()) break;
            final int idx = i;
            button("✕", () -> { Notes.remove(idx); clearAndInit(); }, px + pw - 14 - 20, y0 + k * rowH, 20, 16, PLAIN);
        }
        int by = py + ph - 26;
        if (pages > 1) {
            final int pg = page + 1, all = pages;
            button("◀", () -> { page = Math.max(0, page - 1); clearAndInit(); }, px + 14, by, 24, 18, PLAIN);
            button("▶", () -> { page++; clearAndInit(); }, px + 42, by, 24, 18, PLAIN);
            button(() -> pg + "/" + all, () -> {}, px + 70, by, 34, 18, () -> GHOST);
        }
        button("Alle löschen", () -> { Notes.clear(); clearAndInit(); }, px + pw - 14 - 72 - 4 - 84, by, 84, 18, PLAIN);
        button("Fertig", this::close, px + pw - 14 - 72, by, 72, 18, ACCENT);
    }

    private void add() {
        String t = input.getText();
        if (t == null || t.isBlank()) return;
        Notes.add(t);
        page = Math.max(0, (Notes.all().size() - 1) / Math.max(1, rows));
        clearAndInit();
    }

    @Override
    public void tick() {
        super.tick();
        // Enter im Eingabefeld = hinzufuegen (ohne Tastatur-API: Feld pruefen, ob Enter gedrueckt wurde)
        if (input != null && input.isFocused() && org.lwjgl.glfw.GLFW.glfwGetKey(client.getWindow().getHandle(), org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) == org.lwjgl.glfw.GLFW.GLFW_PRESS
            && !input.getText().isBlank()) add();
    }

    @Override
    protected void background(DrawContext ctx, int mx, int my) { panel(ctx, px, py, pw, ph); }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        logo(ctx, px + 14, py + 10);
        ctx.drawText(textRenderer, "Notizen", px + 14 + logoW() + 8, py + 10, Gfx.MUTED, false);
        List<String> n = Notes.all();
        int y0 = py + 58;
        if (n.isEmpty()) ctx.drawText(textRenderer, "Noch keine Notizen.", px + 14, y0 + 4, Gfx.MUTED, false);
        for (int k = 0; k < rows; k++) {
            int i = page * rows + k;
            if (i >= n.size()) break;
            int y = y0 + k * 20;
            Gfx.box(ctx, px + 14, y, pw - 28 - 24, 16, Gfx.TILE, 0);
            String t = (i + 1) + ". " + n.get(i);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(t, pw - 28 - 34), px + 19, y + 4, Gfx.TEXT, false);
        }
    }
}
