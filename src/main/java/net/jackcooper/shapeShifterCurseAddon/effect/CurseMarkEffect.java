package net.jackcooper.shapeShifterCurseAddon.effect;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;

/**
 * 诅咒标记（jackcooper，诅咒系法术）：标记期间受到的所有伤害加深（每级 +10%，L1=+20% … L5=+60%）。
 * 实际伤害加深由 {@code SscAddonLivingEntityMixin} 的 damage ModifyVariable 拦截实现
 * （带此效果时 amount × (1.2 + 0.1×amplifier)；amplifier 由施法时按等级写入，L1=0 … L5=4）；
 * 本类只作可视化标记（粒子 + 图标）。
 *
 * <p>可被月辉系净化（月华治愈移除负面效果时一并清除——HARMFUL 类别天然可清）。</p>
 */
public class CurseMarkEffect extends StatusEffect {

	/** 每级额外加深幅度（与 mixin 内保持一致；基础 +20% 在两者内同源）。 */
	public static final float BONUS_PER_LEVEL = 0.1f;
	/** 基础加深幅度（L1 即 +20%）。 */
	public static final float BASE_BONUS = 0.2f;
	/** 第二段：被标记者输出削弱基础幅度（L1 = -15%）。 */
	public static final float OUTPUT_WEAKEN_BASE = 0.15f;
	/** 第二段：输出削弱每级增量（L5 = -15% - 4×0.0875 = -50%，线性内插）。 */
	public static final float OUTPUT_WEAKEN_PER_LEVEL = 0.0875f;

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量；供本类与 SscAddonLivingEntityMixin 共用）
	private static final BalanceReader BAL = new BalanceReader("abilities.curse_mark");

	/** 受伤加深基础幅度（balance 快照读取）。 */
	public static float takenBase() {
		return (float) BAL.d("taken_base", BASE_BONUS);
	}

	/** 受伤加深每级增量（balance 快照读取）。 */
	public static float takenPerLevel() {
		return (float) BAL.d("taken_per_level", BONUS_PER_LEVEL);
	}

	/** 输出削弱基础幅度（balance 快照读取）。 */
	public static float outputWeakenBase() {
		return (float) BAL.d("output_weaken_base", OUTPUT_WEAKEN_BASE);
	}

	/** 输出削弱每级增量（balance 快照读取）。 */
	public static float outputWeakenPerLevel() {
		return (float) BAL.d("output_weaken_per_level", OUTPUT_WEAKEN_PER_LEVEL);
	}

	/** 按等级计算总加深倍率（L1=1.2 … L5=1.6）。 */
	public static float multiplierForLevel(int level) {
		return 1.0f + takenBase() + takenPerLevel() * (Math.max(1, Math.min(5, level)) - 1);
	}

	public CurseMarkEffect() {
		// 暗紫主题色（与诅咒系 FormationElement.CURSE 0x7B2FBE 一致）
		super(StatusEffectCategory.HARMFUL, 0x7B2FBE);
	}

	@Override
	public boolean canApplyUpdateEffect(int duration, int amplifier) {
		return true;
	}

	@Override
	public void applyUpdateEffect(LivingEntity entity, int amplifier) {
		// 周期粒子：暗紫咒纹环绕（服务端撒，天然多人同步）
		if (entity.getWorld() instanceof ServerWorld serverWorld
				&& entity.age % 20 == 0) {
			serverWorld.spawnParticles(ParticleTypes.WITCH,
					entity.getX(), entity.getBodyY(0.5), entity.getZ(), 2, 0.3, 0.4, 0.3, 0.01);
		}
	}
}
