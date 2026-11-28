package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.tools.Calc;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Rechner mit Tastenfeld, Eingabezeile (Tastatur geht auch), Live-Ergebnis und Verlauf. */
public class CalculatorScreen extends JScreen {
    private static String expr = "";
    private static final List<String> HISTORY = new ArrayList<>();
    private TextFieldWidget input;
    private int px, py, pw, ph;

    public CalculatorScreen(Screen parent) { super("Rechner", parent); }

    @Override
    protected void build() {
        pw = 4 * 34 + 3 * 4 + 24 + 150;
        ph = 6 * 24 + 84;
        px = (width - pw) / 2; py = Math.max(8, (height - ph) / 2);
        int x0 = px + 14, y0 = py + 50;
        input = field(x0, py + 24, 4 * 34 + 3 * 4, 18, expr, 120, s -> expr = s);
        setInitialFocus(input);
        String[][] keys = {
            {"C", "(", ")", "/"},
            {"7", "8", "9", "*"},
            {"4", "5", "6", "-"},
            {"1", "2", "3", "+"},
            {"0", ",", "k", "m"},
            {"⌫", "^", "%", "="}
        };
        for (int r = 0; r < keys.length; r++) for (int c = 0; c < 4; c++) {
            String k = keys[r][c];
            int style = k.equals("=") ? ACCENT : PLAIN;
            button(k, () -> press(k), x0 + c * 38, y0 + r * 24, 34, 20, style);
        }
        button("Kopieren", this::copy, px + pw - 150, py + ph - 26, 66, 18, PLAIN);
        button("Fertig", this::close, px + pw - 80, py + ph - 26, 66, 18, ACCENT);
    }

    private void press(String k) {
        switch (k) {
            case "C" -> expr = "";
            case "⌫" -> { if (!expr.isEmpty()) expr = expr.substring(0, expr.length() - 1); }
            case "=" -> {
                double v = Calc.eval(expr);
                if (!Double.isNaN(v)) {
                    HISTORY.add(0, expr + " = " + Calc.fmt(v));
                    while (HISTORY.size() > 8) HISTORY.remove(HISTORY.size() - 1);
                    expr = Calc.fmt(v).replace(".", "");
                }
            }
            default -> expr += k;
        }
        input.setText(expr);
    }

    private void copy() {
        double v = Calc.eval(expr);
        if (!Double.isNaN(v)) MinecraftClient.getInstance().keyboard.setClipboard(Calc.fmt(v));
    }

    @Override
    protected void background(DrawContext ctx, int mx, int my) { panel(ctx, px, py, pw, ph); }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        logo(ctx, px + 14, py + 8);
        ctx.drawText(textRenderer, "Rechner", px + 14 + logoW() + 8, py + 8, Gfx.MUTED, false);
        int hx = px + pw - 150;
        double v = Calc.eval(expr);
        String res = expr.isBlank() ? "" : (Double.isNaN(v) ? "…" : "= " + Calc.fmt(v));
        ctx.drawTextWithShadow(textRenderer, Text.literal(res).styled(s -> s.withBold(true)), hx, py + 29, Gfx.ACC2);
        ctx.drawText(textRenderer, "— VERLAUF", hx, py + 50, Gfx.MUTED, false);
        int y = py + 64;
        for (String h : HISTORY) {
            if (y > py + ph - 56) break;
            ctx.drawText(textRenderer, textRenderer.trimToWidth(h, 140), hx, y, Gfx.TEXT, false);
            y += 12;
        }
        ctx.drawText(textRenderer, "k = Tausend · m = Million", hx, py + ph - 42, Gfx.MUTED, false);
    }
}
