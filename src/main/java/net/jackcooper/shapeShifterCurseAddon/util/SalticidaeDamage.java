package net.jackcooper.shapeShifterCurseAddon.util;

import net.jackcooper.shapeShifterCurseAddon.entity.ThrownFangEntity;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** 两招保留攻击归属和原版受击窗口，附毒由毒牙弹体独立结算。 */
public final class SalticidaeDamage {
    private static final RegistryKey<DamageType> STOMP = RegistryKey.of(RegistryKeys.DAMAGE_TYPE,
            new Identifier("ssc_addon", FormSkillLoadout.STOMP_LEAP));
    private static final RegistryKey<DamageType> FANG = RegistryKey.of(RegistryKeys.DAMAGE_TYPE,
            new Identifier("ssc_addon", FormSkillLoadout.FANG_VOLLEY));

    private SalticidaeDamage() {}

    public static DamageSource stomp(ServerPlayerEntity owner, @Nullable Vec3d center) {
        var source = new DamageSource(owner.getWorld().getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(STOMP), owner);
        return center == null ? source : ImpactDamageSource.fromCenter(source, center);
    }

    public static DamageSource fang(ThrownFangEntity fang, ServerPlayerEntity owner) {
        return new DamageSource(owner.getWorld().getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(FANG), fang, owner);
    }
}
