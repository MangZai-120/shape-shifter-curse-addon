package net.jackcooper.shapeShifterCurseAddon.effect;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.AttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;

/** 霜降与潮汐减速各自拥有修饰符，刷新或移除一种不会改动另一种。 */
public final class MovementSlowEffect extends StatusEffect {
    private final EntityAttributeModifier base;
    private final double perLevel;
    private final int interval;
    private final ParticleEffect particle;
    private final int count;
    private final double speed;

    public static MovementSlowEffect frostFall() {
        var modifier = new EntityAttributeModifier(UUID.fromString("f2a3b4c5-d6e7-4890-bcde-f01234567891"),
                "Frost Fall Speed Debuff", -0.30, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
        return new MovementSlowEffect(0xADD8E6, modifier, 0, 5, ParticleTypes.SNOWFLAKE, 2, 0.02);
    }

    public static MovementSlowEffect tidalSlow() {
        var modifier = new EntityAttributeModifier(UUID.fromString("7c1a2b3c-4d5e-6f70-8192-a3b4c5d6e7f8"),
                "Tidal Slow", -0.15, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
        return new MovementSlowEffect(0x33CCFF, modifier, 0.10, 10, ParticleTypes.DRIPPING_WATER, 1, 0);
    }

    private MovementSlowEffect(int color, EntityAttributeModifier base, double perLevel, int interval,
                               ParticleEffect particle, int count, double speed) {
        super(StatusEffectCategory.HARMFUL, color);
        this.base = base;
        this.perLevel = perLevel;
        this.interval = interval;
        this.particle = particle;
        this.count = count;
        this.speed = speed;
    }

    @Override
    public void onApplied(LivingEntity entity, AttributeContainer attributes, int amplifier) {
        super.onApplied(entity, attributes, amplifier);
        var movement = entity.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (movement == null) return;
        movement.removeModifier(base.getId());
        var modifier = perLevel == 0 || amplifier == 0 ? base : new EntityAttributeModifier(
                base.getId(), base.getName(), base.getValue() - amplifier * perLevel, base.getOperation());
        movement.addTemporaryModifier(modifier);
    }

    @Override
    public void onRemoved(LivingEntity entity, AttributeContainer attributes, int amplifier) {
        super.onRemoved(entity, attributes, amplifier);
        var movement = entity.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (movement != null) movement.removeModifier(base.getId());
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration % interval == 0;
    }

    @Override
    public void applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity.getWorld() instanceof ServerWorld world) {
            ParticleUtils.spawnParticles(world, particle, entity.getX(), entity.getY() + entity.getHeight() / 2.0,
                    entity.getZ(), count, entity.getWidth() / 2.0, entity.getHeight() / 4.0,
                    entity.getWidth() / 2.0, speed);
        }
    }
}
