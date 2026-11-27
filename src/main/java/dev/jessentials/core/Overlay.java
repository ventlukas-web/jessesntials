package dev.jessentials.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Feature, das ueber das ganze Bild zeichnet (kein verschiebbares HUD), z. B. Low-HP-Warnung. */
public interface Overlay {
    void overlay(DrawContext ctx, MinecraftClient mc);
}
