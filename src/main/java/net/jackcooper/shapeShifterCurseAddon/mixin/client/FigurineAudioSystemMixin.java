package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Consumer;
import net.jackcooper.shapeShifterCurseAddon.client.FigurineRevealAudio;
import net.minecraft.client.sound.Channel;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.client.sound.Source;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(SoundSystem.class)
abstract class FigurineAudioSystemMixin implements FigurineRevealAudio.Mixer {
    @Shadow @Final private Channel channel;

    @Override public void ssca$refreshFigurineMix() {
        channel.execute(sources -> sources.forEach(source ->
                ((FigurineRevealAudio.Voice) source).ssca$refreshBackgroundVolume()));
    }

    // Set the exemption in the same audio-thread task that assigns the initial source volume.
    @ModifyArg(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sound/Channel$SourceManager;run(Ljava/util/function/Consumer;)V"))
    private Consumer<Source> ssca$markRevealSource(Consumer<Source> initialize,
                                                  @Local(argsOnly = true) SoundInstance sound) {
        if (!(sound instanceof FigurineRevealAudio.RevealSound)) return initialize;
        return source -> {
            ((FigurineRevealAudio.Voice) source).ssca$markRevealSound();
            initialize.accept(source);
        };
    }
}
