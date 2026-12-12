package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SoulLanternEntity;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.EntityLookTarget;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.goal.BowAttackGoal;
import net.minecraft.entity.ai.goal.CrossbowAttackGoal;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.EscapeSunlightGoal;
import net.minecraft.entity.ai.goal.FleeEntityGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.ai.goal.ProjectileAttackGoal;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.MobEntityGoalAccessor;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.passive.FoxEntity;
import net.minecraft.entity.passive.GoatEntity;
import net.minecraft.entity.passive.LlamaEntity;
import net.minecraft.entity.passive.PandaEntity;
import org.jetbrains.annotations.Nullable;

public final class SoulLanternTaunt {
    public interface Lured {
        @Nullable SoulLanternEntity ssca$lure();
        void ssca$setLure(@Nullable SoulLanternEntity lamp);
    }

    public interface GoalPriority {
        void ssca$lanternPriority(int offset);
    }

    private SoulLanternTaunt() {}

    // Keep the original goal instance (bow draw timers, attack cadence and control flags).
    // Recheck equipped mobs occasionally because switching weapons replaces their goal.
    private static void combatPriority(MobEntity mob, boolean active) {
        for (PrioritizedGoal entry : ((MobEntityGoalAccessor)mob).ssca$getGoalSelector().getGoals()) {
            Goal goal = entry.getGoal();
            int offset = 0;
            if (active) {
                if (goal instanceof MeleeAttackGoal || goal instanceof BowAttackGoal<?> || goal instanceof CrossbowAttackGoal<?>
                        || goal instanceof ProjectileAttackGoal) offset = -1024;
                else if (goal instanceof FleeEntityGoal<?> || goal instanceof EscapeDangerGoal || goal instanceof EscapeSunlightGoal) offset = 1024;
            }
            ((GoalPriority)entry).ssca$lanternPriority(offset);
        }
    }
    public static SoulLanternEntity current(MobEntity mob) { return ((Lured)mob).ssca$lure(); }

    public static boolean isCombatMob(MobEntity mob) {
        return !(mob instanceof SoulLanternEntity) && (mob instanceof Monster || mob instanceof Angerable
                || mob instanceof OrcafisEntity || mob instanceof GoatEntity || mob instanceof FoxEntity
                || mob instanceof PandaEntity || mob instanceof LlamaEntity || mob.getTarget() != null);
    }

