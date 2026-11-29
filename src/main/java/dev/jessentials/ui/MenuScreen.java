package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.JessiConfig;
import dev.jessentials.JessiTheme;
import dev.jessentials.TwitchChat;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Features;
import dev.jessentials.core.Setting;
import dev.jessentials.core.Store;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Das Jessentials-Menue (Taste J): links die Bereiche, in der Mitte die Features als Karten (Schalter rechts),
 * rechts die Einstellungen des gewaehlten Features. Bereich "Themes" waehlt das Design.
 */
public class MenuScreen extends JScreen {
    private static Category cat = Category.CHAT;
    private static Feature sel;
    private static int cardPage, setPage;

    private int sideW = 92, detW, gridX, gridW, top = 30, bottom;
    private final List<int[]> cards = new ArrayList<>();        // {x, y, w, h, index}
    private List<Feature> shown = new ArrayList<>();
    private final List<Object[]> setRows = new ArrayList<>();  // {Setting, x, y, w}
    private int perPageCards;

    public MenuScreen(Screen parent) { super("Jessentials", parent); }

    @Override
    protected void build() {
        cards.clear(); setRows.clear();
        bottom = height - 10;
        detW = width < 560 ? 150 : 176;
        gridX = 10 + sideW + 8;
        gridW = width - gridX - detW - 18;
        if (gridW < 110) { detW = Math.max(120, width - gridX - 18 - 110); gridW = Math.max(60, width - gridX - detW - 18); }

        // Bereiche
        int y = top + 4;
        int n = Category.values().length;
        int avail = (bottom - 72) - y;                       // Platz bis zu den unteren Knoepfen
        int step = Math.max(12, Math.min(21, avail / n)), bh = Math.max(10, step - 3);
        for (Category c : Category.values()) {
            button(() -> c.label, () -> { cat = c; sel = null; cardPage = 0; setPage = 0; clearAndInit(); }, 14, y, sideW - 8, bh,
                () -> cat == c ? ACCENT : GHOST);
            y += step;
        }
        button("Tasten", () -> Screens.open(KeysScreen::new), 14, bottom - 68, sideW - 8, 18, PLAIN);
        button("HUD-Editor", () -> Screens.open(HudEditorScreen::new), 14, bottom - 46, sideW - 8, 18, PLAIN);
        button("Fertig", this::close, 14, bottom - 24, sideW - 8, 18, ACCENT);

        if (cat == Category.THEMES) { buildThemes(); return; }

        // Schnellzugriff im Bereich Tools: die Fenster direkt oeffnen
        int qTop = 0;
        if (cat == Category.TOOLS) {
            String[] ql = {"Rechner", "Notizen", "Timer & Stoppuhr"};
            Runnable[] qa = {() -> Screens.open(CalculatorScreen::new), () -> Screens.open(NotesScreen::new), () -> Screens.open(TimerScreen::new)};
            int qw = (gridW - 8) / 3;
            for (int i = 0; i < 3; i++) button(ql[i], qa[i], gridX + i * (qw + 4), top + 4, qw, 18, ACCENT);
            qTop = 24;
        }

        // Feature-Karten
        shown = Features.in(cat);
        if (sel == null || sel.category != cat) sel = shown.isEmpty() ? null : shown.get(0);
        int cw = 148, ch = 34, gap = 6;
        int cols = Math.max(1, (gridW + gap) / (cw + gap));
        cw = (gridW - (cols - 1) * gap) / cols;
        int rowsFit = Math.max(1, (bottom - top - 24 - qTop) / (ch + gap));
        perPageCards = cols * rowsFit;
        int pages = Math.max(1, (shown.size() + perPageCards - 1) / perPageCards);
        cardPage = Math.max(0, Math.min(cardPage, pages - 1));
        for (int k = 0; k < perPageCards; k++) {
            int idx = cardPage * perPageCards + k;
            if (idx >= shown.size()) break;
            Feature f = shown.get(idx);
            int cx = gridX + (k % cols) * (cw + gap), cy = top + 4 + qTop + (k / cols) * (ch + gap);
            cards.add(new int[]{cx, cy, cw, ch, idx});
            ButtonWidget main = button(() -> "", () -> { sel = f; setPage = 0; clearAndInit(); }, cx, cy, f.hasToggle() ? cw - 30 : cw, ch, () -> GHOST);
            main.setMessage(Text.literal(f.name));
            if (f.hasToggle()) {
                ButtonWidget t = button(() -> "", () -> { f.toggle(); f.changed(); }, cx + cw - 30, cy, 30, ch, () -> GHOST);
                t.setMessage(Text.literal(f.name + " an/aus"));
            }
        }
        if (pages > 1) {
            button("◀", () -> { cardPage = Math.max(0, cardPage - 1); clearAndInit(); }, gridX, bottom - 20, 24, 16, PLAIN);
            button("▶", () -> { cardPage++; clearAndInit(); }, gridX + 28, bottom - 20, 24, 16, PLAIN);
            final int pg = cardPage + 1, all = pages;
            button(() -> pg + "/" + all, () -> {}, gridX + 56, bottom - 20, 30, 16, () -> GHOST);
        }

        // Einstellungen des gewaehlten Features
        if (sel != null) buildSettings(sel);
    }

