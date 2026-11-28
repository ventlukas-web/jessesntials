package dev.jessentials.tools;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Ui;
import dev.jessentials.ui.MenuScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;

/** Grosser "HugoSMP beitreten"-Button im Hauptmenue (Server einstellbar) und ein Jessentials-Knopf unten rechts. */
public class JoinButton extends Feature {
    private ButtonWidget join, menu;

    public JoinButton() {
        super("join", "Beitreten-Button", "Großer Button im Hauptmenü: direkt auf den Server.", Category.SERVER, true);
        text("name", "Server-Name", "HugoSMP");
        text("ip", "Server-Adresse", "hugosmp.net");
        action("Jetzt beitreten", () -> connect(MinecraftClient.getInstance(), MinecraftClient.getInstance().currentScreen));
    }

    @Override public boolean listed() { return false; }

    private String name() { String n = s("name", "HugoSMP").trim(); return n.isEmpty() ? "Server" : n; }

    private String ip() { String i = s("ip", "hugosmp.net").trim(); return i.isEmpty() ? "hugosmp.net" : i; }

    public void connect(MinecraftClient mc, Screen from) {
        ServerInfo info = new ServerInfo(name(), ip(), ServerInfo.ServerType.OTHER);
        ConnectScreen.connect(from == null ? new TitleScreen() : from, mc, ServerAddress.parse(ip()), info, false, null);
    }

    @Override
    public void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof TitleScreen)) return;
            join = null;
            if (isOn()) layoutJoin(client, screen);
            int menuY = screen.height - 34;
            // nach oben ausweichen, falls dort schon etwas liegt (z. B. Knoepfe anderer Mods)
            for (int tries = 0; tries < 10 && overlaps(screen, screen.width - 96, menuY, 88, 20); tries++) menuY -= 24;
            menu = ButtonWidget.builder(Text.literal("Jessentials"), b -> client.setScreen(new MenuScreen(screen)))
                .dimensions(screen.width - 96, menuY, 88, 20).build();
            Screens.getButtons(screen).add(menu);
            // Vor jedem Bild pruefen: Launcher/Mods verschieben die Knoepfe manchmal erst nach dem Aufbau
            ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, d) -> keepFree(s));
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, d) -> paint(ctx, client, mx, my));
        });
    }

    private static boolean isKey(net.minecraft.client.gui.widget.ClickableWidget w, String key) {
        return w.getMessage().getContent() instanceof net.minecraft.text.TranslatableTextContent t && t.getKey().equals(key);
    }

    private static boolean overlaps(Screen screen, int x, int y, int w, int h) { return overlaps(screen, x, y, w, h, null); }

    private static boolean overlaps(Screen screen, int x, int y, int w, int h, Object ignore) {
        for (var b : Screens.getButtons(screen)) {
            if (!b.visible || b == ignore) continue;
            if (x < b.getX() + b.getWidth() && x + w > b.getX() && y < b.getY() + b.getHeight() && y + h > b.getY()) return true;
        }
        return false;
    }

    /**
     * Beitreten-Button oberhalb von Einzelspieler in den freien Platz setzen. Kein anderer Knopf wird verschoben;
     * ist die Stelle belegt, rueckt nur der Beitreten-Button weiter nach oben (oder wird weggelassen).
     */
    private void layoutJoin(MinecraftClient client, Screen screen) {
        net.minecraft.client.gui.widget.ClickableWidget sp = null;
        for (var b : Screens.getButtons(screen)) if (isKey(b, "menu.singleplayer")) { sp = b; break; }
        int bw = 200, bh = 20, gap = 4, x = screen.width / 2 - bw / 2;
        int top = screen.height;
        if (sp != null) { bw = sp.getWidth(); x = sp.getX(); top = sp.getY(); }
        else for (var b : Screens.getButtons(screen)) if (b.getX() < x + bw && b.getX() + b.getWidth() > x) top = Math.min(top, b.getY());
        int y = top - bh - gap;
        while (y >= 4 && overlaps(screen, x, y, bw, bh)) y -= 4;
        if (y < 4) return; // kein freier Platz: lieber kein Knopf als etwas verdecken
        join = ButtonWidget.builder(Text.literal(name() + " beitreten"), b -> connect(client, screen)).dimensions(x, y, bw, bh).build();
        Screens.getButtons(screen).add(join);
    }

    /**
     * Beitreten-Button darf nie etwas ueberdecken: liegt er auf einem anderen Knopf, rueckt er nach oben;
     * gibt es keinen Platz, wird er ausgeblendet (und faengt dann auch keine Klicks ab).
     */
    private void keepFree(Screen screen) {
        if (join == null) return;
        int x = join.getX(), w = join.getWidth(), h = join.getHeight();
        if (!overlaps(screen, x, join.getY(), w, h, join)) { if (!join.visible) { join.visible = true; join.active = true; } return; }
        int top = screen.height;
        for (var b : Screens.getButtons(screen)) if (b != join && b != menu && b.visible && b.getX() < x + w && b.getX() + b.getWidth() > x) top = Math.min(top, b.getY());
        int y = Math.min(join.getY(), top - h - 4);
        while (y >= 4 && overlaps(screen, x, y, w, h, join)) y -= 4;
        if (y >= 4) { join.setY(y); join.visible = true; join.active = true; }
        else { join.visible = false; join.active = false; }
    }

    /** Die beiden Knoepfe im Jessi-Design ueber die Vanilla-Optik zeichnen. */
    private void paint(DrawContext ctx, MinecraftClient mc, int mx, int my) {
        Gfx.apply();
        if (join != null && join.visible) {
            boolean hover = join.isMouseOver(mx, my);
            int x = join.getX(), y = join.getY(), w = join.getWidth(), h = join.getHeight();
            Ui.tile(ctx, x, y, w, h, hover, true);
            String t = name() + " beitreten";
            ctx.drawText(mc.textRenderer, Text.literal(t).styled(st -> st.withBold(true)), x + (w - mc.textRenderer.getWidth(t) - 1) / 2, y + (h - 8) / 2, 0xFF1A1016, false);
        }
        if (menu != null && menu.visible) {
            boolean hover = menu.isMouseOver(mx, my);
            int x = menu.getX(), y = menu.getY(), w = menu.getWidth(), h = menu.getHeight();
            Ui.tile(ctx, x, y, w, h, hover, false);
            String t = "Jessentials";
            ctx.drawText(mc.textRenderer, t, x + (w - mc.textRenderer.getWidth(t)) / 2, y + (h - 8) / 2, Gfx.ACC1, false);
        }
    }
}
