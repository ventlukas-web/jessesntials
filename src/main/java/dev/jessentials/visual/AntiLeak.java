package dev.jessentials.visual;

import dev.jessentials.Gfx;
import dev.jessentials.core.Category;
import dev.jessentials.core.Chat;
import dev.jessentials.core.Feature;
import dev.jessentials.core.Notify;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Anti-Leak fuer den Stream: zeigt Bloecke als Netherite-Block (eingebautes Resource-Pack, Zuschauer sehen keine Erze/Basen)
 * und blockiert eigene Nachrichten mit deinen Koordinaten, einer IP oder gesperrten Woertern.
 */
public class AntiLeak extends Feature {
    private static final String PACK = "anti_leak";
    private static final Pattern IP = Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b");
    private static final Pattern NUM = Pattern.compile("-?\\d{2,7}");

    public AntiLeak() {
        super("antileak", "Anti-Leak", "Blöcke als Netherite + Chat-Schutz für Koordinaten/IP.", Category.VISUALS, false);
        bool("blocks", "Blöcke als Netherite", true);
        bool("chat", "Chat-Schutz", true);
        text("words", "Gesperrte Wörter (Komma)", "");
    }

    @Override
    public void init() {
        FabricLoader.getInstance().getModContainer("jessentials").ifPresent(c ->
            ResourceManagerHelper.registerBuiltinResourcePack(Identifier.of("jessentials", PACK), c,
                Text.literal("Jessentials – Anti-Leak"), ResourcePackActivationType.NORMAL));
        ClientSendMessageEvents.ALLOW_CHAT.register(this::allow);
        ClientSendMessageEvents.ALLOW_COMMAND.register(cmd -> allow("/" + cmd));
    }

    @Override public void onEnable() { pack(b("blocks", true)); }

    @Override public void onDisable() { pack(false); }

    @Override
    public void changed() { pack(isOn() && b("blocks", true)); }

    private static String packId(ResourcePackManager pm) {
        for (ResourcePackProfile p : pm.getProfiles()) if (p.getId().contains(PACK) && p.getId().contains("jessentials")) return p.getId();
        return null;
    }

    private static void pack(boolean on) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            ResourcePackManager pm = mc.getResourcePackManager();
            String id = packId(pm);
            if (id == null) return;
            boolean is = pm.getEnabledIds().contains(id);
            if (is == on) return;
            List<String> en = new ArrayList<>(pm.getEnabledIds());
            if (on) en.add(id); else en.remove(id);
            pm.setEnabledProfiles(en);
            mc.options.refreshResourcePacks(pm);
        });
    }

    /** Grund, warum die Nachricht gesperrt wird, sonst null. */
    public String reason(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        String low = text.toLowerCase();
        for (String w : s("words", "").split(",")) {
            w = w.trim().toLowerCase();
            if (w.length() >= 2 && low.contains(w)) return "gesperrtes Wort \"" + w + "\"";
        }
        if (IP.matcher(text).find()) return "IP-Adresse";
        if (mc.player != null) {
            double px = mc.player.getX(), pz = mc.player.getZ();
            List<Integer> nums = new ArrayList<>();
            Matcher m = NUM.matcher(text);
            while (m.find()) { try { nums.add(Integer.parseInt(m.group())); } catch (Exception ignored) {} }
            for (int a : nums) {
                if (Math.abs(a) >= 50 && (Math.abs(a - px) <= 5 || Math.abs(a - pz) <= 5)) return "deine Koordinaten";
            }
        }
        return null;
    }

    private boolean allow(String text) {
        if (!isOn() || !b("chat", true)) return true;
        String why = reason(text);
        if (why == null) return true;
        Notify.push("Anti-Leak", "Blockiert: " + why, Gfx.BAD);
        Chat.info("Anti-Leak hat deine Nachricht blockiert (" + why + ").");
        return false;
    }
}
