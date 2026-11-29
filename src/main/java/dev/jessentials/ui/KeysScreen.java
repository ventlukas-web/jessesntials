package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.Jessentials;
import dev.jessentials.core.Feature;
import dev.jessentials.core.FeatureKeys;
import dev.jessentials.core.Features;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Tasten waehlen: links die Jessentials-Tasten (Menue, Chat, HUD-Editor, Fullbright, Screenshot),
 * rechts eine Taste pro Feature zum An/Aus-Schalten. Klick auf die Taste, dann neue Taste druecken;
 * ESC entfernt die Belegung.
 */
public class KeysScreen extends JScreen {
    private record Row(String name, java.util.function.IntSupplier get, java.util.function.IntConsumer set) {}
    private final List<Row> left = new ArrayList<>(), right = new ArrayList<>();
    private Row waiting;
    private final List<Object[]> labels = new ArrayList<>();
    private static int page;
    private boolean ready;   // erst nach dem Loslassen aller Tasten neu abfragen

    public KeysScreen(Screen parent) { super("Tasten", parent); }

    private static int code(KeyBinding k) {
        try { return InputUtil.fromTranslationKey(k.getBoundKeyTranslationKey()).getCode(); } catch (Throwable t) { return -1; }
    }

    private static void bind(KeyBinding k, int code) {
        k.setBoundKey(code < 0 ? InputUtil.UNKNOWN_KEY : InputUtil.Type.KEYSYM.createFromCode(code));
        KeyBinding.updateKeysByCode();
        MinecraftClient.getInstance().options.write();
    }

    @Override
    protected void build() {
        left.clear(); right.clear(); labels.clear();
        left.add(new Row("Menü öffnen", () -> code(Jessentials.menuKey), c -> bind(Jessentials.menuKey, c)));
        left.add(new Row("Twitch-Chat ein/aus", () -> code(Jessentials.chatKey), c -> bind(Jessentials.chatKey, c)));
        left.add(new Row("HUD-Editor", () -> code(Jessentials.hudKey), c -> bind(Jessentials.hudKey, c)));
        left.add(new Row("Fullbright", () -> code(Jessentials.fullbrightKey), c -> bind(Jessentials.fullbrightKey, c)));
        left.add(new Row("Screenshot ohne HUD", () -> code(Jessentials.shotKey), c -> bind(Jessentials.shotKey, c)));
        left.add(new Row("Rechner öffnen", () -> code(Jessentials.calcKey), c -> bind(Jessentials.calcKey, c)));
        left.add(new Row("Notizen öffnen", () -> code(Jessentials.notesKey), c -> bind(Jessentials.notesKey, c)));
        left.add(new Row("Timer & Stoppuhr öffnen", () -> code(Jessentials.timerKey), c -> bind(Jessentials.timerKey, c)));
        for (Feature f : Features.all()) {
            if (!f.hasToggle() || f.id.equals("fullbright")) continue;
            right.add(new Row(f.name, () -> FeatureKeys.get(f), c -> FeatureKeys.set(f, c)));
        }

        int colW = Math.min(240, (width - 44) / 2), x1 = (width - colW * 2 - 16) / 2, x2 = x1 + colW + 16;
        int y0 = 52, rowH = 20, keyW = 84;
        int bottom = height - 40;
        int perPage = Math.max(1, (bottom - y0) / rowH);
        int pages = Math.max(1, (right.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < left.size(); i++) addKey(left.get(i), x1, y0 + i * rowH, colW, keyW);
        for (int k = 0; k < perPage; k++) {
            int i = page * perPage + k;
            if (i >= right.size()) break;
            addKey(right.get(i), x2, y0 + k * rowH, colW, keyW);
        }
        if (pages > 1) {
            final int pg = page + 1, all = pages;
            button("◀", () -> { page = Math.max(0, page - 1); clearAndInit(); }, x2, bottom + 2, 24, 16, PLAIN);
            button("▶", () -> { page++; clearAndInit(); }, x2 + 28, bottom + 2, 24, 16, PLAIN);
            button(() -> pg + "/" + all, () -> {}, x2 + 56, bottom + 2, 30, 16, () -> GHOST);
        }
        button("Alle Feature-Tasten löschen", () -> { for (Feature f : Features.all()) FeatureKeys.set(f, -1); }, x1, height - 26, 150, 18, PLAIN);
        button("Fertig", this::close, width - 14 - 70, height - 26, 70, 18, ACCENT);
    }

    private void addKey(Row r, int x, int y, int colW, int keyW) {
        button(() -> r == waiting ? "> Taste <" : FeatureKeys.name(r.get().getAsInt()), () -> { waiting = r; ready = false; },
            x + colW - keyW, y, keyW, 18, () -> r == waiting ? ACCENT : PLAIN);
        labels.add(new Object[]{r.name(), x, y});
    }

    @Override
    protected void background(DrawContext ctx, int mx, int my) { panel(ctx, 4, 4, width - 8, height - 8); }

    @Override
    public boolean shouldCloseOnEsc() { return waiting == null; }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        logo(ctx, 14, 12);
        ctx.drawText(textRenderer, "Tasten", 14 + logoW() + 8, 12, Gfx.MUTED, false);
        int colW = Math.min(240, (width - 44) / 2), x1 = (width - colW * 2 - 16) / 2, x2 = x1 + colW + 16;
        ctx.drawText(textRenderer, "— JESSENTIALS", x1, 38, Gfx.MUTED, false);
        ctx.drawText(textRenderer, "— FEATURE AN/AUS", x2, 38, Gfx.MUTED, false);
        for (Object[] l : labels) {
            int x = (int) l[1], y = (int) l[2];
            ctx.drawText(textRenderer, textRenderer.trimToWidth((String) l[0], colW - 84 - 8), x, y + 5, Gfx.TEXT, false);
        }
        String hint = waiting != null ? "Neue Taste drücken · ESC = Belegung entfernen" : "Auf eine Taste klicken, dann die neue Taste drücken";
        hint = textRenderer.trimToWidth(hint, width - 260);
        ctx.drawText(textRenderer, hint, x1 + 160, height - 21, waiting != null ? Gfx.ACC2 : Gfx.MUTED, false);
        capture();
    }

    /** Waehrend "> Taste <": naechste gedrueckte Taste uebernehmen. */
    private void capture() {
        if (waiting == null) return;
        long win = MinecraftClient.getInstance().getWindow().getHandle();
        boolean any = false;
        for (int code = GLFW.GLFW_KEY_SPACE; code <= GLFW.GLFW_KEY_LAST; code++) {
            if (GLFW.glfwGetKey(win, code) != GLFW.GLFW_PRESS) continue;
            any = true;
            if (!ready) continue;
            waiting.set().accept(code == GLFW.GLFW_KEY_ESCAPE ? -1 : code);
            waiting = null;
            return;
        }
        if (!any && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) ready = true;
    }

    @Override
    public void close() { waiting = null; super.close(); }
}
