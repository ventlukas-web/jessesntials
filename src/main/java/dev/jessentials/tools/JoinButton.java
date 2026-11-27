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
            if (isOn()) {
                int bw = 240, bh = 28, minY = screen.height;
                for (ButtonWidget b : Screens.getButtons(screen)) minY = Math.min(minY, b.getY());
                int y = minY - bh - 8;
                if (y < 30) { int d = 30 - y; for (ButtonWidget b : Screens.getButtons(screen)) b.setY(b.getY() + d); y += d; }
                join = ButtonWidget.builder(Text.literal(name() + " beitreten"), b -> connect(client, screen))
                    .dimensions(screen.width / 2 - bw / 2, y, bw, bh).build();
                Screens.getButtons(screen).add(join);
            }
            menu = ButtonWidget.builder(Text.literal("Jessentials"), b -> client.setScreen(new MenuScreen(screen)))
                .dimensions(screen.width - 96, screen.height - 34, 88, 20).build();
            Screens.getButtons(screen).add(menu);
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, d) -> paint(ctx, client, mx, my));
        });
    }

    /** Die beiden Knoepfe im Jessi-Design ueber die Vanilla-Optik zeichnen. */
    private void paint(DrawContext ctx, MinecraftClient mc, int mx, int my) {
        Gfx.apply();
        if (join != null && join.visible) {
            boolean hover = join.isMouseOver(mx, my);
            int x = join.getX(), y = join.getY(), w = join.getWidth(), h = join.getHeight();
            Ui.tile(ctx, x, y, w, h, hover, true);
            String t = name() + " beitreten";
            ctx.drawText(mc.textRenderer, Text.literal(t).styled(st -> st.withBold(true)), x + (w - mc.textRenderer.getWidth(t) - 1) / 2, y + (h - 8) / 2 - 4, 0xFF1A1016, false);
            String sub = ip();
            ctx.drawText(mc.textRenderer, sub, x + (w - mc.textRenderer.getWidth(sub)) / 2, y + (h - 8) / 2 + 6, 0xB01A1016, false);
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
