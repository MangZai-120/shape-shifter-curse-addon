package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class GrudgeMovementMixin {
    @Inject(method="move",at=@At("HEAD"),cancellable=true)
    private void ssca$holdPosition(MovementType type,Vec3d motion,CallbackInfo ci) {
        if ((Object)this instanceof LivingEntity e && GrudgeVines.bound(e)) {
            e.setVelocity(Vec3d.ZERO);
            e.fallDistance=0;
            ci.cancel();
        }
    }
}
