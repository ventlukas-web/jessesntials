package dev.jessentials.ui;

import dev.jessentials.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Jessentials-Trailer (32 s) zu eigener Phonk-Musik (140 BPM): Intro mit Logo-Aufbau, Drop mit Feature-Folien im Takt,
 * Break "HugoSMP", zweiter Drop mit Logo, Ende. Klick oder ESC = ueberspringen.
 */
public class TrailerScreen extends JScreen {
    private static final float BEAT = 60f / 140f, BAR = BEAT * 4, LEN = 32.3f;
    private static final String[][] SLIDES = {
        {"TWITCH-CHAT", "JessiTTVs Chat direkt im Spiel"},
        {"HUDs", "Uhrzeit · FPS · Keystrokes · Kompass · Armor"},
        {"VISUALS", "Fullbright · NoFog · Anti-Leak"},
        {"EFFEKTE", "Jump-Ringe · Luft-Partikel · Glänzender Regen"},
        {"AUKTION & GIVEAWAY", "Live mit dem Chat"},
        {"SPOTIFY", "Playlists ingame steuern"},
        {"TOOLS", "Rechner · Timer · 3D-Schematics · Lag-Analyse"},
        {"THEMES", "Dein Design · runde Ecken · eigene Farben"},
    };

    private static SoundInstance music;
    private long start = -1;
    private boolean wasDown = true;

    private static final class Music extends AbstractSoundInstance {
        Music() {
            super(Identifier.of("jessentials", "trailer"), SoundCategory.MASTER, net.minecraft.util.math.random.Random.create());
            this.volume = 1.0f;
            this.pitch = 1.0f;
            this.relative = true;
            this.attenuationType = SoundInstance.AttenuationType.NONE;
        }
    }

    public TrailerScreen(Screen parent) { super("Trailer", parent); }

