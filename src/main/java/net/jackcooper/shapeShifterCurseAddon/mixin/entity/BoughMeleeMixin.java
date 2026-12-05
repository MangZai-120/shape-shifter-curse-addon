package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

@Mixin(PlayerEntity.class)
abstract class BoughMeleeMixin {
    @Inject(method = "getAttackCooldownProgressPerTick", at = @At("HEAD"), cancellable = true)
    private void ssca$boughCharge(CallbackInfoReturnable<Float> cir) {
        if (BoughStance.hasTailAttack((PlayerEntity) (Object) this)) cir.setReturnValue((float) BoughStance.CHARGE_TICKS);
    }

    @Inject(method = "getAttackCooldownProgressPerTick", at = @At("RETURN"), cancellable = true)
    private void ssca$weaponRecovery(CallbackInfoReturnable<Float> cir) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (BoughWeapons.penalized(player, player.getMainHandStack())) cir.setReturnValue(cir.getReturnValue() * 1.2f);
    }

    @Inject(method = "getAttackCooldownProgress", at = @At("HEAD"), cancellable = true)
    private void ssca$refreshedThrust(float baseTime, CallbackInfoReturnable<Float> cir) {
        if (BoughStance.thrustReady((PlayerEntity)(Object)this)) cir.setReturnValue(1f);
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;getAttackCooldownProgress(F)F"))
    private float ssca$tailSwordCharge(float ordinaryCharge) {
        return BoughStance.swordContactCharge((PlayerEntity)(Object)this, ordinaryCharge);
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;getNonSpectatingEntities(Ljava/lang/Class;Lnet/minecraft/util/math/Box;)Ljava/util/List;"))
    private List<LivingEntity> ssca$tailSwordSweep(List<LivingEntity> nearby) {
        return BoughStance.swordSweepTargets((PlayerEntity)(Object)this, nearby);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void ssca$windUpTail(Entity target, CallbackInfo ci, @Share("tailDamage") LocalFloatRef damage) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (!BoughStance.hasTailAttack(player)
                || !(target instanceof LivingEntity) && player.getMainHandStack().isEmpty()) return;
        damage.set(BoughStance.impactDamage(player, target));
        if (damage.get() > 0) return;
        if (player instanceof ServerPlayerEntity serverPlayer) BoughStance.beginAttack(serverPlayer, target.getId());
        ci.cancel();
    }

    @WrapWithCondition(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;resetLastAttackedTicks()V"))
    private boolean ssca$keepWindUpCooldown(PlayerEntity player, @Share("tailDamage") LocalFloatRef damage) {
        return damage.get() == 0;
    }

    @WrapWithCondition(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;playSound(Lnet/minecraft/entity/player/PlayerEntity;DDDLnet/minecraft/sound/SoundEvent;Lnet/minecraft/sound/SoundCategory;FF)V"))
    private boolean ssca$vanillaAttackSound(World world, PlayerEntity except, double x, double y, double z,
                                            SoundEvent sound, SoundCategory category, float volume, float pitch) {
        return !BoughStance.hasTailAttack((PlayerEntity) (Object) this);
    }

    @ModifyArg(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"), index = 1)
    private float ssca$physicalDamage(float original, @Share("tailDamage") LocalFloatRef damage) {
        if (damage.get() <= 0) return ssca$weaponHit(original);
        PlayerEntity player = (PlayerEntity)(Object)this;
        return player.getMainHandStack().isEmpty() ? damage.get() : original + damage.get();
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
    private boolean ssca$confirmContact(boolean landed, Entity target, @Share("tailDamage") LocalFloatRef damage) {
        if (landed && damage.get() > 0 && (Object)this instanceof ServerPlayerEntity player)
            BoughStance.confirmImpact(player, target);
        return landed;
    }

    @ModifyArg(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"), index = 1)
    private float ssca$sweepingDamage(float original) { return ssca$weaponHit(original); }

    @Unique
    private float ssca$weaponHit(float original) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        return original * BoughWeapons.handling(player, player.getMainHandStack()).damageFactor;
    }
}
