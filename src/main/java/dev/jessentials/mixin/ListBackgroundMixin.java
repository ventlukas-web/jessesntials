package dev.jessentials.mixin;

import dev.jessentials.Gfx;
import dev.jessentials.visual.MenuDesign;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Listen (Welten, Server, Optionen): dunkle Jessi-Flaeche statt Erde/Trennlinien. */
@Mixin(EntryListWidget.class)
public abstract class ListBackgroundMixin {
    @Inject(method = "drawMenuListBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void jessentials$list(DrawContext ctx, CallbackInfo ci) {
        try {
            if (!MenuDesign.backgrounds()) return;
            EntryListWidget<?> w = (EntryListWidget<?>) (Object) this;
            Gfx.apply();
            Gfx.box(ctx, w.getX(), w.getY(), w.getWidth(), w.getHeight(), Gfx.alpha(0xFF000000 | Gfx.BG, 0x70), Gfx.LINE);
            ci.cancel();
        } catch (Throwable ignored) {}
    }

    @Inject(method = "drawHeaderAndFooterSeparators", at = @At("HEAD"), cancellable = true, require = 0)
    private void jessentials$seps(DrawContext ctx, CallbackInfo ci) {
        if (MenuDesign.backgrounds()) ci.cancel();
    }
}
