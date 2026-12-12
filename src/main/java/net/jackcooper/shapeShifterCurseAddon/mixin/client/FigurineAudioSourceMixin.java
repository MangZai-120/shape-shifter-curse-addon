package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.FigurineRevealAudio;
import net.minecraft.client.sound.Source;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Source.class)
abstract class FigurineAudioSourceMixin implements FigurineRevealAudio.Voice {
    @Shadow public abstract void setVolume(float volume);
    @Unique private float ssca$baseVolume = 1.0F;
    @Unique private boolean ssca$revealSound;

    @Override public void ssca$markRevealSound() {
        ssca$revealSound = true;
    }

    // Preserve the latest volume from the engine, including category sliders and ticking sounds.
    @ModifyVariable(method = "setVolume", at = @At("HEAD"), argsOnly = true)
    private float ssca$mixVolume(float volume) {
        ssca$baseVolume = volume;
        return ssca$revealSound ? volume : volume * FigurineRevealAudio.backgroundGain();
    }

    @Override public void ssca$refreshBackgroundVolume() {
        if (!ssca$revealSound) setVolume(ssca$baseVolume);
    }
}
