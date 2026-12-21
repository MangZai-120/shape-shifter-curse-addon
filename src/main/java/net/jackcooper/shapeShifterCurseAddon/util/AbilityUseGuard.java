package net.jackcooper.shapeShifterCurseAddon.util;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.ability.BatSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.ability.StompLeap;
import net.minecraft.entity.player.PlayerEntity;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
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

    public static boolean handsBusy(PlayerEntity player) {
        return GrudgeVines.bound(player) || castingWithHandsLocked(player);
    }

    private static boolean castingWithHandsLocked(PlayerEntity player) {
        return OrcafisIncubation.active(player) || movementSkillActive(player);
    }

    public static boolean jumpLocked(PlayerEntity player) {
        return movementSkillActive(player)
                || OrcafisIncubation.active(player) && OrcafisIncubation.KEY.get(player).locked();
    }

    private static boolean movementSkillActive(PlayerEntity player) {
        return SandSkills.travelling(player) || BatSkills.active(player) || StompLeap.locked(player);
    }

    public static void register() {
        AttackBlockCallback.EVENT.register((p, w, hand, pos, face) -> action(p));
        // Some spells query this callback to check whether a target is protected.
        // Grudge Vines prevents an actual melee attack in PlayerEntity.attack.
        AttackEntityCallback.EVENT.register((p,w,hand,victim,hit) -> castingWithHandsLocked(p) ? ActionResult.FAIL : ActionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, hand, hit) -> action(p));
        UseEntityCallback.EVENT.register((p, w, hand, target, hit) -> action(p));
        UseItemCallback.EVENT.register((p, w, hand) -> handsBusy(p)
                ? TypedActionResult.fail(p.getStackInHand(hand)) : TypedActionResult.pass(p.getStackInHand(hand)));
        PlayerBlockBreakEvents.BEFORE.register((w,p,pos,state,be) -> !handsBusy(p));
    }

    private static ActionResult action(PlayerEntity player) {
        return handsBusy(player) ? ActionResult.FAIL : ActionResult.PASS;
    }

    public static boolean enemy(ServerPlayerEntity owner, LivingEntity target) {
        if (owner == target || target.isSpectator() || !target.isAlive() || target instanceof ArmorStandEntity
                || target instanceof PlayerEntity player && (player.isCreative() || !owner.shouldDamagePlayer(player)
                || !owner.getServer().isPvpEnabled())) return false;
        return !WhitelistUtils.ownedBy(owner,target) && !WhitelistUtils.isProtected(owner,target)
                && !DomainManager.blocksTargeting(owner,target);
    }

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
                || entity instanceof ServerPlayerEntity player && castingWithHandsLocked(player);
    }
}
