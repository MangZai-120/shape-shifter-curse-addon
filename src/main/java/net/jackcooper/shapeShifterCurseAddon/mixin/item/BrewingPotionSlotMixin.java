package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.item.EnergyAndWitherBrewing;
import net.jackcooper.shapeShifterCurseAddon.item.MoonDustBrewing;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.screen.BrewingStandScreenHandler$PotionSlot")
public abstract class BrewingPotionSlotMixin {

    @Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private static void ssca$allowAddonBottle(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (EnergyAndWitherBrewing.isBottle(stack) || MoonDustBrewing.isBottle(stack)) {
            cir.setReturnValue(true);
        }
    }
}

