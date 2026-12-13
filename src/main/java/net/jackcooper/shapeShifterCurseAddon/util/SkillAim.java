package net.jackcooper.shapeShifterCurseAddon.util;

import java.util.function.Predicate;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class SkillAim {
    private SkillAim() {}

    /** 使用本次按键的朝向，先截断到墙面，再取射线上的第一个合格目标。 */
    public static HitResult raycast(ServerPlayerEntity player, double range, Predicate<LivingEntity> candidate) {
        Vec3d eye = player.getEyePos();
        Vec3d end = eye.add(player.getRotationVector().multiply(range));
        var wall = player.getWorld().raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getPos();
        var hit = ProjectileUtil.raycast(player, eye, end, new Box(eye, end).expand(1),
                entity -> entity instanceof LivingEntity living && candidate.test(living),
                eye.squaredDistanceTo(end));
        return hit != null ? hit : wall;
    }
}
