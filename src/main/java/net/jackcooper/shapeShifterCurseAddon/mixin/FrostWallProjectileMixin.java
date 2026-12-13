package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostWallPillarEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileUtil.class)
abstract class FrostWallProjectileMixin {
    // In 1.20.1 the three Entity locals are the source, nearest hit and candidate.
    // A shot fired against a pillar starts inside the usual 0.3-block aim margin,
    // so the expanded box has no entry intersection. Keep the vanilla nearest-hit loop.
    @WrapOperation(method = "getEntityCollision(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;"
            + "Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Box;"
            + "Ljava/util/function/Predicate;F)Lnet/minecraft/util/hit/EntityHitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/Box;raycast("
                    + "Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;)Ljava/util/Optional;"))
    private static Optional<Vec3d> ssca$traceIce(Box bounds, Vec3d start, Vec3d end,
                                                Operation<Optional<Vec3d>> original,
                                                @Local(argsOnly = true) Entity source,
                                                @Local(ordinal = 2) Entity candidate) {
        if (candidate instanceof FrostWallPillarEntity && source instanceof ProjectileEntity) {
            bounds = candidate.getBoundingBox();
            if (bounds.contains(start.lerp(end, 1.0e-7))) return Optional.of(start);
        }
        return original.call(bounds, start, end);
    }
}