    private static int rowHeight(Setting s) { return s.kind == Setting.Kind.TEXT ? 32 : 22; }

    private void buildSettings(Feature f) {
        int x = width - detW - 10, w = detW - 12, y0 = top + 4 + 40, maxY = bottom - 24;
        List<Setting> ss = f.settings();
        // Seiten anhand der echten Zeilenhoehen bilden
        List<Integer> starts = new ArrayList<>();
        starts.add(0);
        int yy = y0;
        for (int i = 0; i < ss.size(); i++) {
            int rh = rowHeight(ss.get(i));
            if (yy + rh > maxY && yy > y0) { starts.add(i); yy = y0; }
            yy += rh;
        }
        setPage = Math.max(0, Math.min(setPage, starts.size() - 1));
        int from = starts.get(setPage), to = setPage + 1 < starts.size() ? starts.get(setPage + 1) : ss.size();
        int y = y0;
        for (int idx = from; idx < to; idx++) {
            Setting s = ss.get(idx);
            switch (s.kind) {
                case TOGGLE, CHOICE -> {
                    ButtonWidget b = button(() -> "", () -> { if (s.kind == Setting.Kind.TOGGLE) s.flip(); else s.next(); f.changed(); }, x + 6, y, w, 18, () -> GHOST);
                    b.setMessage(Text.literal(s.label));
                    setRows.add(new Object[]{s, x + 6, y, w});
                }
                case ACTION -> button(() -> s.label, () -> { s.action.run(); f.changed(); }, x + 6, y, w, 18, () -> PLAIN);
                case TEXT -> {
                    field(x + 6, y + 10, w, 18, s.text(), 300, v -> { s.setText(v); f.changed(); });
                    setRows.add(new Object[]{s, x + 6, y, w});
                }
            }
            y += rowHeight(s);
        }
        if (starts.size() > 1) {
            button("▲", () -> { setPage = Math.max(0, setPage - 1); clearAndInit(); }, x + 6, bottom - 20, 30, 16, PLAIN);
            button("▼", () -> { setPage++; clearAndInit(); }, x + 40, bottom - 20, 30, 16, PLAIN);
            final int pg = setPage + 1, all = starts.size();
            button(() -> pg + "/" + all, () -> {}, x + 74, bottom - 20, 30, 16, () -> GHOST);
        }
    }

