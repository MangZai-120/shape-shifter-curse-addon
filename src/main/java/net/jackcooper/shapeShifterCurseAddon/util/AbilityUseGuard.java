package net.jackcooper.shapeShifterCurseAddon.util;

import net.jackcooper.shapeShifterCurseAddon.ability.SandSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.SoulFall;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitLife;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitProjection;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.onixary.shapeShifterCurseFabric.status_effects.RegOtherStatusEffects;

/** Full control prevents active abilities; movement-only roots and casting slows do not. */
public final class AbilityUseGuard {
    private AbilityUseGuard() { }

    public interface PowerOwner {
        LivingEntity ssca$abilityOwner();
    }

    public static boolean fullyControlled(LivingEntity entity) {
        return entity != null && (BrainFruitEntity.locksControls(entity) || entity instanceof ServerPlayerEntity player && (BrainFruitProjection.controlling(player)
                        || player.isSpectator() && BrainFruitLife.regrowing(player))
                || entity.hasStatusEffect(SscAddon.STUN)
                || entity.hasStatusEffect(SscAddon.FROZEN)
                || entity.hasStatusEffect(SscAddon.PLAYING_DEAD)
                || entity.hasStatusEffect(RegOtherStatusEffects.ENTANGLED_FULL_EFFECT));
    }

    /** 压制只检查新起手，已开始的多段、引导和释放继续沿用 blocked。 */
    public static boolean cannotStart(LivingEntity entity) {
        return blocked(entity) || SoulFall.silenced(entity);
    }

    public static boolean blocked(LivingEntity entity) {
        return fullyControlled(entity) || entity != null && entity.hasStatusEffect(SscAddon.SHEEP_FORM)
                || entity instanceof ServerPlayerEntity player && SandSkills.travelling(player);
    }
}
