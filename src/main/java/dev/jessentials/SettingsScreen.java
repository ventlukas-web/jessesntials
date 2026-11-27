package dev.jessentials;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Einstellungen im Jessentials-"Sunset"-Design: Panel rechts mit Verlaufs-Leiste,
 * Sektionen Verbindung / Aussehen / Verhalten, eckige Kacheln mit Wert oder Schalter.
 * HUD links mit der Maus verschiebbar.
 */
public class SettingsScreen extends Screen {
    private static final int TW = 128;   // Kachel-Breite
    private static final int TH = 18;    // Kachel-Hoehe
    private static final int GAP = 4;

    /** Kachel: unsichtbarer Vanilla-Button (Klick, Tastatur) + eigene Zeichnung. */
    private record Tile(ButtonWidget w, Supplier<String> label, Supplier<String> value, Supplier<Boolean> sw, int style, JessiTheme theme) {}
    private static final int PLAIN = 0, ACCENT = 1, TAB = 2, THEME = 3;
    /** 0 = Chat, 1 = Themes (bleibt beim naechsten Oeffnen erhalten). */
    private static int tab = 0;
    private final List<int[]> fieldBoxes = new ArrayList<>();      // {x, y, w}
    private final List<TextFieldWidget> fields = new ArrayList<>();
    private final List<String> fieldPrefix = new ArrayList<>();

    private final Screen parent;
    private final List<Tile> tiles = new ArrayList<>();
    private final List<int[]> sections = new ArrayList<>();   // {y} je Sektions-Ueberschrift
    private final List<String> sectionNames = new ArrayList<>();
    private TextFieldWidget channelField;
    private int panelX, panelY, panelW, panelH;

    private boolean dragging, wasDown;
    private float grabDx, grabDy;

