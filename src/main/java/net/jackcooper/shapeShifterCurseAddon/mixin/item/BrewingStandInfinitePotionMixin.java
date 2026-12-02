package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.item.EnergyAndWitherBrewing;
import net.jackcooper.shapeShifterCurseAddon.item.MoonDustBrewing;
import net.minecraft.block.entity.BrewingStandBlockEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 酿造台底部三个瓶槽的库存校验，用于漏斗等自动化入口。 */
@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandInfinitePotionMixin {

    @Shadow
    public abstract ItemStack getStack(int slot);

    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void ssca$allowAddonBottle(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot < 0 || slot >= 3) return;
        if (MoonDustBrewing.isBottle(stack)) {
            cir.setReturnValue(getStack(slot).isEmpty());
        } else if (EnergyAndWitherBrewing.isBottle(stack) && getStack(slot).isEmpty()) {
            cir.setReturnValue(true);
        }
    }
}

