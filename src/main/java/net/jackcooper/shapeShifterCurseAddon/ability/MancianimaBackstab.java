package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.additional_power.ActionOnCombatHitPower;

/** 落日只看伤害到达时的水平方向，归属仍由原伤害源决定。 */
public record MancianimaBackstab(ServerPlayerEntity caster, float healthBefore, boolean behind) {
    public static MancianimaBackstab capture(LivingEntity victim, DamageSource source) {
        if (!(source.getAttacker() instanceof ServerPlayerEntity caster)
                || !MancianimaSunset.isMarkedBy(victim, caster)) return null;
        return new MancianimaBackstab(caster, ActionOnCombatHitPower.health(victim), isBehind(victim, source));
    }

    private static boolean isBehind(LivingEntity victim, DamageSource source) {
        Vec3d incoming = ImpactDamageSource.incoming(victim, source);
        // 从正后方飞入的攻击与目标水平朝向相同。点积阈值为 cos(60°)。
        double length = incoming.horizontalLength();
        if (length < 1.0e-7) return false;
        double yaw = Math.toRadians(victim.getYaw());
        // 含两条边界，容许角度转弧度与三角函数的舍入误差。
        return incoming.z * Math.cos(yaw) - incoming.x * Math.sin(yaw) >= (0.5 - 1.0e-12) * length;
    }

    public float finish(LivingEntity victim) {
        float lost = healthBefore - ActionOnCombatHitPower.health(victim);
        if (lost <= 0 || !MancianimaSunset.isMarkedBy(victim, caster)) return 0;
        if (!behind && victim instanceof PlayerEntity) return 0;
        MancianimaSunset.clear(victim);
        return behind ? lost * 2 : 0;
    }
}
