package net.jackcooper.shapeShifterCurseAddon.spell.spells;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellFireBoltEntity;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellBacklash;
import net.jackcooper.shapeShifterCurseAddon.spell.research.*;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/**
 * 火球术（火系，白色基底，jackcooper）：朝准星射出一枚火球，命中造成魔法伤害并点燃目标。
 *
 * <p>数值外置 {@code data/ssc_addon/ssca_spells/fire_bolt.json}：
 * 基准 5 伤 + 点燃 3s（L3+ 5s）/ cd 10s（L5 3s） / 耗蓝 15 / 单独惩罚 0.5×伤 2×cd；
 * 点燃时长不随伤害缩放（固定附加效果），L3 起提升到 5s。</p>
 */
public class FireBoltSpell extends Spell {

	@Override public double getProjectileRange(int level) { return SpellFireBoltEntity.maxDistance(); }

	/** L1-2 点燃 3s；L3+ 点燃 5s。默认值；运行时从 balance 快照读取。 */
	private static final int FIRE_TICKS_LOW = 60;
	private static final int FIRE_TICKS_HIGH = 100;

	// 阶段 5：运行时快照读取（spells.fire_bolt；快照未初始化回退上方默认常量）
	private static final BalanceReader BAL = new BalanceReader("spells.fire_bolt");

    @Override
    public SpellBacklash.Effects backlashEffects(ServerPlayerEntity caster, float power, boolean solo, int level) {
        return SpellBacklash.Effects.burning(power, burnDuration(level));
    }

    private static int burnDuration(int level) { return RuneCastContext.current().duration(level >= 3
				? BAL.i("fire_ticks_high", FIRE_TICKS_HIGH)
				: BAL.i("fire_ticks_low", FIRE_TICKS_LOW),RuneModifiers.Stat.BURN); }

	public FireBoltSpell() {
		super(new Identifier("ssc_addon", "fire_bolt"), SpellRarity.WHITE);
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo) {
		cast(caster, power, solo, 1);
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
		SpellFireBoltEntity bolt = new SpellFireBoltEntity(caster.getWorld(), caster);
		bolt.setDamage(power);
		bolt.setLevel(level);
		bolt.setExpBountyTen(ssc_addon$takePendingExp()); // exp_mode 1/2 挂起经验随弹射物走
		bolt.setRefundCastId(solo ? null : ssc_addon$getRefundCastId());
		// 低≤高跨字段约束由 balance schema 校验，运行时两值独立读取
		bolt.setFireTicks(burnDuration(level));
		Vec3d look = caster.getRotationVec(1.0F);
		bolt.setDirection(look, (float)RuneCastContext.current().scale(getSpeedMultiplier(level),RuneModifiers.Stat.SPEED));
		caster.getWorld().spawnEntity(bolt);
		AddonSoundRange.play(caster.getWorld(), null, caster.getX(), caster.getY(), caster.getZ(),
				SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0f, 1.2f);
	}
}
