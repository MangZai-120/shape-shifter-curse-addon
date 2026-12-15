package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.client.FrozenAnimationDrivers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationProcessor;
import software.bernie.geckolib.core.animation.AnimationState;

@Mixin(value = AnimationProcessor.class, remap = false)
public abstract class FrozenGeoTimelineMixin {
    @ModifyVariable(method = "tickAnimation", at = @At("HEAD"), argsOnly = true)
    private double ssca$resumePlayhead(double time, @Local(argsOnly = true) AnimatableManager<?> manager,
                                      @Local(argsOnly = true) AnimationState<?> state) {
        double playhead = FrozenAnimationDrivers.geoTime(manager, time);
        state.animationTick = playhead;
        return playhead;
    }
}
