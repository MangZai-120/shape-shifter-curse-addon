package net.jackcooper.shapeShifterCurseAddon.util;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.util.math.Vec3d;

/** 保留法术的爆心或最后一段飞行方向，不改变原有的伤害类型、来源实体和攻击归属。 */
public final class ImpactDamageSource extends DamageSource {
    private final Vec3d vector;
    private final boolean flight;
    private final Object pulse;

    public Vec3d center() { return flight ? null : vector; }
    public Object pulse() { return pulse; }


    private ImpactDamageSource(DamageSource source, Vec3d vector, boolean flight, Object pulse) {
        super(source.getTypeRegistryEntry(), source.getSource(), source.getAttacker());
        this.vector = vector;
        this.flight = flight;
        this.pulse = pulse == null ? this : pulse;
    }

    public static DamageSource fromCenter(DamageSource source, Vec3d center) {
        return new ImpactDamageSource(source, center, false, null);
    }

    /** 按目标创建伤害来源时，显式保留同一次范围结算的标识。 */
    public static DamageSource fromCenter(DamageSource source, Vec3d center, Object pulse) {
        return new ImpactDamageSource(source, center, false, pulse);
    }

    public static DamageSource fromFlight(DamageSource source, Vec3d velocity) {
        return new ImpactDamageSource(source, velocity, true, null);
    }

    public static Vec3d incoming(LivingEntity victim, DamageSource source) {
        if (source instanceof ImpactDamageSource impact) {
            return impact.flight ? impact.vector : victim.getPos().subtract(impact.vector);
        }
        if (source.getSource() instanceof ProjectileEntity projectile && !source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            return projectile.getVelocity();
        }
        Vec3d origin = source.getPosition();
        return origin == null ? Vec3d.ZERO : victim.getPos().subtract(origin);
    }
}
