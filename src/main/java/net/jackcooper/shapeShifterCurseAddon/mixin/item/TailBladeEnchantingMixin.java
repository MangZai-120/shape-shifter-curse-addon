package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EnchantmentHelper.class)
abstract class TailBladeEnchantingMixin {
    @ModifyVariable(method = "getPossibleEntries", at = @At("HEAD"), argsOnly = true)
    private static ItemStack ssca$tailWeaponOffer(ItemStack stack) {
        return BoughTailWeaponItem.enchantmentTarget(stack);
    }
}
