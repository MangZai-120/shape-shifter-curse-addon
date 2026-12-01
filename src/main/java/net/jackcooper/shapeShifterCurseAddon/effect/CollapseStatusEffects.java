package net.jackcooper.shapeShifterCurseAddon.effect;

import net.jackcooper.shapeShifterCurseAddon.spell.NeoMagic;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoMagic.CollapseEffect;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** 旧存档和数据包使用的三个崩解状态效果。 */
public final class CollapseStatusEffects {
    public static final StatusEffect DISORDER = new CollapseEffect(0xC79254, 0.15);
    public static final StatusEffect DISINTEGRATION = new CollapseEffect(0xA13C63, 0.35);
    public static final StatusEffect BREAKDOWN = new CollapseEffect(0x681C62, 0.35) {
        @Override
        public boolean canApplyUpdateEffect(int duration, int amplifier) {
            return duration % 20 == 0;
        }

        @Override
        public void applyUpdateEffect(LivingEntity entity, int amplifier) {
            entity.damage(entity.getDamageSources().magic(), 2 + amplifier);
        }
    };

    private CollapseStatusEffects() {}

    public static void register() {
        Registry.register(Registries.STATUS_EFFECT, NeoMagic.id("disorder"), DISORDER);
        Registry.register(Registries.STATUS_EFFECT, NeoMagic.id("disintegration"), DISINTEGRATION);
        Registry.register(Registries.STATUS_EFFECT, NeoMagic.id("breakdown"), BREAKDOWN);
    }

    public static class MovementPenalty extends StatusEffect {
        protected MovementPenalty(int color, double slow) {
            super(StatusEffectCategory.HARMFUL, color);
            addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, "2a36537d-c648-48b2-9bd1-6d420f2fdf7b",
                    -slow, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
        }
    }
}
