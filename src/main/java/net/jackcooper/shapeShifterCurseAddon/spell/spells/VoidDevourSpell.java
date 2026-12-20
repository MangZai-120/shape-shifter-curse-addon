package net.jackcooper.shapeShifterCurseAddon.spell.spells;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.research.*;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.anomaly.SpellAnomalyHits;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellBacklash;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellHitHelper;
import net.jackcooper.shapeShifterCurseAddon.util.SpellFxUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * 虚空吞噬（虚无系，蓝色基底，jackcooper）：按住施法键在准星落点显示瞄准圈（最远 16 格，
 * 同陨火术交互），松开在落点爆发虚无吞噬——落点 AOE 伤害 + 失明，准星未命中方块时拒绝施放。
 *
 * <p>数值外置 {@code data/ssc_addon/ssca_spells/void_devour.json}：
 * 基准 6 伤 + 失明 3s（每两级 +1s）/ 射程 16 格（按 speed_multiplier 缩放）/ cd 15s（L5 8s，每级 -1.75s）/ 耗蓝 22。</p>
 */
public class VoidDevourSpell extends Spell {

	/** 最大施法距离（格）默认，实际 = 基础 × speed_multiplier(level)——按住瞄准预览与施法共用；运行时从 balance 快照读取。 */
	private static final double BASE_RANGE = 16.0;
	/** 基础落点 AOE 半径（格）：实际 = 基础 + 0.75×(等级-1)（L1=2 → L5=5，2026-09-18 用户定稿）。默认值；运行时从 balance 快照读取。 */
	private static final double IMPACT_RADIUS = 2.0;
	/** 每级 AOE 半径增量（格）。默认值；运行时从 balance 快照读取。 */
	private static final double RADIUS_PER_LEVEL = 0.75;
	/** 基础失明时长（tick）：3s，每两级 +1s（L1/L2=3s、L3/L4=4s、L5=5s）。默认值；运行时从 balance 快照读取。 */
	private static final int BASE_BLINDNESS_TICKS = 60;

	// 阶段 5：运行时快照读取（spells.void_devour；快照未初始化回退上方默认常量）
	private static final BalanceReader BAL = new BalanceReader("spells.void_devour");

    @Override
    public SpellBacklash.Effects backlashEffects(ServerPlayerEntity caster, float power, boolean solo, int level) {
        return SpellBacklash.Effects.debuffs(power, new StatusEffectInstance(StatusEffects.BLINDNESS, negativeDuration(level), 0));
    }

    private static int negativeDuration(int level) { return RuneCastContext.current().duration(BAL.i("base_blindness_ticks", BASE_BLINDNESS_TICKS) + ((level - 1) / 2) * 20,RuneModifiers.Stat.NEGATIVE); }

	public VoidDevourSpell() {
		super(new Identifier("ssc_addon", "void_devour"), SpellRarity.BLUE);
	}

	/** 按住瞄准型：最大施法距离（含等级缩放；客户端按住施法键显示落点预览圈，松开施放）。 */
	@Override
	public double getAimMaxRange() {
		return getAimMaxRange(1);
	}

	@Override
	public double getAimMaxRange(int level) {
		return effectiveRange(level);
	}

	/** 预览圈半径 = 落点 AOE 半径（含等级缩放，与服务端实际伤害范围一致）。 */
	@Override
	public double getAimRadius(int level) {
		return effectiveRadius(level);
	}

	/** 实际有效射程（含等级缩放）。 */
	private double effectiveRange(int level) {
		return RuneCastContext.current().scale(BAL.d("base_range", BASE_RANGE) * getSpeedMultiplier(level),RuneModifiers.Stat.DISTANCE);
	}

	/** 实际 AOE 半径（含等级缩放：L1=2 → L5=5，每级 +0.75）。 */
	private double effectiveRadius(int level) {
		return RuneCastContext.current().scale(BAL.d("impact_radius", IMPACT_RADIUS)
                + BAL.d("radius_per_level", RADIUS_PER_LEVEL) * (Math.max(1, Math.min(5, level)) - 1),RuneModifiers.Stat.AREA);
	}

	/** 施法前置校验：落点必须命中方块（指天/超距 → 拒绝，不耗法力/CD）。 */
	@Override
	public boolean canCast(ServerPlayerEntity caster) {
		return Spell.computeAimImpact(caster, effectiveRange(1)) != null;
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo) {
		cast(caster, power, solo, 1);
	}

	@Override
	public Vec3d captureCastTarget(ServerPlayerEntity caster, int level) {
		return Spell.computeAimImpact(caster, effectiveRange(level));
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
		if (!(caster.getWorld() instanceof ServerWorld serverWorld)) {
			return;
		}
		// 落点求取（与客户端按住预览同一几何）：必须命中方块；null → 中止施放
		Vec3d impact = getCastTarget(caster, level);
		if (impact == null) {
			return;
		}
		// 落点 AOE：半径 effectiveRadius(level) 内敌人受伤害 + 失明（白名单免伤）
		double radius = effectiveRadius(level);
        if (power>0) GrudgeVines.area(caster,impact,radius);
		var entities = serverWorld.getEntitiesByClass(LivingEntity.class,
				new Box(impact, impact).expand(radius + 2),
				e -> e != caster && e.isAlive());
		int hitCount = 0;
		int hitExpTen = ssc_addon$takePendingExp();
		for (var target : entities) {
			if (target.getPos().add(0, target.getHeight() / 2, 0).distanceTo(impact) > radius) {
				continue;
			}
			// 公共命中结算（白名单豁免 → 法术伤害 → 经验补发 → 流派钩子逐目标；VOID 系无击杀分支）：见 SpellHitHelper
			var hit = SpellHitHelper.projectileHit(
					caster, target, power, FormationElement.VOID,
					solo ? null : ssc_addon$getRefundCastId(), hitExpTen, SpellAnomalyHits.context(caster), impact);
			if (hit != SpellHitHelper.HitResult.HIT) {
				continue;
			}
			hitExpTen = 0; // Only the first successful hit consumes the cast budget.
			target.addStatusEffect(fromAbility(new StatusEffectInstance(
					StatusEffects.BLINDNESS,
					negativeDuration(level), 0)));
			hitCount++;
			// 命中演出：虚空爆裂
			serverWorld.spawnParticles(ParticleTypes.SMOKE,
					target.getX(), target.getBodyY(0.5), target.getZ(), 12, 0.3, 0.3, 0.3, 0.05);
		}
		// 落点演出：暗紫灄灭圈（双圈 + 中心聚集，随等级缩放）
		SpellFxUtils.ring(serverWorld, caster, ParticleTypes.PORTAL,
				impact.x, impact.y + 0.2, impact.z, radius * 0.6, 16);
		SpellFxUtils.ring(serverWorld, caster, ParticleTypes.PORTAL,
				impact.x, impact.y + 0.4, impact.z, radius, 24);
		serverWorld.spawnParticles(ParticleTypes.PORTAL,
				impact.x, impact.y + 0.5, impact.z, 20, 0.3, 0.5, 0.3, 0.15);
		AddonSoundRange.play(serverWorld, null, impact.x, impact.y, impact.z,
				SoundEvents.ENTITY_PHANTOM_BITE, SoundCategory.PLAYERS, 0.8f, 0.7f);
		if (hitCount > 0) {
			AddonSoundRange.play(serverWorld, null, impact.x, impact.y, impact.z,
					SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 0.5f, 1.6f);
		}
	}
}
