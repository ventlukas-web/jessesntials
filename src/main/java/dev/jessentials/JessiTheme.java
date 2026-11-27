package dev.jessentials;

import java.util.List;

/** Themes fuer Jessentials. "jessi" ist der Standard. "custom" nutzt die eigenen Farben aus der Config. */
public record JessiTheme(String id, String name, int acc1, int acc2, int bg, int text, int muted) {

    public static final List<JessiTheme> ALL = List.of(
        new JessiTheme("jessi",   "Jessi",        0xFFFF6FB5, 0xFFFFB38A, 0x1A1016, 0xFFFFF0F6, 0xFFB89AA8),
        new JessiTheme("bubble",  "Bubblegum",    0xFFFF8FD8, 0xFF8FE3FF, 0x161222, 0xFFFFF2FB, 0xFFB0A3C2),
        new JessiTheme("sakura",  "Kirschblüte",  0xFFFF9EC4, 0xFFFFE1EC, 0x1C1418, 0xFFFFF4F8, 0xFFBFA3AF),
        new JessiTheme("sunset",  "Sunset",       0xFFFF6B6B, 0xFFFFB347, 0x141018, 0xFFFFF4E9, 0xFFA89C94),
        new JessiTheme("ocean",   "Ozean",        0xFF2EC4F1, 0xFF4AF2C8, 0x0D141A, 0xFFEAF8FF, 0xFF8FA8B5),
        new JessiTheme("forest",  "Wald",         0xFF6BCB77, 0xFFC9E265, 0x0F1610, 0xFFF1F7EC, 0xFF9AAA92),
        new JessiTheme("lava",    "Lava",         0xFFFF3D2E, 0xFFFFB000, 0x160C0A, 0xFFFFF1E8, 0xFFB09A90),
        new JessiTheme("mono",    "Mono",         0xFFFFFFFF, 0xFF9A9A9A, 0x111111, 0xFFF2F2F2, 0xFF9A9A9A)
    );

    public static JessiTheme byId(String id) {
        for (JessiTheme t : ALL) if (t.id.equals(id)) return t;
        return ALL.get(0);
    }

    /** Aktuelles Theme laut Config (inkl. "Eigenes"). */
    public static JessiTheme current() {
        JessiConfig c = JessiConfig.get();
        if ("custom".equals(c.theme)) {
            JessiTheme base = ALL.get(0);
            return new JessiTheme("custom", "Eigenes", parse(c.customAcc1, base.acc1), parse(c.customAcc2, base.acc2),
                base.bg, base.text, base.muted);
        }
        return byId(c.theme);
    }

    /** "#RRGGBB" -> 0xFFRRGGBB, sonst fallback. */
    public static int parse(String hex, int fallback) {
        try {
            String h = hex == null ? "" : hex.trim().replace("#", "");
            if (h.length() != 6) return fallback;
            return 0xFF000000 | Integer.parseInt(h, 16);
        } catch (Exception e) {
            return fallback;
        }
    }
}
