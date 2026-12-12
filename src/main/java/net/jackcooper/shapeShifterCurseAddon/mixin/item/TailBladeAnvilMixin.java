package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Enchantment.class)
abstract class TailBladeAnvilMixin {
    @ModifyVariable(method = "isAcceptableItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack ssca$tailBladeSwordEnchantments(ItemStack stack) {
        return BoughTailWeaponItem.enchantmentTarget(stack);
    }
}
