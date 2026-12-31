package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.ability.CrownGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class CrownGuardStrafeMixin {
    @ModifyExpressionValue(method = "updateVelocity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;movementInputToVelocity(Lnet/minecraft/util/math/Vec3d;FF)Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d ssca$antlerSidestep(Vec3d motion) {
        return (Object) this instanceof PlayerEntity player ? CrownGuard.strafe(player, motion) : motion;
    }
}