    public static boolean claim(MobEntity mob, SoulLanternEntity lamp) {
        if (MancianimaSunset.isActive(mob)) return false;
        SoulLanternEntity other = current(mob);
        boolean entered = other != lamp;
        if (entered && other != null && other.canLure(mob)) {
            int nearest = Double.compare(other.distanceToHeartSquared(mob), lamp.distanceToHeartSquared(mob));
            if (nearest < 0 || nearest == 0 && other.getId() < lamp.getId()) return false;
        }
        if (entered) {
            if (other != null) release(mob, other);
            ((Lured)mob).ssca$setLure(lamp);
        }
        if (entered || mob.age % 10 == 0) combatPriority(mob, true);
        // Some species use GoalSelector targets, while others read only Brain attack memories.
        if (mob.getTarget() != lamp) mob.setTarget(lamp);
        if (mob instanceof Angerable angry && !lamp.getUuid().equals(angry.getAngryAt())) {
            angry.setAngryAt(lamp.getUuid());
            angry.setAngerTime(300);
        }
        Brain<?> brain = mob.getBrain();
        if (brain.isMemoryInState(MemoryModuleType.ANGRY_AT, MemoryModuleState.REGISTERED)
                && !brain.hasMemoryModuleWithValue(MemoryModuleType.ANGRY_AT, lamp.getUuid())) {
            brain.remember(MemoryModuleType.ANGRY_AT, lamp.getUuid());
        }
        if (brain.isMemoryInState(MemoryModuleType.ATTACK_TARGET, MemoryModuleState.REGISTERED)
                && !brain.hasMemoryModuleWithValue(MemoryModuleType.ATTACK_TARGET, lamp)) {
            if (mob instanceof WardenEntity warden) warden.updateAttackTarget(lamp);
            else brain.remember(MemoryModuleType.ATTACK_TARGET, lamp);
            brain.forget(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
            brain.doExclusively(Activity.FIGHT);
        }
        if (mob instanceof GoatEntity && (entered || !brain.hasMemoryModule(MemoryModuleType.RAM_COOLDOWN_TICKS))
                && !brain.hasMemoryModule(MemoryModuleType.RAM_TARGET)) {
            brain.forget(MemoryModuleType.RAM_COOLDOWN_TICKS);
            brain.remember(MemoryModuleType.RAM_TARGET, lamp.getPos());
            brain.doExclusively(Activity.RAM);
        }
        if (mob instanceof WitherEntity wither) {
            for (int head = 0; head < 3; head++)
                if (wither.getTrackedEntityId(head) != lamp.getId()) wither.setTrackedEntityId(head, lamp.getId());
        }
        // Vanilla slime contact damage is dispatched only for players and iron golems.
        if (mob instanceof SlimeEntity slime && (slime.getSize() > 1 || slime instanceof MagmaCubeEntity)
                && slime.age % 10 == 0 && slime.getBoundingBox().intersects(lamp.getBoundingBox()) && slime.canSee(lamp)) {
            slime.tryAttack(lamp);
        }
        if (mob instanceof EnderDragonEntity dragon) {
            var phases = dragon.getPhaseManager();
            if (phases.getCurrent().getType() != PhaseType.DYING && (entered || phases.getCurrent().getType() != PhaseType.STRAFE_PLAYER)) {
                phases.setPhase(PhaseType.STRAFE_PLAYER);
                phases.create(PhaseType.STRAFE_PLAYER).setTargetEntity(lamp);
            }
        }
        return true;
    }

    public static void release(MobEntity mob, SoulLanternEntity lamp) {
        if (current(mob) != lamp) return;
        ((Lured)mob).ssca$setLure(null);
        combatPriority(mob, false);
        Brain<?> brain = mob.getBrain();
        if (mob.getTarget() == lamp) mob.setTarget(null);
        mob.getNavigation().stop();
        if (brain.isMemoryInState(MemoryModuleType.LOOK_TARGET, MemoryModuleState.VALUE_PRESENT)
                && brain.getOptionalMemory(MemoryModuleType.LOOK_TARGET).orElseThrow() instanceof EntityLookTarget look
                && look.getEntity() == lamp) brain.forget(MemoryModuleType.LOOK_TARGET);
        if (brain.isMemoryInState(MemoryModuleType.WALK_TARGET, MemoryModuleState.VALUE_PRESENT)) {
            WalkTarget walk = brain.getOptionalMemory(MemoryModuleType.WALK_TARGET).orElseThrow();
            if (walk.getLookTarget() instanceof EntityLookTarget look && look.getEntity() == lamp) brain.forget(MemoryModuleType.WALK_TARGET);
        }
        if (brain.isMemoryInState(MemoryModuleType.ATTACK_TARGET, MemoryModuleState.REGISTERED)
                && brain.hasMemoryModuleWithValue(MemoryModuleType.ATTACK_TARGET, lamp)) brain.forget(MemoryModuleType.ATTACK_TARGET);
        if (brain.isMemoryInState(MemoryModuleType.ANGRY_AT, MemoryModuleState.REGISTERED)
                && brain.hasMemoryModuleWithValue(MemoryModuleType.ANGRY_AT, lamp.getUuid())) brain.forget(MemoryModuleType.ANGRY_AT);
        if (brain.isMemoryInState(MemoryModuleType.RAM_TARGET, MemoryModuleState.REGISTERED)
                && brain.hasMemoryModuleWithValue(MemoryModuleType.RAM_TARGET, lamp.getPos())) brain.forget(MemoryModuleType.RAM_TARGET);
        if (mob instanceof Angerable angry && lamp.getUuid().equals(angry.getAngryAt())) {
            angry.setAngryAt(null);
            angry.setAngerTime(0);
        }
        if (mob instanceof WardenEntity warden) warden.removeSuspect(lamp);
        if (mob instanceof WitherEntity wither) {
            for (int head = 0; head < 3; head++)
                if (wither.getTrackedEntityId(head) == lamp.getId()) wither.setTrackedEntityId(head, 0);
        }
        if (mob instanceof EnderDragonEntity dragon && dragon.getPhaseManager().getCurrent().getType() == PhaseType.STRAFE_PLAYER)
            dragon.getPhaseManager().setPhase(PhaseType.HOLDING_PATTERN);
    }
}
