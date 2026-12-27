package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DomainRenderer;
import net.minecraft.client.sound.Channel;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.sound.SoundCategory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundSystem.class)
abstract class SoundPlaybackMixin {
    @Shadow @Final private Map<SoundInstance, Channel.SourceManager> sources;

    // Two different calves can trigger the song within earshot of the same listener.
    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
    private void ssca$filterSound(SoundInstance sound, CallbackInfo ci) {
        if (OrcafisBabySkills.LAND_RAM.getId().equals(sound.getId())) {
            for (var entry : sources.entrySet()) {
                if (sound.getId().equals(entry.getKey().getId()) && !entry.getValue().isStopped()) {
                    ci.cancel();
                    return;
                }
            }
        }

        // 领域仅隔绝有世界坐标的声音，保留音乐、天气、环境声和相对音效。
        if (sound.isRelative()) return;
        SoundCategory category = sound.getCategory();
        if (category == SoundCategory.MUSIC || category == SoundCategory.WEATHER
                || category == SoundCategory.AMBIENT) return;
        if (DomainRenderer.blocksSoundForListener(sound.getX(), sound.getY(), sound.getZ())) ci.cancel();
    }
}
