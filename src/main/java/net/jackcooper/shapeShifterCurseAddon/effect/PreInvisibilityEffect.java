package net.jackcooper.shapeShifterCurseAddon.effect;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import io.github.apace100.apoli.component.PowerHolderComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.power.TrueInvisibilityAbilityPower;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;

public class PreInvisibilityEffect extends StatusEffect {
	public PreInvisibilityEffect() {
		super(StatusEffectCategory.BENEFICIAL, 0x101010); // Dark color
		this.addAttributeModifier(
				EntityAttributes.GENERIC_MOVEMENT_SPEED,
				"12db6328-9844-4e20-9118-202758169972",
				-0.5,
				EntityAttributeModifier.Operation.MULTIPLY_TOTAL
		);
	}

	@Override
	public boolean canApplyUpdateEffect(int duration, int amplifier) {
		return duration == 1;
	}

	@Override
	public void applyUpdateEffect(LivingEntity entity, int amplifier) {
		if (!entity.getWorld().isClient()) {
			// 未放出就被净化/死亡属于施放失败，不能先转成 ACTIVE。
			if (entity.isDead() || entity.hasStatusEffect(SscAddon.PURIFIED)) return;
			ServerWorld serverWorld = (ServerWorld) entity.getWorld();

			// 1. Spawn Black Particles
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.SQUID_INK,
					entity.getX(), entity.getY() + entity.getHeight() / 2.0, entity.getZ(),
					20, 0.5, 0.5, 0.5, 0.1);

			// 2. Play Extinguish Sound
			AddonSoundRange.play(serverWorld, null, entity.getX(), entity.getY(), entity.getZ(),
					SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0f, 1.0f);

			// 3. Find Power to get duration
			int duration = 100; // Default 5s
			List<TrueInvisibilityAbilityPower> powers = PowerHolderComponent.getPowers(entity, TrueInvisibilityAbilityPower.class);
			if (!powers.isEmpty()) {
				duration = powers.get(0).getEffectDuration();
			}

			// 4. Apply True Invisibility
			entity.addStatusEffect(new StatusEffectInstance(SscAddon.TRUE_INVISIBILITY, duration, 0, false, false, true));
			// 同步叠加原版隐身，确保服务器把“不可见”状态同步给其他客户端。
			entity.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.INVISIBILITY, duration, 0, false, false, false)));
			if (entity.hasStatusEffect(SscAddon.TRUE_INVISIBILITY)) {
				for (TrueInvisibilityAbilityPower power : powers) power.onInvisibilityReleased();
			}

			// 5. Notify Player
			// 通知逻辑已移除，保留注释占位
		}
	}
}
