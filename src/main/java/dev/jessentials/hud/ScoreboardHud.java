package dev.jessentials.hud;

import dev.jessentials.Gfx;
import dev.jessentials.core.HudFeature;
import dev.jessentials.core.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ersetzt das Server-Scoreboard durch eine Jessi-Karte (verschiebbar, mit/ohne rote Zahlen). */
public class ScoreboardHud extends HudFeature {
    private Text title;
    private final List<Text> names = new ArrayList<>();
    private final List<String> nums = new ArrayList<>();

    public ScoreboardHud() {
        super("scoreboard", "Eigenes Scoreboard", "Server-Scoreboard im Jessi-Design, frei verschiebbar.", false, 0.82f, 0.35f);
        bool("numbers", "Zahlen zeigen", false);
        bool("titleGradient", "Titel im Verlauf", true);
    }

    @Override public boolean ownPass() { return true; }

    private boolean collect(MinecraftClient mc, boolean preview) {
        names.clear(); nums.clear(); title = null;
        if (mc.world != null) {
            var sb = mc.world.getScoreboard();
            ScoreboardObjective obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
            if (obj != null) {
                title = obj.getDisplayName();
                List<ScoreboardEntry> es = new ArrayList<>();
                for (ScoreboardEntry e : sb.getScoreboardEntries(obj)) if (!e.hidden()) es.add(e);
                es.sort(Comparator.comparingInt(ScoreboardEntry::value).reversed().thenComparing(ScoreboardEntry::owner));
                for (int i = 0; i < Math.min(15, es.size()); i++) {
                    ScoreboardEntry e = es.get(i);
                    names.add(Team.decorateName(sb.getScoreHolderTeam(e.owner()), e.name()));
                    nums.add(String.valueOf(e.value()));
                }
                return true;
            }
        }
        if (!preview) return false;
        title = Text.literal("HugoSMP");
        for (int i = 1; i <= 4; i++) { names.add(Text.literal("Beispiel-Zeile " + i)); nums.add(String.valueOf(i * 10)); }
        return true;
    }

    @Override
    protected int[] size(MinecraftClient mc, TextRenderer tr, boolean preview) {
        if (!collect(mc, preview)) return null;
        boolean nb = b("numbers", false);
        int w = tr.getWidth(title);
        for (int i = 0; i < names.size(); i++) w = Math.max(w, tr.getWidth(names.get(i)) + (nb ? 10 + tr.getWidth(nums.get(i)) : 0));
        return new int[]{w + 16, 18 + names.size() * 10 + 5};
    }

    @Override
    protected void paint(DrawContext ctx, MinecraftClient mc, TextRenderer tr, int w, int h, boolean preview) {
        String ts = title.getString();
        if (b("titleGradient", true)) Ui.gradient(ctx, tr, ts, (w - tr.getWidth(ts)) / 2, 5);
        else ctx.drawTextWithShadow(tr, title, (w - tr.getWidth(title)) / 2, 5, Gfx.TEXT);
        Gfx.hgrad(ctx, 6, 15, w - 4, 16, Gfx.alpha(Gfx.ACC1, 0xB0), Gfx.alpha(Gfx.ACC2, 0x20));
        int y = 19;
        boolean nb = b("numbers", false);
        for (int i = 0; i < names.size(); i++) {
            ctx.drawTextWithShadow(tr, names.get(i), 8, y, Gfx.TEXT);
            if (nb) ctx.drawTextWithShadow(tr, nums.get(i), w - 5 - tr.getWidth(nums.get(i)), y, Gfx.ACC2);
            y += 10;
        }
    }
}