    private void buildThemes() {
        int cw = 140, ch = 30, gap = 6;
        int cols = Math.max(1, (gridW + gap) / (cw + gap));
        cw = (gridW - (cols - 1) * gap) / cols;
        List<JessiTheme> all = JessiTheme.ALL;
        int rowsFit = Math.max(1, (bottom - top - 24) / (ch + gap));
        int per = cols * rowsFit, pages = Math.max(1, (all.size() + per - 1) / per);
        cardPage = Math.max(0, Math.min(cardPage, pages - 1));
        if (pages > 1) {
            button("◀", () -> { cardPage = Math.max(0, cardPage - 1); clearAndInit(); }, gridX, bottom - 20, 24, 16, PLAIN);
            button("▶", () -> { cardPage++; clearAndInit(); }, gridX + 28, bottom - 20, 24, 16, PLAIN);
        }
        for (int slot = 0; slot < per; slot++) {
            int k = cardPage * per + slot;
            if (k >= all.size()) break;
            JessiTheme t = all.get(k);
            int cx = gridX + (slot % cols) * (cw + gap), cy = top + 4 + (slot / cols) * (ch + gap);
            cards.add(new int[]{cx, cy, cw, ch, k});
            ButtonWidget b = button(() -> "", () -> { JessiConfig c = JessiConfig.get(); c.theme = t.id(); c.save(); }, cx, cy, cw, ch, () -> GHOST);
            b.setMessage(Text.literal(t.name()));
        }
        int x = width - detW - 10, w = detW - 12, y = top + 4 + 40;
        JessiConfig c = JessiConfig.get();
        field(x + 6, y, w, 18, c.customAcc1, 7, v -> { JessiConfig k = JessiConfig.get(); k.customAcc1 = v; k.save(); })
            .setPlaceholder(Text.literal("Farbe 1 #FF6FB5"));
        field(x + 6, y + 22, w, 18, c.customAcc2, 7, v -> { JessiConfig k = JessiConfig.get(); k.customAcc2 = v; k.save(); })
            .setPlaceholder(Text.literal("Farbe 2 #FFB38A"));
        button(() -> "custom".equals(JessiConfig.get().theme) ? "Eigenes Theme ✓" : "Eigenes Theme benutzen", () -> {
            JessiConfig k = JessiConfig.get();
            k.theme = "custom".equals(k.theme) ? "jessi" : "custom";
            k.save();
        }, x + 6, y + 44, w, 18, () -> "custom".equals(JessiConfig.get().theme) ? ACCENT : PLAIN);
        // Ecken fuer das ganze Design
        int[] radii = {0, 2, 4, 6, 8};
        String[] names = {"Eckig", "Leicht rund", "Rund", "Runder", "Sehr rund"};
        button(() -> {
            int r = JessiConfig.get().radius, k = 0;
            for (int i = 0; i < radii.length; i++) if (radii[i] == r) k = i;
            return "Ecken: " + names[k];
        }, () -> {
            JessiConfig k = JessiConfig.get();
            int i = 0;
            for (int j = 0; j < radii.length; j++) if (radii[j] == k.radius) i = j;
            k.radius = radii[(i + 1) % radii.length];
            k.save();
        }, x + 6, y + 78, w, 18, () -> PLAIN);
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void background(DrawContext ctx, int mx, int my) {
        panel(ctx, 6, 6, width - 12, height - 12);
        ctx.fill(10 + sideW, top, 11 + sideW, bottom, Gfx.LINE);
        int dx = width - detW - 10;
        Gfx.box(ctx, dx, top, detW, bottom - top, Gfx.TILE, Gfx.LINE);
    }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        logo(ctx, 14, 14);
        String st = TwitchChat.state == TwitchChat.State.CONNECTED ? "LIVE" : null;
        if (st != null) dev.jessentials.core.Ui.chip(ctx, textRenderer, st, width - 52, 12, Gfx.LIVE);
        int subX = 14 + logoW() + 8;
        ctx.drawText(textRenderer, textRenderer.trimToWidth("by JessiTTV · " + cat.label, Math.max(0, width - 64 - subX)), subX, 14, Gfx.MUTED, false);
        Gfx.hgrad(ctx, 14, 25, width - 14, 26, Gfx.ACC1, Gfx.alpha(Gfx.ACC2, 0));

        if (cat == Category.THEMES) { drawThemes(ctx, mx, my); return; }

        for (int[] c : cards) {
            Feature f = shown.get(c[4]);
            boolean hover = mx >= c[0] && mx < c[0] + c[2] && my >= c[1] && my < c[1] + c[3];
            boolean isSel = f == sel;
            Gfx.box(ctx, c[0], c[1], c[2], c[3], hover ? Gfx.TILE_HOVER : Gfx.TILE, isSel ? Gfx.ACC1 : Gfx.LINE);
            if (f.hasToggle() && f.isOn()) Gfx.sideBar(ctx, c[0] + 1, c[1], c[3], Gfx.ACC1, Gfx.ACC2);
            int tw = c[2] - (f.hasToggle() ? 40 : 20);
            String nm = f.name;
            while (nm.length() > 1 && textRenderer.getWidth(Text.literal(nm).styled(s -> s.withBold(true))) > tw) nm = nm.substring(0, nm.length() - 1);
            if (!nm.equals(f.name)) nm = nm.substring(0, Math.max(1, nm.length() - 1)) + "…";
            ctx.drawText(textRenderer, Text.literal(nm).styled(s -> s.withBold(true)), c[0] + 8, c[1] + 6, Gfx.TEXT, false);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(f.desc, tw), c[0] + 8, c[1] + 19, Gfx.MUTED, false);
            if (f.hasToggle()) Gfx.toggle(ctx, c[0] + c[2] - 24, c[1] + (c[3] - 8) / 2, f.isOn());
            else ctx.drawText(textRenderer, "›", c[0] + c[2] - 12, c[1] + 13, Gfx.ACC2, false);
        }
        if (shown.isEmpty()) ctx.drawText(textRenderer, "Hier ist noch nichts.", gridX, top + 10, Gfx.MUTED, false);