    @Override
    protected void build() {
        if (start < 0) {
            start = System.currentTimeMillis();
            try {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (music != null) mc.getSoundManager().stop(music);
                music = new Music();
                mc.getSoundManager().play(music);
            } catch (Throwable ignored) {}
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    private static float ease(float x) { x = Math.max(0, Math.min(1, x)); return 1 - (1 - x) * (1 - x) * (1 - x); }

    private static float hash(int i) { long h = i * 2654435761L; h ^= h >>> 13; return (h & 0xFFFF) / 65535f; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Gfx.apply();
        TextRenderer tr = textRenderer;
        float t = (System.currentTimeMillis() - start) / 1000f;
        if (t > LEN) { close(); return; }
        int w = width, h = height;
        float beat = t / BEAT, bar = t / BAR;
        boolean drop = (bar >= 4 && bar < 12) || (bar >= 14 && bar < 18);
        float kick = drop ? (float) Math.exp(-(beat % 1f) * 5f) : 0f;

        // ---- Hintergrund ----
        ctx.fill(0, 0, w, h, 0xFF07040A);
        int tint = Gfx.alpha(Gfx.ACC1, (int) (40 + 50 * kick));
        ctx.fillGradient(0, 0, w, h, 0x00000000, tint);
        // diagonale Lichtstreifen
        for (int i = 0; i < 7; i++) {
            float sp = 40 + hash(i) * 80;
            int x = (int) ((hash(i + 50) * (w + 200) + t * sp) % (w + 200)) - 100;
            int a = (int) (18 + 30 * kick);
            Gfx.hgrad(ctx, x, 0, x + 2 + (int) (hash(i + 9) * 3), h, Gfx.alpha(Gfx.ACC1, a), Gfx.alpha(Gfx.ACC2, a));
        }
        // aufsteigende Partikel
        for (int i = 0; i < 60; i++) {
            float px = hash(i) * w, sp = 12 + hash(i + 100) * 40;
            float py = h - ((t * sp + hash(i + 200) * h) % (h + 10));
            int s = 1 + (int) (hash(i + 300) * 2);
            int col = Gfx.lerp(Gfx.ACC1, Gfx.ACC2, hash(i + 400));
            ctx.fill((int) px, (int) py, (int) px + s, (int) py + s, Gfx.alpha(col, (int) (90 + 120 * kick)));
        }

        var m = ctx.getMatrices();
        m.pushMatrix();
        // Bildschirm-Wackler auf dem Kick
        if (drop && kick > 0.4f) m.translate((hash((int) beat * 7) - 0.5f) * 6 * kick, (hash((int) beat * 13) - 0.5f) * 6 * kick);

        if (bar < 4) intro(ctx, tr, t, bar);
        else if (bar < 12) slide(ctx, tr, bar, kick);
        else if (bar < 14) breakPart(ctx, tr, t, bar);
        else outro(ctx, tr, t, bar, kick);
        m.popMatrix();

        // Balken oben/unten (Kino-Look) + Scanlines
        int cb = Math.max(10, h / 12);
        ctx.fill(0, 0, w, cb, 0xFF000000);
        ctx.fill(0, h - cb, w, h, 0xFF000000);
        for (int y = cb; y < h - cb; y += 3) ctx.fill(0, y, w, y + 1, 0x10000000);
        Gfx.hgrad(ctx, 0, cb, (int) (w * Math.min(1, t / LEN)), cb + 1, Gfx.ACC1, Gfx.ACC2);

        // Blitz auf den Drops
        float flash = 0;
        for (float d : new float[]{4 * BAR, 14 * BAR, 18 * BAR}) if (t >= d && t < d + 0.5f) flash = Math.max(flash, 1 - (t - d) / 0.5f);
        if (flash > 0) ctx.fill(0, 0, w, h, Gfx.alpha(0xFFFFFFFF, (int) (200 * flash)));
        // Ende: ausblenden
        if (t > LEN - 1.2f) ctx.fill(0, 0, w, h, Gfx.alpha(0xFF000000, (int) (255 * Math.min(1, (t - (LEN - 1.2f)) / 1.2f))));

        if (t < 6) {
            String skip = "Klick / ESC = überspringen";
            ctx.drawText(tr, skip, w - tr.getWidth(skip) - 8, h - cb + (cb - 8) / 2, 0x80FFFFFF, false);
        }
        // Klick = ueberspringen
        long win = MinecraftClient.getInstance().getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown && t > 0.5f) close();
        wasDown = down;
    }

    /** Text gross, mittig, mit Verlauf. */
    private void big(DrawContext ctx, TextRenderer tr, String s, float cx, float cy, float scale, int alpha) {
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(cx, cy);
        m.scale(scale, scale);
        int tw = tr.getWidth(Text.literal(s).styled(st -> st.withBold(true)));
        int n = Math.max(1, s.length() - 1), x = -tw / 2;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            Text tx = Text.literal(ch).styled(st -> st.withBold(true));
            ctx.drawTextWithShadow(tr, tx, x, -4, Gfx.alpha(Gfx.lerp(Gfx.ACC1, Gfx.ACC2, (float) i / n), alpha));
            x += tr.getWidth(tx);
        }
        m.popMatrix();
    }

    private void center(DrawContext ctx, TextRenderer tr, String s, float cy, int col) {
        ctx.drawTextWithShadow(tr, s, (width - tr.getWidth(s)) / 2, (int) cy, col);
    }

    private float fitScale(TextRenderer tr, String s, float max) {
        int tw = tr.getWidth(Text.literal(s).styled(st -> st.withBold(true)));
        return Math.max(1.5f, Math.min(max, width * 0.8f / Math.max(1, tw)));
    }

    private void intro(DrawContext ctx, TextRenderer tr, float t, float bar) {
        String name = "JESSENTIALS";
        int shown = (int) Math.max(0, Math.min(name.length(), (t - BEAT * 2) / BEAT * 1.0f));
        float sc = fitScale(tr, name, 6f);
        String part = name.substring(0, shown);
        // Glitch waehrend des Risers
        float gx = bar > 2 ? (hash((int) (t * 30)) - 0.5f) * 4 * (bar - 2) : 0;
        if (!part.isEmpty()) {
            int full = tr.getWidth(Text.literal(name).styled(st -> st.withBold(true)));
            int pw = tr.getWidth(Text.literal(part).styled(st -> st.withBold(true)));
            big(ctx, tr, part, width / 2f - (full - pw) * sc / 2f + gx, height / 2f - 8, sc, 255);
        }
        if (bar > 2.5f) {
            int a = (int) (255 * ease((bar - 2.5f) * 2));
            center(ctx, tr, "by JessiTTV", height / 2f + 6 * sc - 2, Gfx.alpha(Gfx.TEXT, a));
        }
    }

