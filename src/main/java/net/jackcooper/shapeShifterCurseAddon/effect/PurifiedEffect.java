package net.jackcooper.shapeShifterCurseAddon.effect;

import net.minecraft.entity.LivingEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SoulLanternEntity;
import net.minecraft.entity.attribute.AttributeContainer;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.ability.InfectionSporeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPGroupHeal;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexChargeManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellChannelManager;

import java.util.ArrayList;
import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.spell.WrathMark;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;

/**
 * 净化标记效果 - SP悦灵净化技能施加的短暂标记
 * 用于通知Java端技能（如冰霜风暴蓄力、闪现攻击）被打断
 * 效果本身无任何属性修改，仅作为信号使用
 * 持续时间极短（1秒），仅用于在下一个tick被Java代码检测到
 */
public class PurifiedEffect extends StatusEffect {

	public PurifiedEffect() {
		super(StatusEffectCategory.NEUTRAL, 0x99DDFF); // Light blue color
	}

	@Override
	public void onApplied(LivingEntity entity, AttributeContainer attributes, int amplifier) {
		super.onApplied(entity, attributes, amplifier);
        if (entity instanceof SoulLanternEntity && !entity.getWorld().isClient) {
            entity.discard();
            return;
        }
		WrathMark.purify(entity);
		// Interrupt immediately, before a last-tick release or its cooldown can win the tick order.
		interruptCasting(entity);
	}

	private static void interruptCasting(LivingEntity entity) {
		if (entity.getWorld().isClient || !(entity instanceof ServerPlayerEntity player)) return;
		Banishment.purify(player);
		SpellChannelManager.onPurified(player);
		VortexChargeManager.interruptWithFullCooldown(player);
		AllaySPGroupHeal.onPurified(player);
	}

	@Override
	public boolean canApplyUpdateEffect(int duration, int amplifier) {
		return true;
	}

	@Override
	public void applyUpdateEffect(LivingEntity entity, int amplifier) {
		if (entity.getWorld().isClient) return;
		interruptCasting(entity);

		// The release action already clears every existing NPC buff and debuff once.
		// Keep subsequent NPC effects, including Purification's own weakness/slowness.
		// Players retain continuous removal of all effects except the marker itself.
		List<StatusEffectInstance> effects = entity instanceof ServerPlayerEntity
				? new ArrayList<>(entity.getStatusEffects()) : List.of();

		for (StatusEffectInstance instance : effects) {
			// Don't remove self
			if (instance.getEffectType() == this) continue;

			// Remove the effect
			// Note: removeStatusEffect returns boolean, doesn't throw concurrent modification if we iterate over a copy
			entity.removeStatusEffect(instance.getEffectType());
		}

		// 净化同样清除“感染孢子”（由自定义管理器维护，非原版状态效果），并驱散身边的滞留毒雾云
		if (entity.getWorld() instanceof ServerWorld sw) {
			InfectionSporeManager.cureInfection(entity.getUuid());
			InfectionSporeManager.dissipateCloudsNear(sw, entity.getPos(), InfectionSporeManager.cloudPurifyReach());
		}
	}
}
