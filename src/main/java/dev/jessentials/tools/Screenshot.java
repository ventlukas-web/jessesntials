package dev.jessentials.tools;

import dev.jessentials.core.Category;
import dev.jessentials.core.Chat;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Notify;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;

/** Screenshot-Tool: sauberes Bild ohne HUD (Taste F9) oder mit HUD. Offene Menues werden vorher geschlossen. */
public class Screenshot extends Feature {
    private static int wait = -1;
    private static boolean hudBefore;

    public Screenshot() {
        super("screenshot", "Screenshot-Tool", "F9: Screenshot ohne HUD · /shot · /shot hud", Category.TOOLS, true);
        action("Screenshot ohne HUD", () -> take(true));
        action("Screenshot mit HUD", () -> take(false));
        action("Ordner öffnen", () -> {
            try { net.minecraft.util.Util.getOperatingSystem().open(new java.io.File(MinecraftClient.getInstance().runDirectory, "screenshots")); }
            catch (Throwable t) { Chat.info("Ordner konnte nicht geöffnet werden."); }
        });
    }

    @Override public boolean hasToggle() { return false; }

    public static void take(boolean clean) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (wait >= 0 || mc.world == null) return;
        mc.execute(() -> {
            if (mc.currentScreen != null) mc.setScreen(null);
            hudBefore = mc.options.hudHidden;
            if (clean) mc.options.hudHidden = true;
            wait = 4;
        });
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (wait > 0) { wait--; return; }
        if (wait != 0) return;
        wait = -1;
        try {
            ScreenshotRecorder.saveScreenshot(mc.runDirectory, mc.getFramebuffer(), msg -> mc.execute(() -> {
                if (mc.inGameHud != null) mc.inGameHud.getChatHud().addMessage(msg);
            }));
            Notify.push("Screenshot", "Gespeichert im screenshots-Ordner");
        } catch (Throwable t) {
            Chat.info("Screenshot fehlgeschlagen: " + t.getClass().getSimpleName());
        }
        mc.options.hudHidden = hudBefore;
    }
}
