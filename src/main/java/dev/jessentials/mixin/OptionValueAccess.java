package dev.jessentials.mixin;

import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Direkter Zugriff auf den Wert einer Option (Helligkeit ueber 100 % fuer Fullbright). */
@Mixin(SimpleOption.class)
public interface OptionValueAccess {
    @Accessor("value")
    void jessentials$forceValue(Object value);
}
