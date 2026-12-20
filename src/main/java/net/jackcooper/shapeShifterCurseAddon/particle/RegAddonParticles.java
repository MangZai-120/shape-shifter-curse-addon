package net.jackcooper.shapeShifterCurseAddon.particle;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Central registration for SSCA particle types. */
public final class RegAddonParticles {
    private static final String NAMESPACE = "ssc_addon";
    private RegAddonParticles() {}

    public static final DefaultParticleType INWARD_ICE_PARTICLE = FabricParticleTypes.simple(true);
    public static final DefaultParticleType JUDGE_WOLF = FabricParticleTypes.simple();
    public static final DefaultParticleType NOVA_PAW = FabricParticleTypes.simple();
    public static final DefaultParticleType STOMP_BOUNCE = FabricParticleTypes.simple();
    public static final DefaultParticleType STOMP_STRIKE = FabricParticleTypes.simple();
    public static final DefaultParticleType STOMP_SLAM = FabricParticleTypes.simple();
    public static final DefaultParticleType DEW_PULSE = FabricParticleTypes.simple();
    public static final DefaultParticleType WIND_RIBBON = FabricParticleTypes.simple();
    public static final DefaultParticleType FAMILIAR_SPIRIT_MOTE = FabricParticleTypes.simple();
    public static final DefaultParticleType THRUST_BLADE = FabricParticleTypes.simple(true);
    public static final DefaultParticleType SWEEP_BLADE = FabricParticleTypes.simple(true);

    public static void register() {
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "inward_ice"), INWARD_ICE_PARTICLE);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "judge_wolf"), JUDGE_WOLF);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "nova_paw"), NOVA_PAW);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "stomp_bounce"), STOMP_BOUNCE);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "stomp_strike"), STOMP_STRIKE);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "stomp_slam"), STOMP_SLAM);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "dew_pulse"), DEW_PULSE);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "wind_ribbon"), WIND_RIBBON);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "familiar_spirit_mote"), FAMILIAR_SPIRIT_MOTE);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "bough_thrust"), THRUST_BLADE);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier(NAMESPACE, "bough_sweep"), SWEEP_BLADE);
    }
}
