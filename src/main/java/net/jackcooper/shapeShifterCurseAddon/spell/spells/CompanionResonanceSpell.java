package net.jackcooper.shapeShifterCurseAddon.spell.spells;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneCastContext;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneModifiers;

import net.jackcooper.shapeShifterCurseAddon.ability.CompanionResonanceManager;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.entity.LunarSpiritEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.StoneGolemEntity;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.List;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * 伙伴共鸣（召唤系，白色基底，jackcooper）：强化自己的宠物（狼/猫/鹦鹉等驯服生物）
 * 与自己的召唤物（月灵等归属自己的友方实体）。增益类：白名单内同样受益。
 *
 * <p>增益按等级成长：</p>
 * <ul>
 *   <li>伤害：每级 +2 点（属性修饰符，固定 UUID 到期移除，见
 *       {@link CompanionResonanceManager}）；</li>
 *   <li>迅捷：每两级 +1 级（L1=迅捷 I、L3=迅捷 II、L5=迅捷 III）；</li>
 *   <li>抗性：L3 起每两级 +1 级（L3/L4=抗性 I、L5=抗性 II）。</li>
 * </ul>
 *
 * <p>数值外置 {@code data/ssc_addon/ssca_spells/companion_resonance.json}：
 * 基准半径 8 格 / 30s + 10s/级 / cd 25s（L5 15s，每级 -2.5s）/ 耗蓝 15。</p>
 */
public class CompanionResonanceSpell extends Spell {

	/** 增益半径（格）默认；运行时从 balance 快照读取。 */
	private static final double RADIUS = 8.0;
	/** 基础时长（tick）默认：30s；运行时从 balance 快照读取。 */
	private static final int BASE_DURATION_TICKS = 600;
	/** 每级增加的时长（tick）默认：10s；运行时从 balance 快照读取。 */
	private static final int DURATION_PER_LEVEL = 200;

	// 阶段 5：服务端权威快照读取（spells.companion_resonance；快照未初始化回退默认常量）
	private static final BalanceReader BAL = new BalanceReader("spells.companion_resonance");

	public CompanionResonanceSpell() {
		super(new Identifier("ssc_addon", "companion_resonance"), SpellRarity.WHITE);
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo) {
		cast(caster, power, solo, 1);
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
		if (!(caster.getWorld() instanceof ServerWorld serverWorld)) {
			return;
		}
		int duration = BAL.i("base_duration_ticks", BASE_DURATION_TICKS)
				+ (level - 1) * BAL.i("duration_per_level", DURATION_PER_LEVEL);
		// 状态效果等级：迅捷每两级 +1（L1=0、L3=1、L5=2）；抗性 L3 起每两级 +1（L3=0、L5=1）
		int speedAmplifier = (level - 1) / 2;
		int resistanceAmplifier = level >= 3 ? (level - 3) / 2 : -1; // -1 = 不加抗性
		duration=RuneCastContext.current().duration(duration,RuneModifiers.Stat.ALLY_DURATION);
        double radius = RuneCastContext.current().scale(BAL.d("radius", RADIUS),RuneModifiers.Stat.AREA); // 同方法多处使用，读一次局部化
		List<LivingEntity> targets = serverWorld.getEntitiesByClass(LivingEntity.class,
				caster.getBoundingBox().expand(radius), e -> e != caster && e.isAlive());
		int buffed = 0;
		for (LivingEntity target : targets) {
			if (target.distanceTo(caster) > radius) {
				continue;
			}
			// 只强化自己的驯服宠物和召唤物。
			boolean isOwnPet = target instanceof TameableEntity tameable
					&& tameable.isTamed() && tameable.getOwner() == caster;
			boolean isOwnSummon = target instanceof LunarSpiritEntity spirit
					&& caster.getUuid().equals(spirit.getOwnerUuid())
					|| target instanceof StoneGolemEntity golem && caster.getUuid().equals(golem.getOwnerUuid());
			if (!isOwnPet && !isOwnSummon) {
				continue;
			}
			// 伤害：每级 +2（属性修饰符，到期移除）
			CompanionResonanceManager.apply(target, level, duration);
			// 迅捷：每两级 +1 级
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, duration, speedAmplifier));
			// 抗性：L3 起每两级 +1 级
			if (resistanceAmplifier >= 0) {
				target.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, duration, resistanceAmplifier));
			}
			buffed++;
			// 单体演出：绿色共鸣上升粒子
			serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
					target.getX(), target.getBodyY(0.6), target.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
		}
		// 施法者反馈（无目标时也提示，避免「无反应」困惑）
		if (buffed == 0) {
			caster.sendMessage(Text.translatable("message.ssc_addon.spell.companion_none")
					.formatted(Formatting.YELLOW), true);
		} else {
			caster.sendMessage(Text.translatable("message.ssc_addon.spell.companion_buffed", buffed)
					.formatted(Formatting.GREEN), true);
		}
		AddonSoundRange.play(serverWorld, null, caster.getX(), caster.getY(), caster.getZ(),
				SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.5f, 1.8f);
	}
}
