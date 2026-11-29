package dev.jessentials.mixin;

import dev.jessentials.ui.JScreen;
import dev.jessentials.visual.MenuDesign;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menue-Hintergruende und der Hauptmenue-Hintergrund (statt Panorama) im Jessi-Design. */
@Mixin(Screen.class)
public abstract class MenuBackgroundMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void jessentials$bg(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        try {
            Object self = this;
            if (self instanceof JScreen || self instanceof HandledScreen<?>) return;
            Screen s = (Screen) self;
            boolean inWorld = MinecraftClient.getInstance().world != null;
            if (self instanceof TitleScreen) {
                if (!MenuDesign.title()) return;
                MenuDesign.background(ctx, s.width, s.height, 255);
                ci.cancel();
                return;
            }
            if (!MenuDesign.backgrounds()) return;
            MenuDesign.background(ctx, s.width, s.height, inWorld ? 0x90 : 255);
            ci.cancel();
        } catch (Throwable ignored) {}
    }

    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void jessentials$panorama(DrawContext ctx, float delta, CallbackInfo ci) {
        try {
            Screen s = (Screen) (Object) this;
            if (s instanceof TitleScreen ? !MenuDesign.title() : !MenuDesign.backgrounds()) return;
            MenuDesign.background(ctx, s.width, s.height, 255);
            ci.cancel();
        } catch (Throwable ignored) {}
    }
}
