package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEatingStack;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons.Launch;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWoodFood;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailBladeItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.*;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class BoughItemStackMixin implements BoughEatingStack {
    @Inject(method = "addEnchantment", at = @At("HEAD"), cancellable = true)
    private void ssca$tailSpearEnchantment(Enchantment enchantment, int level, CallbackInfo ci) {
        if (BoughTailBladeItem.rejects(((ItemStack)(Object)this).getItem(), enchantment)) ci.cancel();
    }

    @Unique private int ssca$eatingTicks;
    @Override public int ssca$eatingTicks() { return ssca$eatingTicks; }
    @Override public void ssca$setEatingTicks(int ticks) { ssca$eatingTicks = ticks; }

    @WrapOperation(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/Item;use(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Hand;)Lnet/minecraft/util/TypedActionResult;"))
    private TypedActionResult<ItemStack> ssca$use(Item item, World world, PlayerEntity player, Hand hand,
                                                  Operation<TypedActionResult<ItemStack>> vanilla) {
        ItemStack stack = (ItemStack)(Object)this;
        boolean woodDiet = BoughWoodFood.appliesTo(player);
        if (woodDiet && (stack.isFood() || stack.getUseAction() == UseAction.EAT)) {
            return BoughWoodFood.canEatAtTarget(player) && BoughWoodFood.start(player, hand)
                    ? TypedActionResult.consume(stack) : TypedActionResult.fail(stack);
        }
        Launch previous = BoughWeapons.beginLaunch(player, stack);
        TypedActionResult<ItemStack> result;
        try { result = vanilla.call(item, world, player, hand); }
        finally { BoughWeapons.endLaunch(previous); }
        if (!result.getResult().isAccepted() && woodDiet && BoughWoodFood.canEatAtTarget(player)
                && BoughWoodFood.start(player, hand)) return TypedActionResult.consume(stack);
        return result;
    }

    @WrapOperation(method = "onStoppedUsing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/Item;onStoppedUsing(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;Lnet/minecraft/entity/LivingEntity;I)V"))
    private void ssca$release(Item item, ItemStack stack, World world, LivingEntity user, int left, Operation<Void> vanilla) {
        if (ssca$eatingTicks > 0) return;
        Launch previous = BoughWeapons.beginLaunch(user, stack);
        try { vanilla.call(item, stack, world, user, left); }
        finally { BoughWeapons.endLaunch(previous); }
    }

    @Inject(method = "useOnBlock", at = @At("RETURN"), cancellable = true)
    private void ssca$eatAfterFailedPlacement(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        PlayerEntity player = context.getPlayer();
        // PASS still runs Item.use (e.g. boats on water). FAIL stops vanilla's interaction chain.
        if (cir.getReturnValue() == ActionResult.FAIL && player != null && BoughWoodFood.lookingDown(player)
                && BoughWoodFood.start(player, context.getHand())) cir.setReturnValue(ActionResult.CONSUME);
    }

    @Inject(method = "getMaxUseTime", at = @At("HEAD"), cancellable = true)
    private void ssca$duration(CallbackInfoReturnable<Integer> cir) {
        if (ssca$eatingTicks > 0) cir.setReturnValue(ssca$eatingTicks);
    }

    @Inject(method = "getUseAction", at = @At("HEAD"), cancellable = true)
    private void ssca$action(CallbackInfoReturnable<UseAction> cir) {
        if (ssca$eatingTicks > 0) cir.setReturnValue(UseAction.EAT);
    }

    @Inject(method = "finishUsing", at = @At("HEAD"), cancellable = true)
    private void ssca$finish(World world, LivingEntity user, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack stack = (ItemStack)(Object)this;
        if (ssca$eatingTicks > 0) {
            if (user instanceof ServerPlayerEntity player) BoughWoodFood.finish(player, stack);
            ssca$eatingTicks = 0;
            cir.setReturnValue(stack);
        } else if (user instanceof PlayerEntity player && BoughWoodFood.appliesTo(player)
                && (stack.isFood() || stack.getUseAction() == UseAction.EAT)) {
            cir.setReturnValue(stack);
        }
    }
}
