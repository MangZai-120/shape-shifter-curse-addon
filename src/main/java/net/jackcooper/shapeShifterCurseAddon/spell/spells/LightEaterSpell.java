package net.jackcooper.shapeShifterCurseAddon.spell.spells;

import net.jackcooper.shapeShifterCurseAddon.entity.LightEaterEntity;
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

public final class LightEaterSpell extends Spell {
    public LightEaterSpell() {
        super(new Identifier("ssc_addon", "light_eater"), SpellRarity.WHITE);
    }

    @Override
    public double getProjectileRange(int level) {
        return LightEaterEntity.maxDistance();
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
        var bolt = new LightEaterEntity(caster, power, getBaseDamage() * getDamageMultiplier(level),
                RuneCastContext.current().scale(getSpeedMultiplier(level), RuneModifiers.Stat.SPEED),
                ssc_addon$takePendingExp(), solo ? null : ssc_addon$getRefundCastId());
        caster.getWorld().spawnEntity(bolt);
        AddonSoundRange.play(caster.getWorld(), null, caster.getBlockPos(),
                SoundEvents.ENTITY_SHULKER_SHOOT, SoundCategory.PLAYERS, .8f, .68f);
    }
}
