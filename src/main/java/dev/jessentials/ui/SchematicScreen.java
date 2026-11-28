package dev.jessentials.ui;

import dev.jessentials.Gfx;
import dev.jessentials.tools.Litematic;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EmptyBlockView;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 3D-Vorschau fuer .litematic aus dem schematics-Ordner: drehen (linke Maustaste ziehen), zoomen, Ebene fuer Ebene ansehen,
 * Materialliste. Eigener kleiner Software-Renderer (Bloecke als schattierte Quadrate, hinten zuerst).
 */
public class SchematicScreen extends JScreen {
    private static final int LIST_W = 130;
    private final List<Path> files = new ArrayList<>();
    private int scroll;
    private static Path selected;
    private static Litematic schem;
    private static String error;
    private static float yaw = 0.7f, pitch = 0.55f, zoom = 1f;
    private static int layer = -1;
    private static boolean showMats = false;

    // Sichtbare Bloecke (Innenbloecke weggelassen) + sortierte Zeichenreihenfolge
    private int[] visible = new int[0];
    private int[] color = new int[0];
    private Integer[] order = new Integer[0];
    private float sortedYaw = Float.NaN, sortedPitch = Float.NaN;
    private int sortedLayer = Integer.MIN_VALUE;

    private boolean wasDown, dragging;
    private int barTop;
    private double lastMx, lastMy;

    public SchematicScreen(Screen parent) { super("Schematic-Vorschau", parent); }

    public static Path dir() { return FabricLoader.getInstance().getGameDir().resolve("schematics"); }

