package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.function.Predicate;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabyTargets;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileUtil.class)
abstract class OrcafisBabyTargetMixin {
    @ModifyReturnValue(method = "raycast", at = @At("RETURN"))
    private static EntityHitResult ssca$pickPart(EntityHitResult original, Entity source, Vec3d start, Vec3d end,
                                                 Box search, Predicate<Entity> filter, double maxDistance) {
        return OrcafisBabyTargets.raycast(source, start, end, search, filter, maxDistance, original);
    }

    @ModifyReturnValue(method = "getEntityCollision(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;"
            + "Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Box;"
            + "Ljava/util/function/Predicate;F)Lnet/minecraft/util/hit/EntityHitResult;", at = @At("RETURN"))
    private static EntityHitResult ssca$hitPart(EntityHitResult original, World world, Entity source,
                                                Vec3d start, Vec3d end, Box search, Predicate<Entity> filter,
                                                float margin) {
        if (source == null || source.getWorld() != world) return original;
        return OrcafisBabyTargets.projectile(source, start, end, search, filter, margin, original);
    }
}
