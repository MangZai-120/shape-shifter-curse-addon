package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.forms.FormEyeHeights;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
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

    // Change only the base standing pose, before Pehkui applies external modifiers.
    @ModifyExpressionValue(method = "getDimensions", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;getOrDefault(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object ssca$raisedNeck(Object dimensions, EntityPose pose) {
        if (!ssca$eyeProfileReady) return dimensions;
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (OrcafisIncubation.active(player)) return OrcafisIncubation.KEY.get(player).dimensions();
        if (pose != EntityPose.STANDING) return dimensions;
        return OrcafisBabyForm.is(player) && !player.hasStatusEffect(SscAddon.MIST_FORM)
                ? OrcafisBabyForm.STANDING : dimensions;
    }

    @ModifyReturnValue(method = "getActiveEyeHeight", at = @At("RETURN"))
    private float ssca$alignFormEyes(float original, EntityPose pose, EntityDimensions dimensions) {
        // Entity's constructor computes eye height before effects and components exist.
        if (!ssca$eyeProfileReady) return original;
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (OrcafisIncubation.active(player)) return OrcafisIncubation.KEY.get(player).dimensions().height * .64f;
        return FormEyeHeights.correct(player, pose, original);
    }
}