        // Einstellungs-Spalte
        int dx = width - detW - 10;
        if (sel != null) {
            String tn = sel.name;
            while (tn.length() > 1 && textRenderer.getWidth(Text.literal(tn).styled(s -> s.withBold(true))) > detW - 16) tn = tn.substring(0, tn.length() - 1);
            ctx.drawText(textRenderer, Text.literal(tn).styled(s -> s.withBold(true)), dx + 8, top + 8, Gfx.ACC1, false);
            List<OrderedText> lines = textRenderer.wrapLines(Text.literal(sel.desc), detW - 16);
            for (int i = 0; i < Math.min(2, lines.size()); i++) ctx.drawText(textRenderer, lines.get(i), dx + 8, top + 20 + i * 10, Gfx.MUTED, false);
            if (sel.settings().isEmpty()) ctx.drawText(textRenderer, "Keine Einstellungen.", dx + 8, top + 48, Gfx.MUTED, false);
        }
        for (Object[] r : setRows) {
            Setting s = (Setting) r[0];
            int x = (int) r[1], y = (int) r[2], w = (int) r[3];
            if (s.kind == Setting.Kind.TEXT) { ctx.drawText(textRenderer, textRenderer.trimToWidth(s.label, w), x, y, Gfx.MUTED, false); continue; }
            boolean hover = mx >= x && mx < x + w && my >= y && my < y + 18;
            Gfx.box(ctx, x, y, w, 18, hover ? Gfx.TILE_HOVER : Gfx.TILE, hover ? Gfx.ACC1 : Gfx.LINE);
            if (s.kind == Setting.Kind.TOGGLE) {
                ctx.drawText(textRenderer, textRenderer.trimToWidth(s.label, w - 30), x + 5, y + 5, Gfx.TEXT, false);
                Gfx.toggle(ctx, x + w - 21, y + 5, s.on());
            } else {
                String v = s.shown();
                ctx.drawText(textRenderer, textRenderer.trimToWidth(s.label, w - textRenderer.getWidth(v) - 14), x + 5, y + 5, Gfx.TEXT, false);
                ctx.drawText(textRenderer, v, x + w - 5 - textRenderer.getWidth(v), y + 5, Gfx.ACC2, false);
            }
        }
    }

    private void drawThemes(DrawContext ctx, int mx, int my) {
        List<JessiTheme> all = JessiTheme.ALL;
        String cur = JessiConfig.get().theme;
        for (int[] c : cards) {
            JessiTheme t = all.get(c[4]);
            boolean hover = mx >= c[0] && mx < c[0] + c[2] && my >= c[1] && my < c[1] + c[3];
            boolean on = t.id().equals(cur);
            Gfx.round(ctx, c[0], c[1], c[2], c[3], 0, 0xFF000000 | (t.bg() & 0xFFFFFF));
            int rr = Math.min(Gfx.R(), 4);
            Gfx.hgrad(ctx, c[0] + 1 + rr, c[1] + c[3] - 5, c[0] + c[2] - 1 - rr, c[1] + c[3] - 2, t.acc1(), t.acc2());
            ctx.fill(c[0] + 7, c[1] + 7, c[0] + 15, c[1] + 15, t.acc1());
            ctx.fill(c[0] + 17, c[1] + 7, c[0] + 25, c[1] + 15, t.acc2());
            ctx.drawText(textRenderer, textRenderer.trimToWidth(t.name(), c[2] - 48), c[0] + 31, c[1] + 8, t.text(), false);
            if (on) ctx.drawText(textRenderer, "✔", c[0] + c[2] - 13, c[1] + 8, t.acc1(), false);
            Gfx.outline(ctx, c[0], c[1], c[2], c[3], on ? t.acc1() : (hover ? Gfx.lerp(t.acc1(), 0, 0.4f) : Gfx.LINE));
        }
        int dx = width - detW - 10;
        ctx.drawText(textRenderer, Text.literal("Eigenes Theme").styled(s -> s.withBold(true)), dx + 8, top + 8, Gfx.ACC1, false);
        ctx.drawText(textRenderer, "Zwei Farben als #RRGGBB", dx + 8, top + 20, Gfx.MUTED, false);
        ctx.drawText(textRenderer, "eintragen und benutzen.", dx + 8, top + 30, Gfx.MUTED, false);
        ctx.drawText(textRenderer, Text.literal("Design").styled(s -> s.withBold(true)), dx + 8, top + 106, Gfx.ACC1, false);
    }

    @Override
    public void close() {
        Store.saveNow();
        super.close();
    }
}
