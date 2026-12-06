package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Posture;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.PotionSwirlAccessor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.items.RegCustomItem;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;

public final class FamiliarBody<T extends MobEntity & FamiliarEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("sleep");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation FLOAT = RawAnimation.begin().thenLoop("float");
    private static final RawAnimation JUMP = RawAnimation.begin().thenPlay("jump");
    private static final RawAnimation FALL = RawAnimation.begin().thenLoop("fall");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

    private final T fox;
    private final TrackedData<Boolean> fastGait;
    private final AnimatableInstanceCache animations;
    @Nullable private Vec3d renderedLeashOffset;

    FamiliarBody(T fox, TrackedData<Boolean> fastGait) {
        this.fox = fox;
        this.fastGait = fastGait;
        animations = GeckoLibUtil.createInstanceCache(fox);
    }

    AnimatableInstanceCache animations() { return animations; }

    ActionResult feedCatalyst(PlayerEntity player, Hand hand) {
        // An empty main hand would otherwise open the pet controls before the off hand is tried.
        Hand feedingHand = hand == Hand.MAIN_HAND && player.getMainHandStack().isEmpty() ? Hand.OFF_HAND : hand;
        ItemStack stack = player.getStackInHand(feedingHand);
        int healing;
        if (stack.isOf(RegCustomItem.CATALYST)) healing = 5;
        else if (stack.isOf(RegCustomItem.POWERFUL_CATALYST)) healing = 20;
        else return ActionResult.PASS;

        if (!fox.getWorld().isClient && fox.isAlive() && fox.getHealth() < fox.getMaxHealth()) {
            fox.heal(healing);
            if (!player.getAbilities().creativeMode) {
                player.setStackInHand(feedingHand, ItemUsage.exchangeStack(stack, player, new ItemStack(Items.BOWL)));
            }
            fox.playSound(SoundEvents.ENTITY_FOX_EAT, 1f, 1f);
        }
        return ActionResult.success(fox.getWorld().isClient);
    }

    void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<T>(fox, "movement", 2,
                state -> state.setAndContinue(locomotion(state.isMoving()))).triggerableAnim("attack", ATTACK));
    }

    void updateGait() {
        fox.getDataTracker().set(fastGait, !fox.getNavigation().isIdle() && fox.getMoveControl().getSpeed() > 1.0);
    }

    private RawAnimation locomotion(boolean moving) {
        if (fox.isConverting()) return IDLE;
        if (fox.isTouchingWater()) return moving ? SWIM : FLOAT;
        if (!fox.isOnGround() && !fox.hasNoGravity()) {
            double step = fox.getY() - fox.prevY;
            if (step > 0.001) return JUMP;
            if (step < -0.001 || fox.getWorld().isSpaceEmpty(fox, fox.getBoundingBox().offset(0, -0.04, 0))) return FALL;
        }
        if (fox.posture() == Posture.SLEEPING) return SLEEP;
        if (fox.posture() == Posture.SITTING) return SIT;
        if (!moving) return IDLE;
        return fox.isSprinting() || fox.getDataTracker().get(fastGait) ? RUN : WALK;
    }

    float turnHead(float movementYaw, float amount) {
        if (fox.isConverting() || fox.posture() == Posture.SLEEPING) return amount;
        fox.bodyYaw += MathHelper.wrapDegrees(movementYaw - fox.bodyYaw) * 0.3f;
        float gaze = MathHelper.wrapDegrees(fox.headYaw - fox.bodyYaw);
        fox.bodyYaw += gaze - MathHelper.clamp(gaze, -50f, 50f);
        return gaze < -90f || gaze >= 90f ? -amount : amount;
    }

    boolean swim(Vec3d movement) {
        if (!fox.isLogicalSideForUpdatingMovement() || !fox.isTouchingWater()) return false;
        fox.updateVelocity(0.04f, movement);
        fox.move(MovementType.SELF, fox.getVelocity());
        fox.setVelocity(fox.getVelocity().multiply(0.9));
        if (!fox.hasNoGravity()) fox.setVelocity(fox.getVelocity().add(0, -0.04, 0));
        fox.updateLimbs(false);
        return true;
    }

    public void setRenderedLeashOffset(@Nullable Vec3d offset) { renderedLeashOffset = offset; }
    Vec3d leashOffset(Vec3d fallback) { return renderedLeashOffset == null ? fallback : renderedLeashOffset; }

    static boolean immuneTo(StatusEffect effect) {
        return effect == StatusEffects.POISON || effect == StatusEffects.HUNGER || effect == StatusEffects.SPEED
                || effect == StatusEffects.HASTE || effect == StatusEffects.STRENGTH || effect == StatusEffects.REGENERATION
                || effect == StatusEffects.FIRE_RESISTANCE || effect == StatusEffects.WATER_BREATHING
                || effect == StatusEffects.NIGHT_VISION || effect == StatusEffects.RESISTANCE || effect == StatusEffects.INVISIBILITY
                || effect == StatusEffects.WITHER || effect == StatusEffects.ABSORPTION;
    }

    /** Render the vanilla cure colour without applying the underlying effect to an immune familiar. */
    static void showCureSwirls(LivingEntity fox, StatusEffect visual, int ticks) {
        List<StatusEffectInstance> visible = new ArrayList<>(fox.getStatusEffects());
        StatusEffectInstance existing = fox.getStatusEffect(visual);
        visible.remove(existing);
        visible.add(new StatusEffectInstance(visual, ticks, existing == null ? 0 : Math.max(0, existing.getAmplifier())));
        fox.getDataTracker().set(PotionSwirlAccessor.ssca$swirlColor(), PotionUtil.getColor(visible));
        fox.getDataTracker().set(PotionSwirlAccessor.ssca$ambientSwirls(), LivingEntity.containsOnlyAmbientEffects(visible));
    }
}
