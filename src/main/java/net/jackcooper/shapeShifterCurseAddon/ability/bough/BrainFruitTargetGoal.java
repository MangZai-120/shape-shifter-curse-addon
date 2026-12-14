package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareFearManager;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FruitTurret;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.MobEntityGoalAccessor;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.AbstractPiglinEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.mob.ZoglinEntity;

final class BrainFruitTargetGoal extends ActiveTargetGoal<BrainFruitEntity> {
    private static final int PIGLIN_ANGER_TICKS = 80;
    private final boolean brainCombat;
    private int nextSlimeHit;

    private BrainFruitTargetGoal(MobEntity mob) {
        super(mob, BrainFruitEntity.class, true, target -> canAttackFruit(mob, target));
        brainCombat = mob instanceof AbstractPiglinEntity || mob instanceof HoglinEntity;
    }

    static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!(entity instanceof MobEntity mob) || !(mob instanceof Monster) || mob instanceof Angerable
                    || mob instanceof WardenEntity || mob instanceof EnderDragonEntity || mob instanceof ZoglinEntity) return;
            var selector = ((MobEntityGoalAccessor)mob).ssca$getTargetSelector();
            if (selector.getGoals().stream().noneMatch(goal -> goal.getGoal() instanceof BrainFruitTargetGoal)) {
                // Prefer the mob's normal targets whenever one is available.
                selector.add(8, new BrainFruitTargetGoal(mob));
            }
        });
    }

    private static boolean canAttackFruit(MobEntity mob, LivingEntity target) {
        return target instanceof BrainFruitEntity fruit && fruit.isAlive() && !fruit.isMigrating() && !fruit.shrinking()
                && !Banishment.separated(mob, fruit) && NightmareFearManager.isMobAggroAllowed(mob, fruit)
                && (!(mob instanceof DrownedEntity drowned) || drowned.canDrownedAttackTarget(fruit));
    }

    private LivingEntity currentTarget() {
        return brainCombat ? mob.getBrain().getOptionalMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) : mob.getTarget();
    }

    @Override public boolean canStart() {
        if (currentTarget() != null || mob.isAiDisabled()) return false;
        if (mob instanceof SpiderEntity && mob.getBrightnessAtEyes() >= .5f) return false;
        if (mob instanceof SlimeEntity slime && slime.getSize() == 1 && !(mob instanceof MagmaCubeEntity)) return false;
        if (brainCombat && (mob.isBaby() || mob.getBrain().hasActivity(Activity.AVOID))) return false;
        if (mob instanceof AbstractPiglinEntity && mob.getBrain().hasMemoryModule(MemoryModuleType.ANGRY_AT)) return false;
        return super.canStart();
    }

    @Override protected void findClosestTarget() {
        // Piglins and hoglins have attack memories instead of a player ActiveTargetGoal.
        if (brainCombat) {
            targetEntity = FruitGarden.nearestTarget(mob, null, getFollowRange());
            if (targetEntity != null) return;
        }
        super.findClosestTarget();
    }

    @Override public void start() {
        if (!brainCombat) {
            super.start();
        } else {
            var brain = mob.getBrain();
            // Piglins cross-check their attack target against their anger memory every tick.
            if (mob instanceof AbstractPiglinEntity) brain.remember(MemoryModuleType.ANGRY_AT, targetEntity.getUuid(), PIGLIN_ANGER_TICKS);
            brain.remember(MemoryModuleType.ATTACK_TARGET, targetEntity);
        }
    }

    @Override public boolean shouldContinue() {
        if (currentTarget() != targetEntity) return false;
        if (brainCombat && targetEntity instanceof FruitTurret plant) {
            double range = getFollowRange();
            return plant.canBeHuntedBy(mob) && mob.squaredDistanceTo(plant) <= range * range;
        }
        if (!canAttackFruit(mob, targetEntity)) return false;
        return brainCombat ? targetPredicate.test(mob, targetEntity) : super.shouldContinue();
    }

    @Override public void stop() {
        if (brainCombat) {
            var brain = mob.getBrain();
            if (currentTarget() == targetEntity) brain.forget(MemoryModuleType.ATTACK_TARGET);
            if (mob instanceof AbstractPiglinEntity
                    && brain.hasMemoryModuleWithValue(MemoryModuleType.ANGRY_AT, targetEntity.getUuid())) {
                brain.forget(MemoryModuleType.ANGRY_AT);
            }
        } else if (currentTarget() == targetEntity) {
            super.stop();
        }
        targetEntity = null;
    }

    @Override public void tick() {
        if (mob instanceof AbstractPiglinEntity && currentTarget() == targetEntity) {
            var brain = mob.getBrain();
            if (brain.hasMemoryModuleWithValue(MemoryModuleType.ANGRY_AT, targetEntity.getUuid())
                    && brain.getMemoryExpiry(MemoryModuleType.ANGRY_AT) < 20) {
                brain.remember(MemoryModuleType.ANGRY_AT, targetEntity.getUuid(), PIGLIN_ANGER_TICKS);
            }
        }
        // Vanilla dispatches slime contact hits only for players and iron golems.
        if (mob instanceof SlimeEntity slime && slime.age >= nextSlimeHit && currentTarget() == targetEntity
                && canAttackFruit(mob, targetEntity) && slime.getBoundingBox().intersects(targetEntity.getBoundingBox())
                && slime.getVisibilityCache().canSee(targetEntity)) {
            slime.tryAttack(targetEntity);
            nextSlimeHit = slime.age + 10;
        }
    }
}