    public SettingsScreen(Screen parent) {
        super(Text.literal("Jessentials"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        tiles.clear();
        sections.clear();
        sectionNames.clear();
        fieldBoxes.clear();
        fields.clear();
        fieldPrefix.clear();
        channelField = null;
        Gfx.apply();
        JessiConfig c = JessiConfig.get();

        panelW = TW * 2 + GAP + 24;
        panelX = width - panelW - 8;
        panelY = 8;
        int x1 = panelX + 14, x2 = x1 + TW + GAP;
        int full = TW * 2 + GAP;
        int y = panelY + 28;

        // Reiter
        tile(() -> "Chat", null, null, TAB, null, () -> { tab = 0; clearAndInit(); }, x1, y, TW);
        tile(() -> "Themes", null, null, TAB, null, () -> { tab = 1; clearAndInit(); }, x2, y, TW);
        y += TH + 8;

        if (tab == 0) y = chatTab(c, x1, x2, full, y);
        else y = themeTab(c, x1, x2, full, y);

        int third = (full - GAP * 2) / 3;
        tile(() -> "Position zurück", null, null, PLAIN, null, () -> { c.x = 0.01f; c.y = 0.08f; }, x1, y, third);
        tile(() -> "Chat leeren", null, null, PLAIN, null, TwitchChat::clear, x1 + third + GAP, y, third);
        tile(() -> "Fertig", null, null, ACCENT, null, this::close, x1 + (third + GAP) * 2, y, full - (third + GAP) * 2);
        y += TH + GAP;
        tile(() -> "Auto-Update", null, () -> JessiConfig.get().autoUpdate, PLAIN, null, () -> {
            JessiConfig cc = JessiConfig.get();
            cc.autoUpdate = !cc.autoUpdate;
            if (cc.autoUpdate) JessiUpdater.checkNow();
        }, x1, y, TW);
        tile(() -> "Update", () -> { String st = JessiUpdater.status; return st.length() > 13 ? st.substring(0, 12) + "…" : st; }, null, PLAIN, null, JessiUpdater::checkNow, x2, y, TW);
        y += TH;
        panelH = y - panelY + 12;
    }

    private int chatTab(JessiConfig c, int x1, int x2, int full, int y) {
        section("VERBINDUNG", y); y += 12;
        channelField = field(x1, y, full - 64, "twitch.tv/", c.channel, 40, null);
        tile(() -> "Verbinden", null, null, ACCENT, null, this::applyChannel, x1 + full - 60, y, 60);
        y += TH + 8;

        section("AUSSEHEN", y); y += 12;
        tile(() -> "Zeilen", () -> String.valueOf(c.maxLines), null, PLAIN, null, () -> c.maxLines = cycle(c.maxLines, 5, 8, 10, 12, 15, 20), x1, y, TW);
        tile(() -> "Breite", () -> String.valueOf(c.width), null, PLAIN, null, () -> c.width = cycle(c.width, 180, 220, 260, 320, 380), x2, y, TW);
        y += TH + GAP;
        tile(() -> "Größe", () -> Math.round(c.scale * 100) + " %", null, PLAIN, null, () -> c.scale = cycleF(c.scale, 0.75f, 1.0f, 1.25f, 1.5f), x1, y, TW);
        tile(() -> "Hintergrund", () -> c.bgOpacity + " %", null, PLAIN, null, () -> c.bgOpacity = cycle(c.bgOpacity, 0, 25, 40, 55, 70, 85), x2, y, TW);
        y += TH + GAP;
        tile(() -> "Abzeichen", null, () -> c.badges, PLAIN, null, () -> c.badges = !c.badges, x1, y, TW);
        tile(() -> "Uhrzeit", null, () -> c.timestamps, PLAIN, null, () -> c.timestamps = !c.timestamps, x2, y, TW);
        y += TH + 8;

        section("VERHALTEN", y); y += 12;
        tile(() -> "Chat-HUD", null, () -> c.enabled, PLAIN, null, () -> { c.enabled = !c.enabled; if (c.enabled) TwitchChat.reconnect(); }, x1, y, TW);
        tile(() -> "Subs / Raids", null, () -> c.showEvents, PLAIN, null, () -> c.showEvents = !c.showEvents, x2, y, TW);
        y += TH + GAP;
        tile(() -> "Ausblenden", null, () -> c.fade, PLAIN, null, () -> c.fade = !c.fade, x1, y, TW);
        tile(() -> "Nach", () -> c.fadeSeconds + " s", null, PLAIN, null, () -> c.fadeSeconds = cycle(c.fadeSeconds, 10, 20, 30, 60, 120), x2, y, TW);
        y += TH + GAP;
        tile(() -> "Erwähnungen", null, () -> c.highlightMentions, PLAIN, null, () -> c.highlightMentions = !c.highlightMentions, x1, y, TW);
        tile(() -> "Auch im MC-Chat", null, () -> c.mirrorToChat, PLAIN, null, () -> c.mirrorToChat = !c.mirrorToChat, x2, y, TW);
        return y + TH + 10;
    }

    private int themeTab(JessiConfig c, int x1, int x2, int full, int y) {
        section("THEME WÄHLEN", y); y += 12;
        List<JessiTheme> all = JessiTheme.ALL;
        for (int i = 0; i < all.size(); i++) {
            JessiTheme t = all.get(i);
            int x = (i % 2 == 0) ? x1 : x2;
            tile(t::name, null, null, THEME, t, () -> c.theme = t.id(), x, y, TW);
            if (i % 2 == 1) y += TH + 6 + GAP;
        }
        if (all.size() % 2 == 1) y += TH + 6 + GAP;
        y += 4;

        section("EIGENES THEME", y); y += 12;
        field(x1, y, TW, "Farbe 1  ", c.customAcc1, 7, s -> { c.customAcc1 = s; c.save(); });
        field(x2, y, TW, "Farbe 2  ", c.customAcc2, 7, s -> { c.customAcc2 = s; c.save(); });
        y += TH + GAP;
        tile(() -> "Eigenes Theme benutzen", null, () -> "custom".equals(c.theme), PLAIN, null,
            () -> c.theme = "custom".equals(c.theme) ? "jessi" : "custom", x1, y, full);
        return y + TH + 10;
    }

    /** Eingabefeld im Theme-Look (Kasten wird in renderBackground gezeichnet). */
    private TextFieldWidget field(int x, int y, int w, String prefix, String value, int max, java.util.function.Consumer<String> onChange) {
        int pw = textRenderer.getWidth(prefix);
        TextFieldWidget f = new TextFieldWidget(textRenderer, x + 6 + pw, y + 5, w - 10 - pw, 10, Text.literal(prefix.trim()));
        f.setDrawsBackground(false);
        f.setMaxLength(max);
        f.setText(value);
        if (onChange != null) f.setChangedListener(onChange);
        addDrawableChild(f);
        fieldBoxes.add(new int[]{x, y, w});
        fields.add(f);
        fieldPrefix.add(prefix);
        return f;
    }

    private void section(String name, int y) {
        sections.add(new int[]{y});
        sectionNames.add(name);
    }

    private void tile(Supplier<String> label, Supplier<String> value, Supplier<Boolean> sw, int style, JessiTheme theme, Runnable action, int x, int y, int w) {
        ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> {
            action.run();
            JessiConfig.get().save();
        }).dimensions(x, y, w, style == THEME ? TH + 6 : TH).build();
        b.setAlpha(0f); // unsichtbar – wir zeichnen die Kachel selbst
        addDrawableChild(b);
        tiles.add(new Tile(b, label, value, sw, style, theme));
    }

    private static int cycle(int cur, int... vals) {
        for (int v : vals) if (v > cur) return v;
        return vals[0];
    }

    private static float cycleF(float cur, float... vals) {
        for (float v : vals) if (v > cur + 0.001f) return v;
        return vals[0];
    }

    private void applyChannel() {
        JessiConfig c = JessiConfig.get();
        String ch = JessiConfig.normalizeChannel(channelField.getText());
        if (ch.isEmpty()) return;
        channelField.setText(ch);
        if (!ch.equals(c.channel)) {
            c.channel = ch;
            c.save();
            TwitchChat.clear();
        }
        TwitchChat.reconnect();
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Gfx.apply();
        ctx.fill(0, 0, width, height, 0x40000000); // kein Blur: Welt und HUD bleiben sichtbar
        // Panel
        Gfx.round(ctx, panelX, panelY, panelW, panelH, 3, Gfx.PANEL);
        Gfx.vgrad(ctx, panelX, panelY + 1, panelX + 3, panelY + panelH - 1, Gfx.ACC1, Gfx.ACC2);
        // Eingabefeld-Kaesten
        for (int i = 0; i < fieldBoxes.size(); i++) {
            int[] b = fieldBoxes.get(i);
            boolean focus = fields.get(i).isFocused();
            ctx.fill(b[0], b[1], b[0] + b[2], b[1] + TH, Gfx.TILE);
            Gfx.outline(ctx, b[0], b[1], b[2], TH, focus ? Gfx.ACC2 : Gfx.LINE);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int x1 = panelX + 14;
        // Logo + Status
        ctx.drawTextWithShadow(textRenderer, Text.literal("JESS").styled(s -> s.withColor(Gfx.ACC1 & 0xFFFFFF).withBold(true))
            .append(Text.literal("ENTIALS").styled(s -> s.withColor(Gfx.TEXT & 0xFFFFFF).withBold(true))), x1, panelY + 9, 0xFFFFFFFF);
        ctx.drawText(textRenderer, "by JessiTTV", x1 + textRenderer.getWidth("JESSENTIALS") + 14, panelY + 9, Gfx.MUTED, false);
        drawChip(ctx, panelX + panelW - 12, panelY + 7);
        Gfx.hgrad(ctx, x1, panelY + 22, panelX + panelW - 10, panelY + 23, Gfx.ACC1, Gfx.alpha(Gfx.ACC2, 0));

        // Sektions-Ueberschriften
        for (int i = 0; i < sections.size(); i++) {
            ctx.drawText(textRenderer, "— " + sectionNames.get(i), x1, sections.get(i)[0], Gfx.MUTED, false);
        }
        for (int i = 0; i < fieldBoxes.size(); i++) {
            int[] b = fieldBoxes.get(i);
            ctx.drawText(textRenderer, fieldPrefix.get(i), b[0] + 5, b[1] + 5, Gfx.MUTED, false);
        }

        // Kacheln
        for (Tile t : tiles) drawTile(ctx, t, mouseX, mouseY);

        // HUD-Vorschau + Verschieben
        TwitchHud.draw(ctx, true, true);
        handleDrag(mouseX, mouseY);
        int col = dragging ? Gfx.TEXT : (overHud(mouseX, mouseY) ? Gfx.ACC2 : Gfx.alpha(Gfx.ACC1, 0x90));
        Gfx.outline(ctx, (int) TwitchHud.bx - 3, (int) TwitchHud.by - 3, (int) TwitchHud.bw + 6, (int) TwitchHud.bh + 6, col);
        String hint = "HUD mit linker Maustaste ziehen zum Verschieben";
        int hy = (int) (TwitchHud.by + TwitchHud.bh + 6);
        if (hy + 10 > height) hy = (int) TwitchHud.by - 14;
        ctx.drawTextWithShadow(textRenderer, hint, (int) TwitchHud.bx, hy, Gfx.TEXT);
    }

    private void drawChip(DrawContext ctx, int right, int y) {
        String chip;
        int col;
        switch (TwitchChat.state) {
            case CONNECTED -> { chip = "LIVE"; col = Gfx.LIVE; }
            case CONNECTING -> { chip = "…"; col = Gfx.WAIT; }
            case ERROR -> { chip = "OFFLINE"; col = Gfx.BAD; }
            default -> { chip = "AUS"; col = Gfx.MUTED; }
        }
        int w = textRenderer.getWidth(chip) + 8;
        int x = right - w;
        ctx.fill(x, y, x + w, y + 11, Gfx.alpha(col, 0x40));
        ctx.fill(x, y, x + 1, y + 11, col);
        ctx.drawText(textRenderer, chip, x + 5, y + 2, col, false);
    }

    private void drawTile(DrawContext ctx, Tile t, int mx, int my) {
        ButtonWidget b = t.w();
        int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
        boolean hover = b.isMouseOver(mx, my) || b.isFocused();
        String label = t.label().get();
        int ty = y + (h - 8) / 2;
        if (t.style() == TAB) {
            boolean sel = (tab == 0 && label.equals("Chat")) || (tab == 1 && label.equals("Themes"));
            if (sel) Gfx.hgrad(ctx, x, y + h - 2, x + w, y + h, Gfx.ACC1, Gfx.ACC2);
            else ctx.fill(x, y + h - 1, x + w, y + h, Gfx.LINE);
            int col = sel ? Gfx.TEXT : (hover ? Gfx.lerp(Gfx.MUTED, Gfx.TEXT, 0.5f) : Gfx.MUTED);
            ctx.drawText(textRenderer, Text.literal(label).styled(s -> s.withBold(sel)),
                x + (w - textRenderer.getWidth(label)) / 2, ty, col, false);
            return;
        }
        if (t.style() == THEME) {
            JessiTheme th = t.theme();
            boolean sel = th.id().equals(JessiConfig.get().theme);
            ctx.fill(x, y, x + w, y + h, 0xFF000000 | (th.bg() & 0xFFFFFF));
            Gfx.hgrad(ctx, x + 1, y + h - 5, x + w - 1, y + h - 1, th.acc1(), th.acc2());
            ctx.fill(x + 6, y + 5, x + 14, y + 13, th.acc1());
            ctx.fill(x + 16, y + 5, x + 24, y + 13, th.acc2());
            ctx.drawText(textRenderer, label, x + 30, y + 5, th.text(), false);
            if (sel) ctx.drawText(textRenderer, "✔", x + w - 12, y + 5, th.acc1(), false);
            Gfx.outline(ctx, x, y, w, h, sel ? th.acc1() : (hover ? Gfx.lerp(th.acc1(), 0x00000000, 0.4f) : Gfx.LINE));
            return;
        }
        if (t.style() == ACCENT) {
            Gfx.hgrad(ctx, x, y, x + w, y + h, hover ? Gfx.lerp(Gfx.ACC1, Gfx.TEXT, 0.15f) : Gfx.ACC1, Gfx.ACC2);
            ctx.drawText(textRenderer, Text.literal(label).styled(s -> s.withBold(true)),
                x + (w - textRenderer.getWidth(label) - 1) / 2, ty, 0xFF141018, false);
            return;
        }
        ctx.fill(x, y, x + w, y + h, hover ? Gfx.TILE_HOVER : Gfx.TILE);
        Gfx.outline(ctx, x, y, w, h, hover ? Gfx.ACC1 : Gfx.LINE);
        if (t.value() == null && t.sw() == null) {
            ctx.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, ty, Gfx.TEXT, false);
            return;
        }
        ctx.drawText(textRenderer, label, x + 6, ty, Gfx.TEXT, false);
        if (t.sw() != null) {
            Gfx.toggle(ctx, x + w - 22, y + (h - 8) / 2, t.sw().get());
        } else {
            String v = t.value().get();
            ctx.drawText(textRenderer, v, x + w - 6 - textRenderer.getWidth(v), ty, Gfx.ACC2, false);
        }
    }

    // ---------------------------------------------------------------- HUD verschieben

    private boolean overHud(int mx, int my) {
        return mx >= TwitchHud.bx && mx <= TwitchHud.bx + TwitchHud.bw && my >= TwitchHud.by && my <= TwitchHud.by + TwitchHud.bh;
    }

    private boolean overPanel(int mx, int my) {
        return mx >= panelX && mx <= panelX + panelW && my >= panelY && my <= panelY + panelH;
    }

    private void handleDrag(int mx, int my) {
        long handle = MinecraftClient.getInstance().getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        JessiConfig c = JessiConfig.get();
        if (down && !wasDown && !overPanel(mx, my) && overHud(mx, my)) {
            dragging = true;
            grabDx = mx - TwitchHud.bx;
            grabDy = my - TwitchHud.by;
        } else if (down && dragging) {
            float nx = Math.max(0, Math.min(width - TwitchHud.bw, mx - grabDx));
            float ny = Math.max(0, Math.min(height - TwitchHud.bh, my - grabDy));
            c.x = nx / width;
            c.y = ny / height;
        } else if (!down && dragging) {
            dragging = false;
            c.save();
        }
        wasDown = down;
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void close() {
        JessiConfig.get().save();
        MinecraftClient.getInstance().setScreen(parent);
    }
}
