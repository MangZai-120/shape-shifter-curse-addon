package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailBladeItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Enchantment.class)
abstract class TailBladeAnvilMixin {
    @ModifyExpressionValue(method = "isAcceptableItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;getItem()Lnet/minecraft/item/Item;"))
    private Item ssca$tailBladeSwordEnchantments(Item item) {
        if (BoughTailBladeItem.rejects(item, (Enchantment)(Object)this)) return item;
        return item instanceof BoughTailWeaponItem ? Items.IRON_SWORD : item;
    }
}
