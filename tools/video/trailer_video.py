import sys, math, os, subprocess
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

W, H = int(sys.argv[1]), int(sys.argv[2]); OUT = sys.argv[3]; FPS = 30
BEAT = 60 / 140; BAR = BEAT * 4; LEN = 32.3
ACC1 = np.array([255, 111, 181]); ACC2 = np.array([255, 179, 138]); TEXT = (255, 240, 246); MUTED = (184, 154, 168)
PIX = "/mnt/skills/examples/canvas-design/canvas-fonts/PixelifySans-Medium.ttf"
SILK = "/mnt/skills/examples/canvas-design/canvas-fonts/Silkscreen-Regular.ttf"
U = min(W, H) / 1080  # Grundeinheit
FONTS = {}
def font(path, size):
    k = (path, int(size))
    if k not in FONTS: FONTS[k] = ImageFont.truetype(path, max(8, int(size)))
    return FONTS[k]

SLIDES = [("TWITCH-CHAT", "JessiTTVs Chat direkt im Spiel"), ("HUDs", "Uhrzeit · FPS · Keystrokes · Kompass · Armor"),
          ("VISUALS", "Fullbright · NoFog · Anti-Leak"), ("EFFEKTE", "Jump-Ringe · Lichtkugeln · Glänzender Regen"),
          ("AUKTION & GIVEAWAY", "Live mit dem Chat"), ("SPOTIFY", "Playlists ingame steuern"),
          ("TOOLS", "Rechner · Timer · 3D-Schematics · Lag-Analyse"), ("THEMES", "Dein Design · runde Ecken · eigene Farben")]

def hsh(i):
    h = (i * 2654435761) & 0xFFFFFFFF; h ^= h >> 13; return (h & 0xFFFF) / 65535
def ease(x): x = max(0, min(1, x)); return 1 - (1 - x) ** 3
def lerpc(t): return tuple(int(v) for v in ACC1 + (ACC2 - ACC1) * t)

# Vorberechnet: Grund, Tönung, Scanlines, Verlauf
base = Image.new("RGB", (W, H), (7, 4, 10))
yy = np.linspace(0, 1, H)[:, None, None]
tint_arr = (np.zeros((H, W, 3)) + ACC1[None, None, :]) * yy
tint = Image.fromarray(tint_arr.astype(np.uint8))
scan = Image.new("RGBA", (W, H), (0, 0, 0, 0)); sd = ImageDraw.Draw(scan)
for y in range(0, H, max(2, int(3 * U))): sd.line([(0, y), (W, y)], fill=(0, 0, 0, 22))
def hgrad(w, h):
    x = np.linspace(0, 1, max(1, w))[None, :, None]
    a = (ACC1[None, None, :] + (ACC2 - ACC1)[None, None, :] * x)
    return Image.fromarray(np.repeat(a, max(1, h), axis=0).astype(np.uint8))

def gtext(img, s, cx, cy, size, alpha=255, glow=True, fnt=PIX):
    f = font(fnt, size)
    bb = f.getbbox(s); tw, th = bb[2] - bb[0], bb[3] - bb[1]
    pad = int(size * 0.4)
    mask = Image.new("L", (tw + pad * 2, th + pad * 2), 0)
    ImageDraw.Draw(mask).text((pad - bb[0], pad - bb[1]), s, font=f, fill=alpha)
    x0, y0 = int(cx - tw / 2 - pad), int(cy - th / 2 - pad)
    grad = hgrad(mask.width, mask.height)
    if glow:
        gm = mask.filter(ImageFilter.GaussianBlur(size * 0.18)).point(lambda v: int(v * 0.85))
        img.paste(grad, (x0, y0), gm)
    img.paste(grad, (x0, y0), mask)
    return tw, th

def ctext(img, s, cy, size, col, alpha=255, fnt=SILK):
    """Zentrierter Text; zu breit -> an ' · ' umbrechen, notfalls kleiner. Ueberlaeuft nie den Rand."""
    d = ImageDraw.Draw(img, "RGBA")
    maxw = W * 0.88
    lines = [s]
    if font(fnt, size).getlength(s) > maxw and " · " in s:
        parts = s.split(" · "); lines = []; cur = ""
        for p in parts:
            cand = p if not cur else cur + " · " + p
            if font(fnt, size).getlength(cand) > maxw and cur: lines.append(cur); cur = p
            else: cur = cand
        lines.append(cur)
    while size > 10 and max(font(fnt, size).getlength(l) for l in lines) > maxw: size -= 2
    f = font(fnt, size); lh = size * 1.35
    y0 = cy - (len(lines) - 1) * lh / 2
    for i, l in enumerate(lines):
        bb = f.getbbox(l); tw = bb[2] - bb[0]
        d.text(((W - tw) / 2 - bb[0], y0 + i * lh - (bb[3] - bb[1]) / 2 - bb[1]), l, font=f, fill=col + (alpha,))
    return len(lines) * lh

