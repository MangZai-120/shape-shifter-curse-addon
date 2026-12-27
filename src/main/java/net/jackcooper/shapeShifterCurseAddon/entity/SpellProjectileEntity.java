package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.spell.FormSpellStyle;
import net.jackcooper.shapeShifterCurseAddon.util.SkillAim;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Shared straight flight. Each spell owns its hit rules, rotation, saved launch position and trail. */
abstract class SpellProjectileEntity extends ProjectileEntity {
    private int ticksAlive;
    private Vec3d predictionStart;

    SpellProjectileEntity(EntityType<? extends SpellProjectileEntity> type, World world) {
        super(type, world);
    }

    abstract double flightRange();

    /** Called immediately after ProjectileEntity.tick(), including the homing update. */
    final boolean advanceFlight(Vec3d startPos) {
        if (isRemoved()) return false;
        ticksAlive++;

        // 客户端构造时尚未收到生成坐标。用首次追踪位置约束本地外推，实际命中和移除由服务端决定。
        boolean client = getWorld().isClient;
        var flight = (FormSpellStyle.HomingProjectile) this;
        if (client && ticksAlive == 1 && !flight.ssca$hasRangeLimit()) predictionStart = getPos();
        Vec3d origin = client ? predictionStart : startPos;
        boolean lastStep = origin != null && (client || !flight.ssca$hasRangeLimit())
                && SkillAim.limitProjectileStep(this, origin, flightRange());
        Vec3d end = getPos().add(getVelocity());
        HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
        if (client) {
            setPosition(end);
            if (hit.getType() != HitResult.Type.MISS) onCollision(hit);
            return !isRemoved();
        }

        if (hit.getType() != HitResult.Type.MISS) {
            setPosition(SkillAim.projectileContact(this, hit));
            onCollision(hit);
            if (isRemoved()) return false;

            // 原版只返回第一个命中。穿透生物后仅复查余段的地形，不在同一刻追加实体命中。
            if (hit.getType() == HitResult.Type.ENTITY) {
                var wall = getWorld().raycast(new RaycastContext(getPos(), end,
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
                if (wall.getType() == HitResult.Type.BLOCK) {
                    setPosition(wall.getPos());
                    onCollision(wall);
                    return false;
                }
            }
        }

        setPosition(end);
        if (lastStep || ticksAlive > 100) {
            discard();
            return false;
        }
        return true;
    }
}
