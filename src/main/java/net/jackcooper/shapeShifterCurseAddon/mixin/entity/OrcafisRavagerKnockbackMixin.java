package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.jackcooper.shapeShifterCurseAddon.util.Knockback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.RavagerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RavagerEntity.class)
abstract class OrcafisRavagerKnockbackMixin {
    @WrapWithCondition(method = "knockBack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"))
    private boolean ssca$allowRavagerKnockback(Entity target, double x, double y, double z) {
        return !Knockback.immune(target);
    }
}
