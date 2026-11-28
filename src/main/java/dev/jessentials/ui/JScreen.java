package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.core.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Basis fuer alle Jessentials-Screens: Knoepfe sind unsichtbare Vanilla-Buttons (Klick, Tastatur, Sprachausgabe)
 * und werden im Jessi-Design selbst gezeichnet. Eingabefelder bekommen einen eigenen Kasten.
 */
public abstract class JScreen extends Screen {
    public static final int ACCENT = 1, PLAIN = 0, GHOST = 2;

    protected record Btn(ButtonWidget w, Supplier<String> label, Supplier<Integer> style) {}
    protected final List<Btn> btns = new ArrayList<>();
    protected final List<TextFieldWidget> fields = new ArrayList<>();
    protected final Screen parent;

    protected JScreen(String title, Screen parent) {
        super(Text.literal(title));
        this.parent = parent;
    }

    @Override
    protected final void init() {
        btns.clear();
        fields.clear();
        Gfx.apply();
        build();
    }

    protected abstract void build();

    protected ButtonWidget button(Supplier<String> label, Runnable action, int x, int y, int w, int h, Supplier<Integer> style) {
        ButtonWidget b = ButtonWidget.builder(Text.empty(), x0 -> action.run()).dimensions(x, y, w, h).build();
        b.setAlpha(0f);
        addDrawableChild(b);
        btns.add(new Btn(b, label, style));
        return b;
    }

    protected ButtonWidget button(String label, Runnable action, int x, int y, int w, int h, int style) {
        return button(() -> label, action, x, y, w, h, () -> style);
    }

    protected TextFieldWidget field(int x, int y, int w, int h, String value, int max, Consumer<String> onChange) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x + 5, y + (h - 8) / 2, w - 10, 10, Text.empty());
        f.setDrawsBackground(false);
        f.setMaxLength(max);
        f.setText(value == null ? "" : value);
        if (onChange != null) f.setChangedListener(onChange);
        addDrawableChild(f);
        fields.add(f);
        return f;
    }

    /** Kasten hinter einem Eingabefeld. */
    protected void fieldBox(DrawContext ctx, TextFieldWidget f) {
        int x = f.getX() - 5, y = f.getY() - 5, w = f.getWidth() + 10, h = 18;
        ctx.fill(x, y, x + w, y + h, Gfx.TILE);
        Gfx.outline(ctx, x, y, w, h, f.isFocused() ? Gfx.ACC2 : Gfx.LINE);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Gfx.apply();
        ctx.fill(0, 0, width, height, 0x66000000); // kein Blur
        background(ctx, mouseX, mouseY);
        for (TextFieldWidget f : fields) if (f.isVisible()) fieldBox(ctx, f);
    }

    /** Panels usw. hinter den Widgets. */
    protected void background(DrawContext ctx, int mx, int my) {}

    /** Inhalt ueber den Widgets. */
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        for (Btn b : btns) {
            if (!b.w().visible) continue;
            drawBtn(ctx, b, mouseX, mouseY);
        }
        foreground(ctx, mouseX, mouseY, delta);
    }

    protected void drawBtn(DrawContext ctx, Btn b, int mx, int my) {
        ButtonWidget w = b.w();
        boolean hover = w.isMouseOver(mx, my) || w.isFocused();
        int st = b.style().get();
        String label = b.label().get();
        int x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
        if (st == GHOST) {
            if (hover) ctx.fill(x, y, x + bw, y + bh, Gfx.TILE_HOVER);
        } else Ui.tile(ctx, x, y, bw, bh, hover, st == ACCENT);
        int col = st == ACCENT ? 0xFF1A1016 : Gfx.TEXT;
        String shown = textRenderer.getWidth(label) > bw - 6 ? textRenderer.trimToWidth(label, bw - 10) + "…" : label;
        ctx.drawText(textRenderer, shown, x + (bw - textRenderer.getWidth(shown)) / 2, y + (bh - 8) / 2, col, false);
    }

    /** Grosses Panel mit Verlaufs-Leiste. */
    protected static void panel(DrawContext ctx, int x, int y, int w, int h) {
        Gfx.round(ctx, x, y, w, h, 3, 0xFF000000 | Gfx.BG);
        Gfx.vgrad(ctx, x, y + 1, x + 3, y + h - 1, Gfx.ACC1, Gfx.ACC2);
    }

    /** Breite des fetten Logos (fett ist breiter als normaler Text). */
    protected int logoW() {
        return textRenderer.getWidth(Text.literal("JESSENTIALS").styled(s -> s.withBold(true)));
    }

    /** Logo "JESSENTIALS" (JESS in Theme-Farbe). */
    protected void logo(DrawContext ctx, int x, int y) {
        ctx.drawTextWithShadow(textRenderer, Text.literal("JESS").styled(s -> s.withColor(Gfx.ACC1 & 0xFFFFFF).withBold(true))
            .append(Text.literal("ENTIALS").styled(s -> s.withColor(Gfx.TEXT & 0xFFFFFF).withBold(true))), x, y, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void close() { MinecraftClient.getInstance().setScreen(parent); }
}
