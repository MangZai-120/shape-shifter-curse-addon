package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughAttunement;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons;
import net.jackcooper.shapeShifterCurseAddon.ability.DeerSkills;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

@Mixin(PlayerEntity.class)
abstract class BoughMeleeMixin {
    @Inject(method = "getAttackCooldownProgressPerTick", at = @At("HEAD"), cancellable = true)
    private void ssca$boughCharge(CallbackInfoReturnable<Float> cir) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (BoughStance.hasTailAttack(player)) cir.setReturnValue(BoughStance.chargeTicks(player));
    }

    @ModifyReturnValue(method = "getAttackCooldownProgressPerTick", at = @At("RETURN"))
    private float ssca$weaponRecovery(float original) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (!BoughStance.hasTailAttack(player) && BoughWeapons.penalized(player, player.getMainHandStack())) {
            return original * 1.2f;
        }
        return original;
    }

    @Inject(method = "getAttackCooldownProgress", at = @At("HEAD"), cancellable = true)
    private void ssca$refreshedThrust(float baseTime, CallbackInfoReturnable<Float> cir) {
        if (BoughStance.thrustReady((PlayerEntity)(Object)this)) cir.setReturnValue(1f);
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;getAttackCooldownProgress(F)F"))
    private float ssca$tailSwordCharge(float ordinaryCharge) {
        return BoughStance.swordContactCharge((PlayerEntity)(Object)this, ordinaryCharge);
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;getNonSpectatingEntities(Ljava/lang/Class;Lnet/minecraft/util/math/Box;)Ljava/util/List;"))
    private List<LivingEntity> ssca$tailSwordSweep(List<LivingEntity> nearby) {
        return BoughStance.swordSweepTargets((PlayerEntity)(Object)this, nearby);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void ssca$windUpTail(Entity target, CallbackInfo ci, @Share("tailDamage") LocalFloatRef damage) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (!BoughStance.hasTailAttack(player)
                || !(target instanceof LivingEntity) && !BoughWeapons.hasArmedTail(player)) return;
        damage.set(BoughStance.impactDamage(player, target));
        if (damage.get() > 0) return;
        if (player instanceof ServerPlayerEntity serverPlayer) BoughStance.beginAttack(serverPlayer, target.getId());
        ci.cancel();
    }

    @WrapWithCondition(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;resetLastAttackedTicks()V"))
    private boolean ssca$keepWindUpCooldown(PlayerEntity player, @Share("tailDamage") LocalFloatRef damage) {
        return damage.get() == 0;
    }

    @WrapWithCondition(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;playSound(Lnet/minecraft/entity/player/PlayerEntity;DDDLnet/minecraft/sound/SoundEvent;Lnet/minecraft/sound/SoundCategory;FF)V"))
    private boolean ssca$vanillaAttackSound(World world, PlayerEntity except, double x, double y, double z,
                                            SoundEvent sound, SoundCategory category, float volume, float pitch) {
        return !BoughStance.hasTailAttack((PlayerEntity) (Object) this);
    }

    // Vanilla's fire aspect, knockback, looting and postHit resolve the attacker's main-hand equipment.
    // Expose the actual equipped blade for this contact only; the player's inventory is never swapped.
    @Inject(method = "getEquippedStack", at = @At("HEAD"), cancellable = true)
    private void ssca$contactWeapon(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> cir) {
        if (slot == EquipmentSlot.MAINHAND) {
            ItemStack blade = BoughStance.contactAccessory((PlayerEntity)(Object)this);
            if (blade != null) cir.setReturnValue(blade);
        }
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;getAttributeValue(Lnet/minecraft/entity/attribute/EntityAttribute;)D", ordinal = 0))
    private double ssca$bladeAttackAttribute(double ordinary, @Share("tailDamage") LocalFloatRef damage) {
        if (damage.get() <= 0) return ordinary;
        Item weapon = ((PlayerEntity)(Object)this).getMainHandStack().getItem();
        return weapon instanceof BoughTailWeaponItem tail ? tail.bonusDamage : ordinary;
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentHelper;getAttackDamage(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/EntityGroup;)F"))
    private float ssca$rememberEnchantment(float bonus, @Share("tailEnchant") LocalFloatRef enchant) {
        enchant.set(bonus);
        return bonus;
    }

    // Vanilla checks the item type, Forge checks SWORD_SWEEP. Only the first hand read
    // feeds that decision; Forge reads the real stack again for the sweep hitbox.
    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;getStackInHand(Lnet/minecraft/util/Hand;)Lnet/minecraft/item/ItemStack;", ordinal = 0))
    private ItemStack ssca$allowBladeSweep(ItemStack stack, @Share("weakerSpearSweep") LocalBooleanRef weakerSweep) {
        if (!(stack.getItem() instanceof BoughTailWeaponItem weapon)) return stack;
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (weapon.head == BoughTailWeaponItem.Head.SPEAR) {
            if (FormUtils.getPlayerForm(player).getFormGroup() == RegPlayerForms.BASE_FORM) return stack;
            weakerSweep.set(!BoughStance.isBough(player));
            return Items.IRON_SWORD.getDefaultStack();
        }
        return BoughStance.hasTailAttack(player) ? Items.IRON_SWORD.getDefaultStack() : stack;
    }

    @WrapWithCondition(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;setStackInHand(Lnet/minecraft/util/Hand;Lnet/minecraft/item/ItemStack;)V"))
    private boolean ssca$keepHeldItemWhenBeltBladeBreaks(PlayerEntity player, Hand hand, ItemStack empty) {
        return BoughStance.contactAccessory(player) == null;
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
    private boolean ssca$physicalDamage(Entity target, DamageSource source, float original, Operation<Boolean> hit,
                                         @Share("tailDamage") LocalFloatRef damage, @Share("tailEnchant") LocalFloatRef enchant) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        boolean tail = damage.get() > 0;
        float amount;
        if (!tail) {
            amount = ssca$weaponHit(original);
        } else if (player.getMainHandStack().getItem() instanceof BoughTailWeaponItem blade) {
            amount = damage.get() + blade.bonusDamage + enchant.get();
        } else {
            amount = player.getMainHandStack().isEmpty() ? damage.get() : original + damage.get();
        }
        var impact = amount > 0 ? BoughAttunement.melee(player, target, source, tail) : null;
        if (impact != null) amount += impact.bonus();
        // This call site is the primary player strike. Skill damage can use the same damage source.
        boolean kick = amount > 0 && player instanceof ServerPlayerEntity server && target instanceof LivingEntity living
                && DeerSkills.moonKick(server, living);
        if (kick) amount += 2;
        float before = target instanceof LivingEntity living ? living.getHealth() : 0;
        boolean landed = hit.call(target, source, amount);
        if (landed && player instanceof ServerPlayerEntity server && target instanceof LivingEntity living
                && living.getHealth() < before) DeerSkills.afterMelee(server, living, kick);
        if (landed && tail && player instanceof ServerPlayerEntity server) BoughStance.confirmImpact(server, target);
        if (landed && impact != null) impact.confirm(target);
        return landed;
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
    private boolean ssca$sweepingDamage(LivingEntity nearby, DamageSource source, float amount,
                                         Operation<Boolean> hit, @Share("weakerSpearSweep") LocalBooleanRef weakerSweep) {
        float damage = ssca$weaponHit(amount);
        if (weakerSweep.get()) {
            damage -= 3f;
            if (damage <= 0f) return false;
        }
        return hit.call(nearby, source, damage);
    }

    @Unique
    private float ssca$weaponHit(float original) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        return original * BoughWeapons.handling(player, player.getMainHandStack()).damageFactor;
    }
}
