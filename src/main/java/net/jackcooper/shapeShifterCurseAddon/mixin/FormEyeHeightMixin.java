package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.forms.FormEyeHeights;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs before Pehkui's LivingEntity#getEyeHeight multiplier, on both logical sides. */
@Mixin(PlayerEntity.class)
public abstract class FormEyeHeightMixin {
    @Unique private boolean ssca$eyeProfileReady;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ssca$eyeProfileReady(CallbackInfo ci) { ssca$eyeProfileReady = true; }

    @ModifyReturnValue(method = "getActiveEyeHeight", at = @At("RETURN"))
    private float ssca$alignFormEyes(float original, EntityPose pose, EntityDimensions dimensions) {
        // Entity's constructor computes eye height before effects and components exist.
        return ssca$eyeProfileReady ? FormEyeHeights.correct((PlayerEntity)(Object)this, pose, original) : original;
    }
}
