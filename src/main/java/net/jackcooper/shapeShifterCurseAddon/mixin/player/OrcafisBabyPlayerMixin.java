package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabyCombat;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
abstract class OrcafisBabyPlayerMixin extends LivingEntity {
    protected OrcafisBabyPlayerMixin(EntityType<? extends LivingEntity> type, World world) {
        super(type, world);
    }

    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3d ssca$surf(Vec3d input) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        return player.isLogicalSideForUpdatingMovement() ? OrcafisBabySkills.travel(player, input, jumping) : input;
    }

    // Check after difficulty scaling, before the hurt timer, armor wear and on-hit effects.
    @WrapOperation(method = "damage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
    private boolean ssca$waveGuard(PlayerEntity player, DamageSource source, float amount, Operation<Boolean> hit) {
        float remaining = OrcafisBabyCombat.waveGuard(player, source, amount);
        return remaining > 0 && hit.call(player, source, remaining);
    }

    // Vanilla must first resolve the fall and any death or revival it caused.
    @Inject(method = "handleFallDamage", at = @At("RETURN"))
    private void ssca$crashDown(float distance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (distance >= 5 && (Object)this instanceof ServerPlayerEntity player && OrcafisBabyForm.is(player)) {
            OrcafisBabyCombat.land(player, distance);
        }
    }
}
