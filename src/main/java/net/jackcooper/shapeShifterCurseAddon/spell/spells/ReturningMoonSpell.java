package net.jackcooper.shapeShifterCurseAddon.spell.spells;

import net.jackcooper.shapeShifterCurseAddon.entity.ReturningMoonEntity;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellBacklash;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneCastContext;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneModifiers;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

public final class ReturningMoonSpell extends Spell {
    public ReturningMoonSpell() {
        super(new Identifier("ssc_addon", "returning_moon"), SpellRarity.WHITE);
    }

    @Override
    public double getProjectileRange(int level) {
        return ReturningMoonEntity.maxDistance();
    }

    @Override
    public SpellBacklash.Effects backlashEffects(ServerPlayerEntity caster, float power, boolean solo, int level) {
        return SpellBacklash.Effects.hit(power);
    }

    @Override
    public void cast(ServerPlayerEntity caster, float power, boolean solo) {
        cast(caster, power, solo, 1);
    }

    @Override
    public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
        RuneModifiers runes = RuneCastContext.current();
        // 保留本次施法的耐久、崩解衰减等乘区，仅把伤害符文替换为治疗符文。
        float heal = power / runes.power(1, true, false) * runes.power(1, false, true);
        float nominal = getBaseDamage() * getDamageMultiplier(level);
        var moon = new ReturningMoonEntity(caster, power, heal, nominal,
                runes.scale(getSpeedMultiplier(level), RuneModifiers.Stat.SPEED),
                ssc_addon$takePendingExp(), solo ? null : ssc_addon$getRefundCastId());
        caster.getWorld().spawnEntity(moon);
        AddonSoundRange.play(caster.getWorld(), null, caster.getBlockPos(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, .9f, 1.6f);
        AddonSoundRange.play(caster.getWorld(), null, caster.getBlockPos(),
                SoundEvents.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, .5f, 1.65f);
    }
}
