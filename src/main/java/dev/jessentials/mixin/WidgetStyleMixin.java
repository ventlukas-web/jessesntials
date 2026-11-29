package dev.jessentials.mixin;

import dev.jessentials.ui.JScreen;
import dev.jessentials.visual.MenuDesign;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.LockButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft-Buttons und -Slider im Jessi-Design (Icon-Buttons bleiben wie sie sind). */
@Mixin(ClickableWidget.class)
public abstract class WidgetStyleMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void jessentials$style(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        try {
            if (!MenuDesign.buttons()) return;
            if (MinecraftClient.getInstance().currentScreen instanceof JScreen) return; // eigene Screens zeichnen selbst
            Object self = this;
            ClickableWidget w = (ClickableWidget) self;
            boolean button = (self instanceof ButtonWidget && !(self instanceof TexturedButtonWidget) && !(self instanceof LockButtonWidget)
                && !w.getMessage().getString().isEmpty()) || self instanceof CyclingButtonWidget;
            if (button) { MenuDesign.button(ctx, w, mouseX, mouseY); ci.cancel(); return; }
            if (self instanceof SliderWidget) {
                double v = self instanceof SliderValueAccess acc ? acc.jessentials$value() : 0.5;
                MenuDesign.slider(ctx, w, v, mouseX, mouseY);
                ci.cancel();
            }
        } catch (Throwable ignored) {}
    }
}
