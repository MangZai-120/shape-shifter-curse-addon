package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailBladeItem;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentTarget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(EnchantmentHelper.class)
abstract class TailBladeEnchantingMixin {
    @WrapOperation(method = "getPossibleEntries", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentTarget;isAcceptableItem(Lnet/minecraft/item/Item;)Z"))
    private static boolean ssca$tailWeaponOffer(EnchantmentTarget target, Item item, Operation<Boolean> accepts,
                                                 @Local Enchantment enchantment) {
        if (BoughTailBladeItem.rejects(item, enchantment)) return false;
        return accepts.call(target, item instanceof BoughTailWeaponItem ? Items.IRON_SWORD : item);
    }

    @ModifyVariable(method = "set", at = @At("HEAD"), argsOnly = true)
    private static Map<Enchantment, Integer> ssca$allowedTailEnchantments(Map<Enchantment, Integer> offered,
                                                                          @Local(argsOnly = true) ItemStack target) {
        return BoughTailBladeItem.allowedEnchantments(target, offered);
    }

    // A stack edited directly via NBT must not grant the banned level during a hit.
    @Inject(method = "getLevel", at = @At("HEAD"), cancellable = true)
    private static void ssca$tailSpearLevel(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (BoughTailBladeItem.rejects(stack.getItem(), enchantment)) cir.setReturnValue(0);
    }
}
