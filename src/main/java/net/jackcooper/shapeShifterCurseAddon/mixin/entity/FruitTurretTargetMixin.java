package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ActiveTargetGoal.class)
abstract class FruitTurretTargetMixin extends TrackTargetGoal {
    @Shadow @Final protected Class<?> targetClass;
    @Shadow protected LivingEntity targetEntity;

    protected FruitTurretTargetMixin(MobEntity mob, boolean checkVisibility) {
        super(mob, checkVisibility);
    }

    // Vanilla's getClosestPlayer has a PlayerEntity return type. Compare here before this goal starts.
    @Inject(method = "findClosestTarget", at = @At("RETURN"))
    private void ssca$compareTurret(CallbackInfo ci) {
        if (targetClass == PlayerEntity.class || targetClass == ServerPlayerEntity.class) {
            targetEntity = FruitGarden.nearestTarget(mob, targetEntity, getFollowRange());
        }
    }
}
