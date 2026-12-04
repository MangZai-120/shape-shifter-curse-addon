package net.jackcooper.shapeShifterCurseAddon.spell.spells;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class BanishmentSpell extends LockedTargetSpell {
    public BanishmentSpell() {
        super("banishment", 16);
    }

    @Override
    protected double range() {
        return 16;
    }

    @Override
    protected boolean eligible(ServerPlayerEntity caster, LivingEntity target) {
        return target instanceof ServerPlayerEntity player && super.eligible(caster, target)
                && caster.getServer().isPvpEnabled() && caster.shouldDamagePlayer(player) && !player.isCreative()
                && !caster.hasStatusEffect(SscAddon.PURIFIED) && !player.hasStatusEffect(SscAddon.PURIFIED)
                && !Banishment.isReserved(caster) && !Banishment.isReserved(player)
                && caster.squaredDistanceTo(player) <= range() * range() && caster.canSee(player);
    }

    @Override
    public void cast(ServerPlayerEntity caster, float power, boolean solo) {
        if (takeTarget(caster) instanceof ServerPlayerEntity target) Banishment.start(caster, target);
    }
}
