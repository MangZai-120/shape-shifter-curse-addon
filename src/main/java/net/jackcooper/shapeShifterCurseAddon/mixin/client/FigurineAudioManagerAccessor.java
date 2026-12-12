package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundManager.class)
public interface FigurineAudioManagerAccessor {
    @Accessor("soundSystem")
    SoundSystem ssca$getSoundSystem();
}