def fit(s, maxsize, fnt=PIX):
    size = maxsize
    while size > 20 and font(fnt, size).getlength(s) > W * 0.84: size -= 4
    return size

def frame(t):
    beat = t / BEAT; bar = t / BAR
    drop = (4 <= bar < 12) or (14 <= bar < 18)
    kick = math.exp(-(beat % 1) * 5) if drop else 0
    img = Image.blend(base, tint, 0.16 + 0.22 * kick)
    d = ImageDraw.Draw(img, "RGBA")
    # Lichtstreifen
    for i in range(7):
        sp = (40 + hsh(i) * 80) * U * 2
        x = int((hsh(i + 50) * (W + 400) + t * sp) % (W + 400)) - 200
        a = int(20 + 34 * kick); wd = int((2 + hsh(i + 9) * 4) * U * 1.5)
        d.rectangle([x, 0, x + wd, H], fill=lerpc(hsh(i + 3)) + (a,))
    # Partikel + Bokeh
    for i in range(70):
        px = hsh(i) * W; sp = (12 + hsh(i + 100) * 40) * U * 2
        py = H - ((t * sp + hsh(i + 200) * H) % (H + 20))
        r = (1 + hsh(i + 300) * 2.5) * U * 2
        d.ellipse([px - r, py - r, px + r, py + r], fill=lerpc(hsh(i + 400)) + (int(110 + 120 * kick),))
    glowl = Image.new("RGBA", (W, H), (0, 0, 0, 0)); gd = ImageDraw.Draw(glowl)
    for i in range(14):
        px = (hsh(i + 900) * W + math.sin(t * 0.3 + i) * 40 * U) % W
        py = (hsh(i + 950) * H - t * 10 * U) % H
        r = (18 + hsh(i + 990) * 40) * U
        gd.ellipse([px - r, py - r, px + r, py + r], fill=lerpc(hsh(i + 999)) + (int(40 + 40 * kick),))
    img.paste(glowl.filter(ImageFilter.GaussianBlur(14 * U)), (0, 0), glowl.filter(ImageFilter.GaussianBlur(14 * U)))

    # Inhalt (mit Wackler auf dem Kick)
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    if bar < 4:
        name = "JESSENTIALS"; shown = int(max(0, min(len(name), (t - BEAT * 2) / BEAT)))
        size = fit(name, 230 * U)
        if shown:
            f = font(PIX, size); full = f.getlength(name); part = name[:shown]; pw = f.getlength(part)
            gx = (hsh(int(t * 30)) - 0.5) * 8 * U * max(0, bar - 2)
            gtext(layer, part, W / 2 - (full - pw) / 2 + gx, H / 2 - 30 * U, size)
        if bar > 2.5:
            ctext(layer, "by JessiTTV", H / 2 + size * 0.55, 46 * U, TEXT, int(255 * ease((bar - 2.5) * 2)))
    elif bar < 12:
        idx = min(7, int(bar - 4)); fr = bar - int(bar)
        inn = ease(fr / 0.22); out = ease((fr - 0.85) / 0.15) if fr > 0.85 else 0
        dx = (1 - inn) * W * 0.6 - out * W * 0.6
        a = int(255 * max(0.02, min(inn, 1 - out)))
        s1, s2 = SLIDES[idx]
        sl = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        size = fit(s1, 190 * U) * (1 + 0.04 * kick)
        ImageDraw.Draw(sl).text((W * 0.12, H * 0.30), f"{idx + 1:02d} / 08", font=font(SILK, 40 * U), fill=tuple(int(v) for v in ACC2) + (a,))
        gtext(sl, s1, W / 2, H / 2 - 20 * U, size, a)
        sub_h = ctext(sl, s2, H / 2 + size * 0.62 + (12 * U if W < H else 0), 40 * U, TEXT, a)
        bw = int(W * 0.35 * inn); yb = int(H / 2 + size * 0.62 + sub_h / 2 + 34 * U)
        if bw > 2: sl.paste(hgrad(bw, max(2, int(4 * U))), (W // 2 - bw // 2, yb))
        layer.alpha_composite(sl.transform(sl.size, Image.AFFINE, (1, 0, -dx, 0, 1, 0)))
    elif bar < 14:
        f = (bar - 12) / 2; size = fit("HUGOSMP", 260 * U) * (0.85 + 0.15 * f); a = int(255 * ease(f * 3))
        gtext(layer, "HUGOSMP", W / 2 + (hsh(int(t * 24)) - 0.5) * 8 * U, H / 2 - 30 * U, size, a)
        ctext(layer, "hugosmp.net", H / 2 + size * 0.55, 50 * U, TEXT, a)
    else:
        size = fit("JESSENTIALS", 210 * U) * (1 + 0.05 * kick)
        gtext(layer, "JESSENTIALS", W / 2, H / 2 - 50 * U, size)
        ctext(layer, "by JessiTTV  ·  für HugoSMP", H / 2 + size * 0.45, 42 * U, TEXT)
        chip = "J = Menü öffnen"; cf = font(SILK, 36 * U); cw = int(cf.getlength(chip) + 50 * U); chh = int(64 * U)
        cx, cy = (W - cw) // 2, int(H / 2 + size * 0.45 + 50 * U)
        m = Image.new("L", (cw, chh), 0); ImageDraw.Draw(m).rounded_rectangle([0, 0, cw - 1, chh - 1], radius=chh // 2, fill=255)
        layer.paste(hgrad(cw, chh), (cx, cy), m)
        ImageDraw.Draw(layer).text((cx + 25 * U, cy + (chh - 36 * U) / 2 - 4 * U), chip, font=cf, fill=(26, 16, 22, 255))
        ticker = "   TWITCH-CHAT · HUDs · FULLBRIGHT · NOFOG · ANTI-LEAK · JUMP-RINGE · REGEN · AUKTION · GIVEAWAY · SPOTIFY · RECHNER · TIMER · SCHEMATICS · THEMES"
        tf = font(SILK, 30 * U); tw = tf.getlength(ticker); off = (t * 180 * U) % tw
        x = -off; ty = H - max(10, H / 12) - 60 * U
        while x < W:
            ImageDraw.Draw(layer).text((x, ty), ticker, font=tf, fill=tuple(int(v) for v in ACC2) + (210,)); x += tw
    if drop and kick > 0.4:
        sx, sy = (hsh(int(beat) * 7) - 0.5) * 14 * U * kick, (hsh(int(beat) * 13) - 0.5) * 14 * U * kick
        layer = layer.transform(layer.size, Image.AFFINE, (1, 0, -sx, 0, 1, -sy))
    img = img.convert("RGBA"); img.alpha_composite(layer); img.alpha_composite(scan)
    d = ImageDraw.Draw(img, "RGBA")
    cb = max(10, H // 12)
    d.rectangle([0, 0, W, cb], fill=(0, 0, 0, 255)); d.rectangle([0, H - cb, W, H], fill=(0, 0, 0, 255))
    pw = int(W * min(1, t / LEN))
    if pw > 1: img.paste(hgrad(pw, max(2, int(3 * U))), (0, cb))
    flash = 0
    for dd in (4 * BAR, 14 * BAR, 18 * BAR):
        if dd <= t < dd + 0.5: flash = max(flash, 1 - (t - dd) / 0.5)
    if flash: img.alpha_composite(Image.new("RGBA", (W, H), (255, 255, 255, int(200 * flash))))
    if t > LEN - 1.2: img.alpha_composite(Image.new("RGBA", (W, H), (0, 0, 0, int(255 * min(1, (t - (LEN - 1.2)) / 1.2)))))
    return img.convert("RGB")

if OUT.endswith(".png"):
    frame(float(sys.argv[4])).save(OUT); sys.exit()
p = subprocess.Popen(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-",
                      "-i", "/home/claude/phonk/trailer.wav", "-c:v", "libx264", "-preset", "veryfast", "-crf", "18", "-pix_fmt", "yuv420p",
                      "-c:a", "aac", "-b:a", "192k", "-shortest", "-movflags", "+faststart", OUT], stdin=subprocess.PIPE)
n = int(LEN * FPS)
for i in range(n):
    p.stdin.write(frame(i / FPS).tobytes())
    if i % 120 == 0: print(i, "/", n, flush=True)
p.stdin.close(); p.wait()
