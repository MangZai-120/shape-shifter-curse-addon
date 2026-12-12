package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.mixin.client.FigurineAudioManagerAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;

public final class FigurineRevealAudio {
    private static volatile float gain = 1.0F;

    private FigurineRevealAudio() {}

    public interface Mixer {
        void ssca$refreshFigurineMix();
    }

    public interface Voice {
        void ssca$markRevealSound();
        void ssca$refreshBackgroundVolume();
    }

    static void setGain(float value) {
        float next = MathHelper.clamp(value, 0.0F, 1.0F);
        if (gain == next || next < 1 && Math.abs(gain - next) < .001f) return;
        gain = next;
        var manager = (FigurineAudioManagerAccessor) MinecraftClient.getInstance().getSoundManager();
        ((Mixer) manager.ssca$getSoundSystem()).ssca$refreshFigurineMix();
    }

    public static float backgroundGain() {
        return gain;
    }

    static void play(SoundEvent sound, float volume, float pitch) {
        MinecraftClient.getInstance().getSoundManager().play(new RevealSound(sound, volume, pitch));
    }

    /** Only the instances created for the reveal are exempt, even when the world uses the same sound. */
    public static final class RevealSound extends PositionedSoundInstance {
        private RevealSound(SoundEvent sound, float volume, float pitch) {
            super(sound.getId(), SoundCategory.PLAYERS, volume, pitch, SoundInstance.createRandom(),
                    false, 0, SoundInstance.AttenuationType.NONE, 0, 0, 0, true);
        }
    }
}