    private void slide(DrawContext ctx, TextRenderer tr, float bar, float kick) {
        int idx = Math.min(SLIDES.length - 1, (int) (bar - 4));
        float f = bar - (int) bar;                        // 0..1 innerhalb des Takts
        float in = ease(f / 0.22f), out = f > 0.85f ? ease((f - 0.85f) / 0.15f) : 0;
        float dx = (1 - in) * width * 0.6f - out * width * 0.6f;
        int a = (int) (255 * Math.min(in, 1 - out));
        String[] s = SLIDES[idx];
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(dx, 0);
        String num = String.format("%02d", idx + 1);
        ctx.drawText(textRenderer, Text.literal(num + " / 08").styled(st -> st.withBold(true)), (int) (width * 0.14f), (int) (height * 0.34f), Gfx.alpha(Gfx.ACC2, a), false);
        float sc = fitScale(tr, s[0], 5f) * (1 + 0.04f * kick);
        big(ctx, tr, s[0], width / 2f, height / 2f - 4, sc, Math.max(4, a));
        center(ctx, tr, s[1], height / 2f + 5 * sc, Gfx.alpha(Gfx.TEXT, Math.max(4, a)));
        int bw = (int) (width * 0.35f * in);
        Gfx.hgrad(ctx, width / 2 - bw / 2, (int) (height / 2f + 5 * sc + 14), width / 2 + bw / 2, (int) (height / 2f + 5 * sc + 15), Gfx.ACC1, Gfx.ACC2);
        m.popMatrix();
    }

    private void breakPart(DrawContext ctx, TextRenderer tr, float t, float bar) {
        float f = (bar - 12) / 2f;
        float sc = fitScale(tr, "HUGOSMP", 7f) * (0.85f + 0.15f * f);
        int a = (int) (255 * ease(f * 3));
        float gx = (hash((int) (t * 24)) - 0.5f) * 3;
        big(ctx, tr, "HUGOSMP", width / 2f + gx, height / 2f - 8, sc, a);
        center(ctx, tr, "hugosmp.net", height / 2f + 5 * sc, Gfx.alpha(Gfx.TEXT, a));
    }

    private void outro(DrawContext ctx, TextRenderer tr, float t, float bar, float kick) {
        float sc = fitScale(tr, "JESSENTIALS", 6f) * (1 + 0.05f * kick);
        big(ctx, tr, "JESSENTIALS", width / 2f, height / 2f - 14, sc, 255);
        center(ctx, tr, "by JessiTTV  ·  für HugoSMP", height / 2f + 5 * sc - 6, Gfx.TEXT);
        // Chip "J = Menü"
        String chip = "J = Menü öffnen";
        int cw = tr.getWidth(chip) + 16, cx = (width - cw) / 2, cy = (int) (height / 2f + 5 * sc + 10);
        Gfx.roundGrad(ctx, cx, cy, cw, 16, Gfx.ACC1, Gfx.ACC2);
        ctx.drawText(tr, chip, cx + 8, cy + 4, 0xFF1A1016, false);
        // Lauftext mit allen Features
        String ticker = "  TWITCH-CHAT  ·  HUDs  ·  FULLBRIGHT  ·  NOFOG  ·  ANTI-LEAK  ·  JUMP-RINGE  ·  REGEN  ·  AUKTION  ·  GIVEAWAY  ·  SPOTIFY  ·  RECHNER  ·  TIMER  ·  SCHEMATICS  ·  THEMES  ";
        int tw = tr.getWidth(ticker);
        int off = (int) ((t * 60) % tw);
        int y = height - Math.max(10, height / 12) - 16;
        for (int x = -off; x < width; x += tw) ctx.drawText(tr, ticker, x, y, Gfx.alpha(Gfx.ACC2, 200), false);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void close() {
        try { if (music != null) MinecraftClient.getInstance().getSoundManager().stop(music); } catch (Throwable ignored) {}
        music = null;
        super.close();
    }
}
