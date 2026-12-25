package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.jackcooper.shapeShifterCurseAddon.util.Knockback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnderDragonEntity.class)
abstract class OrcafisDragonKnockbackMixin {
    @WrapWithCondition(method = "launchLivingEntities", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"))
    private boolean ssca$allowDragonKnockback(Entity target, double x, double y, double z) {
        return !Knockback.immune(target);
    }
}
