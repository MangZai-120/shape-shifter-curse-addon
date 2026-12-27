package net.jackcooper.shapeShifterCurseAddon.util;

import java.util.function.Predicate;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class SkillAim {
    private SkillAim() {}

    /** 在弹体移动前调用。1.20.1 的实体命中结果只保留目标脚点，按原版 0.3 格扩边还原本段交点。 */
    public static Vec3d projectileContact(ProjectileEntity projectile, HitResult hit) {
        if (!(hit instanceof EntityHitResult entityHit)) return hit.getPos();
        Vec3d start = projectile.getPos();
        return projectileContact(start, start.add(projectile.getVelocity()), entityHit);
    }

    public static Vec3d projectileContact(Vec3d start, Vec3d end, EntityHitResult hit) {
        Box bounds = hit.getEntity().getBoundingBox().expand(0.3F);
        return bounds.raycast(start, end).orElse(start);
    }

    /** 碰撞扫掠前截短最后一步。风墙可能改变方向，沿本步射线求与原射程球面的交点。 */
    public static boolean limitProjectileStep(ProjectileEntity projectile, Vec3d origin, double range) {
        Vec3d step = projectile.getVelocity();
        double radiusSq = range * range;
        if (origin.squaredDistanceTo(projectile.getX() + step.x, projectile.getY() + step.y,
                projectile.getZ() + step.z) < radiusSq) return false;

        Vec3d offset = projectile.getPos().subtract(origin);
        double remainingSq = radiusSq - offset.lengthSquared();
        double speedSq = step.lengthSquared();
        if (remainingSq <= 0 || speedSq == 0) {
            projectile.setVelocity(Vec3d.ZERO);
        } else {
            double dot = offset.dotProduct(step);
            double fraction = (Math.sqrt(dot * dot + speedSq * remainingSq) - dot) / speedSq;
            projectile.setVelocity(step.multiply(Math.min(1.0, fraction)));
        }
        return true;
    }

    /** 使用本次按键的朝向，先截断到墙面，再取射线上的第一个合格目标。 */
    public static HitResult raycast(PlayerEntity player, double range, Predicate<LivingEntity> candidate) {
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
