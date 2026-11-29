package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.JessiConfig;
import dev.jessentials.TwitchHud;
import dev.jessentials.core.Features;
import dev.jessentials.core.HudFeature;
import dev.jessentials.core.Store;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** HUD-Editor: alle eingeschalteten HUDs (mit Beispielinhalt) per Maus verschieben. */
public class HudEditorScreen extends JScreen {
    private HudFeature drag;
    private boolean dragTwitch, wasDown;
    private float gx, gy;

    public HudEditorScreen(Screen parent) { super("HUD-Editor", parent); }

    @Override
    protected void build() {
        int cx = width / 2;
        button("−", () -> Store.put("hud", "scale", Math.max(0.5f, HudFeature.scale() - 0.25f)), cx - 128, height - 26, 20, 18, PLAIN);
        button(() -> Math.round(HudFeature.scale() * 100) + " %", () -> Store.put("hud", "scale", 1.0f), cx - 106, height - 26, 46, 18, () -> GHOST);
        button("+", () -> Store.put("hud", "scale", Math.min(2.0f, HudFeature.scale() + 0.25f)), cx - 58, height - 26, 20, 18, PLAIN);
        button("Zurücksetzen", () -> { for (HudFeature h : Features.huds()) h.resetPos(); }, cx - 32, height - 26, 80, 18, PLAIN);
        button("Fertig", this::close, cx + 52, height - 26, 76, 18, ACCENT);
        button(() -> dev.jessentials.core.Layout.overlapAllowed() ? "Übereinander: an" : "Übereinander: aus",
            () -> Store.put("hud", "overlap", !dev.jessentials.core.Layout.overlapAllowed()), cx - 128, height - 48, 256, 18,
            () -> dev.jessentials.core.Layout.overlapAllowed() ? ACCENT : PLAIN);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Gfx.apply();
        ctx.fill(0, 0, width, height, 0x40000000);
        for (int x = 0; x < width; x += 20) ctx.fill(x, 0, x + 1, height, 0x0CFFFFFF);
        for (int y = 0; y < height; y += 20) ctx.fill(0, y, width, y + 1, 0x0CFFFFFF);
        // HUDs im Hintergrund zeichnen: Knoepfe und Texte des Editors liegen immer darueber
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean twitch = JessiConfig.get().enabled;
        dev.jessentials.core.Layout.begin(ctx, mc, true);
        if (twitch) {
            TwitchHud.draw(ctx, true, true);
            dev.jessentials.core.Layout.occupied().add(new float[]{TwitchHud.bx, TwitchHud.by, TwitchHud.bw, TwitchHud.bh});
        }
        Features.renderHud(ctx, mc, true);
        handleDrag(mouseX, mouseY, twitch);
        for (HudFeature h : Features.huds()) {
            if (!h.drawn) continue;
            boolean act = h == drag, hover = inside(mouseX, mouseY, h.bx, h.by, h.bw, h.bh);
            Gfx.outline(ctx, (int) h.bx - 2, (int) h.by - 2, (int) h.bw + 4, (int) h.bh + 4, act ? Gfx.TEXT : hover ? Gfx.ACC1 : Gfx.alpha(Gfx.ACC1, 0x70));
        }
        if (twitch) {
            boolean hover = inside(mouseX, mouseY, TwitchHud.bx, TwitchHud.by, TwitchHud.bw, TwitchHud.bh);
            Gfx.outline(ctx, (int) TwitchHud.bx - 2, (int) TwitchHud.by - 2, (int) TwitchHud.bw + 4, (int) TwitchHud.bh + 4,
                dragTwitch ? Gfx.TEXT : hover ? Gfx.ACC1 : Gfx.alpha(Gfx.ACC1, 0x70));
        }
    }

    /** Beschriftung mit eigenem dunklen Hintergrund, damit sie auf HUDs lesbar bleibt und nichts durchmischt. */
    private void label(DrawContext ctx, String s, float hx, float hy, float hh) {
        int w = textRenderer.getWidth(s) + 8, x = (int) Math.max(2, Math.min(width - w - 2, hx));
        int y = (int) hy - 14;
        if (y < 2) y = (int) (hy + hh + 3);
        Gfx.round(ctx, x, y, w, 12, 0, 0xF0000000 | (Gfx.BG & 0xFFFFFF));
        ctx.drawText(textRenderer, s, x + 4, y + 2, Gfx.ACC1, false);
    }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        HudFeature top = null;
        for (HudFeature h : Features.huds()) if (h.drawn && (h == drag || inside(mx, my, h.bx, h.by, h.bw, h.bh))) top = h;
        if (drag != null) top = drag;
        if (top != null) label(ctx, top.name, top.bx, top.by, top.bh);
        else if (JessiConfig.get().enabled && (dragTwitch || inside(mx, my, TwitchHud.bx, TwitchHud.by, TwitchHud.bw, TwitchHud.bh)))
            label(ctx, "Twitch-Chat", TwitchHud.bx, TwitchHud.by, TwitchHud.bh);
        String t = textRenderer.trimToWidth("HUDs mit der linken Maustaste ziehen · ausgeschaltete HUDs im Menü (J) einschalten", width - 30);
        int tw = textRenderer.getWidth(t) + 12, tx = (width - tw) / 2, ty = height - 66;
        Gfx.round(ctx, tx, ty, tw, 13, 0, 0xF0000000 | (Gfx.BG & 0xFFFFFF));
        ctx.drawText(textRenderer, Text.literal(t), tx + 6, ty + 3, Gfx.TEXT, false);
    }

    private static boolean inside(int mx, int my, float x, float y, float w, float h) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }

    private void handleDrag(int mx, int my, boolean twitch) {
        long win = MinecraftClient.getInstance().getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown && my < height - 70) {
            drag = null; dragTwitch = false;
            if (twitch && inside(mx, my, TwitchHud.bx, TwitchHud.by, TwitchHud.bw, TwitchHud.bh)) { dragTwitch = true; gx = mx - TwitchHud.bx; gy = my - TwitchHud.by; }
            for (HudFeature h : Features.huds()) {
                if (h.drawn && inside(mx, my, h.bx, h.by, h.bw, h.bh)) { drag = h; dragTwitch = false; gx = mx - h.bx; gy = my - h.by; }
            }
        } else if (down && drag != null) {
            float nx = Math.max(0, Math.min(width - drag.bw, mx - gx)), ny = Math.max(0, Math.min(height - drag.bh, my - gy));
            drag.moveTo(nx / width, ny / height);
        } else if (down && dragTwitch) {
            float nx = Math.max(0, Math.min(width - TwitchHud.bw, mx - gx)), ny = Math.max(0, Math.min(height - TwitchHud.bh, my - gy));
            JessiConfig c = JessiConfig.get();
            c.x = nx / width; c.y = ny / height;
        } else if (!down) {
            if (dragTwitch) JessiConfig.get().save();
            // Losgelassen auf belegter Flaeche: das HUD bleibt an der freien Stelle, an die es ausgewichen ist
            if (drag != null && drag.drawn) {
                // Ueberlappen erlaubt: genau dort lassen; sonst an die freie Stelle setzen, an die es ausgewichen ist
                if (!dev.jessentials.core.Layout.overlapAllowed()) drag.moveTo(drag.bx / width, drag.by / height);
                Store.saveNow();
            }
            drag = null; dragTwitch = false;
        }
        wasDown = down;
    }

    @Override
    public void close() { Store.saveNow(); JessiConfig.get().save(); super.close(); }
}
