package dev.jessentials.hud;

import dev.jessentials.Gfx;
import dev.jessentials.core.HudFeature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Zaehlt ausgewaehlte Items im Inventar (z. B. Totems, Goldaepfel, Perlen) und zeigt sie mit Symbol. */
public class ItemCounterHud extends HudFeature {
    private final List<Item> items = new ArrayList<>();
    private final List<Integer> counts = new ArrayList<>();
    private String parsedFrom = null;

    public ItemCounterHud() {
        super("itemcount", "Item-Zähler", "Zählt ausgewählte Items im Inventar.", false, 0.88f, 0.45f);
        text("items", "Items (Komma)", "totem_of_undying,golden_apple,ender_pearl,experience_bottle,arrow");
        bool("hideZero", "Leere ausblenden", false);
    }

    private void parse() {
        String src = s("items", "totem_of_undying,golden_apple,ender_pearl,experience_bottle,arrow");
        if (src.equals(parsedFrom)) return;
        parsedFrom = src;
        items.clear();
        for (String p : src.split(",")) {
            Identifier id = Identifier.tryParse(p.trim().contains(":") ? p.trim() : "minecraft:" + p.trim());
            if (id == null || !Registries.ITEM.containsId(id)) continue;
            items.add(Registries.ITEM.get(id));
        }
    }

    @Override
    public void tick(MinecraftClient mc) {
        parse();
        if (mc.player == null || mc.world == null || mc.world.getTime() % 5 != 0) return;
        List<Integer> c = new ArrayList<>();
        var inv = mc.player.getInventory();
        for (Item it : items) {
            int n = 0;
            for (int i = 0; i < inv.size(); i++) { ItemStack s = inv.getStack(i); if (s.isOf(it)) n += s.getCount(); }
            c.add(n);
        }
        counts.clear(); counts.addAll(c);
    }

    private int count(int i) { return i < counts.size() ? counts.get(i) : 0; }

    private List<Integer> shown() {
        parse();
        List<Integer> l = new ArrayList<>();
        boolean hz = b("hideZero", false);
        for (int i = 0; i < items.size(); i++) if (!hz || count(i) > 0) l.add(i);
        return l;
    }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        int n = shown().size();
        return n == 0 ? null : new int[]{58, n * 18 + 6};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        int y = 4;
        for (int i : shown()) {
            ctx.drawItem(new ItemStack(items.get(i)), 7, y);
            String n = String.valueOf(count(i));
            ctx.drawTextWithShadow(tr, n, w - 6 - tr.getWidth(n), y + 5, count(i) == 0 ? Gfx.MUTED : Gfx.TEXT);
            y += 18;
        }
    }
}
