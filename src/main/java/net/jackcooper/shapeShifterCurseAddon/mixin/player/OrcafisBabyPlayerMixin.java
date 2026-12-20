package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabyCombat;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
abstract class OrcafisBabyPlayerMixin {
    // Pehkui may return early at RETURN. Change the requested base pose before it scales the box.
    @ModifyExpressionValue(method = "getDimensions", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;getOrDefault(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object ssca$lowerNeck(Object dimensions, EntityPose pose) {
        if (pose != EntityPose.CROUCHING || !(dimensions instanceof EntityDimensions crouch)) return dimensions;
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (player.hasStatusEffect(SscAddon.MIST_FORM)) return dimensions;
        return OrcafisBabyForm.crouchingDimensions(player, crouch);
    }

    @Inject(method = "travel", at = @At("HEAD"))
    private void ssca$surf(Vec3d input, CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (player.isLogicalSideForUpdatingMovement()) {
            OrcafisBabySkills.travel(player, input);
        }
    }

    // Vanilla must first resolve the fall and any death or revival it caused.
    @Inject(method = "handleFallDamage", at = @At("RETURN"))
    private void ssca$crashDown(float distance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (distance >= 5 && (Object)this instanceof ServerPlayerEntity player && OrcafisBabyForm.is(player)) {
            OrcafisBabyCombat.land(player, distance);
        }
    }
}
