package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailBladeItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.screen.AnvilScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Mixin(AnvilScreenHandler.class)
abstract class TailSpearAnvilMergeMixin {
    // Creative mode skips isAcceptableItem. Filter the sacrifice before the anvil prices the merge.
    @ModifyExpressionValue(method = "updateResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentHelper;get(Lnet/minecraft/item/ItemStack;)Ljava/util/Map;", ordinal = 1))
    private Map<Enchantment, Integer> ssca$tailSpearBook(Map<Enchantment, Integer> incoming) {
        return BoughTailBladeItem.allowedEnchantments(((AnvilScreenHandler)(Object)this).getSlot(0).getStack(), incoming);
    }
}
