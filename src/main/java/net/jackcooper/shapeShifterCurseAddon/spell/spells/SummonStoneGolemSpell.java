package net.jackcooper.shapeShifterCurseAddon.spell.spells;

import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.entity.StoneGolemEntity;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoLegacyCasting;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellBacklash;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneCastContext;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneModifiers;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class SummonStoneGolemSpell extends Spell {
    private static final BalanceReader BAL = new BalanceReader("spells.summon_stone_golem");
    private static final int BASE_LIFE_TICKS = 500;
    private static final int LIFE_PER_LEVEL = 100;
    private static final int BASE_HEALTH = 30;
    private static final int HEALTH_PER_LEVEL = 6;

    public SummonStoneGolemSpell() {
        super(new Identifier("ssc_addon", "summon_stone_golem"), SpellRarity.WHITE);
    }

    public static void register() {
        StoneGolemEntity.register();
    }

    @Override
    public boolean canCast(ServerPlayerEntity caster) {
        return StoneGolemEntity.findGround(caster) != null;
    }

    @Override
    public Text getCastFailureMessage(ServerPlayerEntity caster) {
        return Text.translatable("message.ssc_addon.spell.golem_no_space");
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
        if (NeoLegacyCasting.summonCount(1) < 1) {
            NeoLegacyCasting.miss();
            return;
        }
        int health = BAL.i("base_health", BASE_HEALTH) + (level - 1) * BAL.i("health_per_level", HEALTH_PER_LEVEL);
        int ticks = BAL.i("base_life_ticks", BASE_LIFE_TICKS) + (level - 1) * BAL.i("life_per_level", LIFE_PER_LEVEL);
        ticks = RuneCastContext.current().duration(ticks, RuneModifiers.Stat.SUMMON_DURATION);
        if (!StoneGolemEntity.summon(caster, health, power, ticks)) {
            NeoLegacyCasting.miss();
            caster.sendMessage(getCastFailureMessage(caster), true);
        }
    }
}