    @Override
    protected void build() {
        files.clear();
        try {
            Files.createDirectories(dir());
            try (Stream<Path> s = Files.walk(dir(), 3)) {
                s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".litematic")).sorted().forEach(files::add);
            }
        } catch (Exception ignored) {}
        int rows = Math.max(1, (height - 36 - 56) / 20);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, files.size() - rows)));
        int y = 36;
        for (int i = scroll; i < Math.min(files.size(), scroll + rows); i++) {
            Path p = files.get(i);
            String n = p.getFileName().toString().replace(".litematic", "");
            button(() -> n, () -> load(p), 10, y, LIST_W, 18, () -> p.equals(selected) ? ACCENT : PLAIN);
            y += 20;
        }
        if (files.size() > rows) {
            button("▲", () -> { scroll = Math.max(0, scroll - rows); clearAndInit(); }, 10, height - 50, LIST_W / 2 - 2, 16, PLAIN);
            button("▼", () -> { scroll += rows; clearAndInit(); }, 10 + LIST_W / 2 + 2, height - 50, LIST_W / 2 - 2, 16, PLAIN);
        }
        button("Ordner öffnen", () -> {
            try { net.minecraft.util.Util.getOperatingSystem().open(dir().toFile()); } catch (Throwable ignored) {}
        }, 10, height - 30, LIST_W, 18, PLAIN);

        // Untere Leiste als Fluss-Layout: passt nicht alles in eine Zeile, geht es in eine zweite – nichts ueberlappt
        record B(java.util.function.Supplier<String> label, Runnable act, int w, java.util.function.Supplier<Integer> style) {}
        List<B> bar = new ArrayList<>();
        bar.add(new B(() -> "−", () -> zoom = Math.max(0.2f, zoom / 1.25f), 20, () -> PLAIN));
        bar.add(new B(() -> "+", () -> zoom = Math.min(12f, zoom * 1.25f), 20, () -> PLAIN));
        bar.add(new B(() -> "Ebene −", () -> stepLayer(-1), 52, () -> PLAIN));
        bar.add(new B(() -> "Ebene +", () -> stepLayer(1), 52, () -> PLAIN));
        bar.add(new B(() -> layer < 0 ? "Alle Ebenen" : "Ebene " + (layer + 1), () -> layer = -1, 74, () -> layer < 0 ? GHOST : ACCENT));
        bar.add(new B(() -> showMats ? "Materialien ✓" : "Materialien", () -> showMats = !showMats, 80, () -> showMats ? ACCENT : PLAIN));
        bar.add(new B(() -> "Neu laden", () -> { if (selected != null) load(selected); clearAndInit(); }, 64, () -> PLAIN));
        bar.add(new B(() -> "Fertig", this::close, 62, () -> ACCENT));
        int left = LIST_W + 20, right = width - 12, gap = 4;
        List<List<B>> rowsList = new ArrayList<>();
        List<B> cur = new ArrayList<>();
        int used = 0;
        for (B x : bar) {
            if (!cur.isEmpty() && left + used + x.w() > right) { rowsList.add(cur); cur = new ArrayList<>(); used = 0; }
            cur.add(x); used += x.w() + gap;
        }
        rowsList.add(cur);
        barTop = height - 10 - rowsList.size() * 22;
        int ry = barTop + 2;
        for (List<B> r : rowsList) {
            int x = left;
            for (B b0 : r) { button(b0.label(), b0.act(), x, ry, b0.w(), 18, b0.style()); x += b0.w() + gap; }
            ry += 22;
        }
        if (schem != null) prepare();
    }

    private void stepLayer(int d) {
        if (schem == null) return;
        if (layer < 0) layer = d > 0 ? 0 : schem.sy - 1;
        else layer = Math.max(0, Math.min(schem.sy - 1, layer + d));
    }

    private void load(Path p) {
        selected = p; error = null; layer = -1;
        try { schem = Litematic.load(p); }
        catch (Throwable t) { schem = null; error = "Konnte nicht gelesen werden: " + t.getClass().getSimpleName(); }
        if (schem != null) {
            float maxDim = Math.max(1, Math.max(schem.sx, Math.max(schem.sy, schem.sz)));
            zoom = Math.max(0.3f, Math.min(10f, 1.6f * 90f / maxDim / 3f));
            prepare();
        }
    }

    private static long key(int x, int y, int z) { return ((long) x & 0x1FFFFF) | (((long) y & 0x1FFFFF) << 21) | (((long) z & 0x1FFFFF) << 42); }

    /** Innenbloecke (rundum zu) weglassen, Farben vorberechnen. */
    private void prepare() {
        Set<Long> occ = new HashSet<>();
        for (int i = 0; i < schem.count; i++) occ.add(key(schem.x[i], schem.y[i], schem.z[i]));
        List<Integer> vis = new ArrayList<>();
        for (int i = 0; i < schem.count; i++) {
            int x = schem.x[i], y = schem.y[i], z = schem.z[i];
            boolean inner = occ.contains(key(x + 1, y, z)) && occ.contains(key(x - 1, y, z)) && occ.contains(key(x, y + 1, z))
                && occ.contains(key(x, y - 1, z)) && occ.contains(key(x, y, z + 1)) && occ.contains(key(x, y, z - 1));
            if (!inner) vis.add(i);
        }
        visible = vis.stream().mapToInt(Integer::intValue).toArray();
        color = new int[visible.length];
        for (int k = 0; k < visible.length; k++) {
            int i = visible[k];
            int c = colorOf(schem.state[i]);
            boolean topOpen = !occ.contains(key(schem.x[i], schem.y[i] + 1, schem.z[i]));
            color[k] = shade(c, topOpen ? 1.0f : 0.78f);
        }
        sortedYaw = Float.NaN;
    }

    private static int colorOf(BlockState st) {
        try {
            int c = st.getMapColor(EmptyBlockView.INSTANCE, BlockPos.ORIGIN).color;
            if (c != 0) return 0xFF000000 | c;
        } catch (Throwable ignored) {}
        return 0xFFB8D8EA; // Glas & Co.
    }

    private static int shade(int c, float f) {
        int r = (int) (((c >> 16) & 0xFF) * f), g = (int) (((c >> 8) & 0xFF) * f), b = (int) ((c & 0xFF) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void sort() {
        if (yaw == sortedYaw && pitch == sortedPitch && layer == sortedLayer) return;
        sortedYaw = yaw; sortedPitch = pitch; sortedLayer = layer;
        float cy = (float) Math.cos(yaw), syw = (float) Math.sin(yaw), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float hx = schem.sx / 2f, hy = schem.sy / 2f, hz = schem.sz / 2f;
        float[] depth = new float[visible.length];
        List<Integer> idx = new ArrayList<>();
        for (int k = 0; k < visible.length; k++) {
            int i = visible[k];
            if (layer >= 0 && schem.y[i] != layer) continue;
            float x = schem.x[i] + 0.5f - hx, y = schem.y[i] + 0.5f - hy, z = schem.z[i] + 0.5f - hz;
            float z1 = x * syw + z * cy;
            depth[k] = y * sp + z1 * cp;
            idx.add(k);
        }
        order = idx.toArray(new Integer[0]);
        Arrays.sort(order, (a, b) -> Float.compare(depth[a], depth[b]));
    }

    @Override
    protected void background(DrawContext ctx, int mx, int my) {
        panel(ctx, 4, 4, width - 8, height - 8);
        ctx.fill(LIST_W + 16, 32, width - 12, barTop - 2, 0x30000000);
    }

    @Override
    protected void foreground(DrawContext ctx, int mx, int my, float delta) {
        logo(ctx, 12, 12);
        ctx.drawText(textRenderer, "Schematic-Vorschau", 12 + logoW() + 8, 12, Gfx.MUTED, false);
        if (files.isEmpty()) {
            ctx.drawText(textRenderer, "Keine .litematic im", 12, 40, Gfx.MUTED, false);
            ctx.drawText(textRenderer, "schematics-Ordner.", 12, 52, Gfx.MUTED, false);
        }
        int vx = LIST_W + 16, vy = 32, vw = width - 12 - vx, vh = barTop - 2 - vy;
        handleDrag(mx, my, vx, vy, vw, vh);
        if (error != null) { ctx.drawTextWithShadow(textRenderer, error, vx + 10, vy + 10, Gfx.BAD); return; }
        if (schem == null) {
            String t = "Links eine Schematic wählen";
            ctx.drawTextWithShadow(textRenderer, t, vx + (vw - textRenderer.getWidth(t)) / 2, vy + vh / 2, Gfx.MUTED);
            return;
        }
        sort();
        float cy = (float) Math.cos(yaw), syw = (float) Math.sin(yaw), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float hx = schem.sx / 2f, hy = schem.sy / 2f, hz = schem.sz / 2f;
        float scale = zoom * 3f;
        int matW = showMats ? 156 : 0;
        int s = Math.max(1, Math.round(scale)), cxs = vx + (vw - matW) / 2, cys = vy + vh / 2;
        int step = order.length > 60000 ? 3 : order.length > 30000 ? 2 : 1;
        ctx.enableScissor(vx, vy, vx + vw - matW, vy + vh);
        for (int n = 0; n < order.length; n += step) {
            int k = order[n], i = visible[k];
            float x = schem.x[i] + 0.5f - hx, y = schem.y[i] + 0.5f - hy, z = schem.z[i] + 0.5f - hz;
            float x1 = x * cy - z * syw, z1 = x * syw + z * cy;
            float y2 = y * cp - z1 * sp;
            int px = cxs + Math.round(x1 * scale) - s / 2, py = cys - Math.round(y2 * scale) - s / 2;
            if (px + s < vx || py + s < vy || px > vx + vw - matW || py > vy + vh) continue;
            int c = color[k];
            ctx.fill(px, py, px + s, py + s, c);
            if (s >= 4) {
                ctx.fill(px, py + s - 1, px + s, py + s, shade(c, 0.7f));
                ctx.fill(px + s - 1, py, px + s, py + s - 1, shade(c, 0.82f));
            }
        }
        ctx.disableScissor();

        String info = schem.name + "  ·  " + schem.sx + "×" + schem.sy + "×" + schem.sz + "  ·  " + schem.count + " Blöcke";
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(info, vw - matW - 12), vx + 6, vy + 6, Gfx.TEXT);
        ctx.drawText(textRenderer, "Ziehen = drehen", vx + 6, vy + 18, Gfx.MUTED, false);
        if (showMats) materials(ctx, vx + vw - 150, vy + 6, vh - 12);
    }

    private void materials(DrawContext ctx, int x, int y, int maxH) {
        List<Map.Entry<String, Integer>> l = new ArrayList<>(schem.materials.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        int n = Math.max(1, Math.min(Math.min(30, l.size()), (maxH - 18) / 11));
        Gfx.round(ctx, x - 4, y - 4, 148, n * 11 + 18, 2, Gfx.alpha(0xFF000000 | Gfx.BG, 0xE0));
        ctx.drawText(textRenderer, "— MATERIALIEN", x, y, Gfx.MUTED, false);
        for (int i = 0; i < n; i++) {
            var e = l.get(i);
            int cnt = e.getValue();
            String amount = cnt >= 64 ? (cnt / 64) + "×64" + (cnt % 64 > 0 ? "+" + cnt % 64 : "") : String.valueOf(cnt);
            String nm = textRenderer.trimToWidth(e.getKey().replace('_', ' '), 80);
            ctx.drawText(textRenderer, nm, x, y + 12 + i * 11, Gfx.TEXT, false);
            ctx.drawText(textRenderer, amount, x + 140 - textRenderer.getWidth(amount), y + 12 + i * 11, Gfx.ACC2, false);
        }
    }

    private void handleDrag(int mx, int my, int vx, int vy, int vw, int vh) {
        long h = MinecraftClient.getInstance().getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean inside = mx >= vx && mx <= vx + vw && my >= vy && my <= vy + vh - 2;
        if (down && !wasDown && inside) { dragging = true; lastMx = mx; lastMy = my; }
        else if (down && dragging) {
            yaw += (float) (mx - lastMx) * 0.012f;
            pitch = Math.max(-1.45f, Math.min(1.45f, pitch + (float) (my - lastMy) * 0.012f));
            lastMx = mx; lastMy = my;
        } else if (!down) dragging = false;
        wasDown = down;
    }
}
