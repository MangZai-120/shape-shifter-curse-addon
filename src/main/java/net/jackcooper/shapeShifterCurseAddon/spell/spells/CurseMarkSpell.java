package net.jackcooper.shapeShifterCurseAddon.spell.spells;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.research.*;

import net.jackcooper.shapeShifterCurseAddon.entity.SpellCurseMarkEntity;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellBacklash;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.spell.FormAffinity;
import net.minecraft.entity.effect.StatusEffectInstance;

/**
 * 诅咒标记（诅咒系，绿色基底，jackcooper）：朝准星射出诅咒印记，命中目标后
 * 8 秒内受到的伤害 +20%（伤害加深），且其造成的伤害 -15%（双段削弱）；可被月辉系净化。
 *
 * <p>数值外置 {@code data/ssc_addon/ssca_spells/curse_mark.json}：
 * 基准 0 直伤 / 8s 标记（受伤 +20%）/ cd 15s（L5 10s，每级 -1.25s）/ 耗蓝 15；标记时长按等级 +2s/级（L5=16s）。</p>
 */
public class CurseMarkSpell extends Spell {

	@Override public double getProjectileRange(int level) { return SpellCurseMarkEntity.maxDistance(); }

    @Override
    public SpellBacklash.Effects backlashEffects(ServerPlayerEntity caster, float power, boolean solo, int level) {
        return SpellBacklash.Effects.debuffs(0, new StatusEffectInstance(SscAddon.CURSE_MARK, markDuration(caster, solo, level), level - 1));
    }

    private static int markDuration(ServerPlayerEntity caster, boolean solo, int level) {
        int durationTicks = 160 + (level - 1) * 40;
        if (!solo) durationTicks = FormAffinity.curseDurationTicks(caster, durationTicks);
        return RuneCastContext.current().duration(durationTicks, RuneModifiers.Stat.MARK, RuneModifiers.Stat.NEGATIVE);
    }

	public CurseMarkSpell() {
		super(new Identifier("ssc_addon", "curse_mark"), SpellRarity.GREEN);
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo) {
		cast(caster, power, solo, 1);
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
		// 标记时长：8s + 2s/级（L1=8s、L3=12s、L5=16s）
		int durationTicks = markDuration(caster, solo, level);
		SpellCurseMarkEntity mark = new SpellCurseMarkEntity(caster.getWorld(), caster);
		mark.setDuration(durationTicks);
		mark.setLevel(level);
		mark.setRefundCastId(solo ? null : ssc_addon$getRefundCastId());
		Vec3d look = caster.getRotationVec(1.0F);
		mark.setDirection(look,(float)RuneCastContext.current().scale(getSpeedMultiplier(level),RuneModifiers.Stat.SPEED));
		caster.getWorld().spawnEntity(mark);
		AddonSoundRange.play(caster.getWorld(), null, caster.getX(), caster.getY(), caster.getZ(),
				SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.PLAYERS, 0.8f, 0.6f);
	}
}
