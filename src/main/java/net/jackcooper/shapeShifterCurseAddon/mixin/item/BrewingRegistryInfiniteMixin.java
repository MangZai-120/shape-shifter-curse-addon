package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.item.EnergyAndWitherBrewing;
import net.jackcooper.shapeShifterCurseAddon.item.MoonDustBrewing;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.BrewingRecipeRegistry;
import net.onixary.shapeShifterCurseFabric.items.RegCustomItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BrewingRecipeRegistry.class)
public abstract class BrewingRegistryInfiniteMixin {

    @Inject(method = "isValidIngredient", at = @At("HEAD"), cancellable = true)
    private static void ssca$allowMoonDustIngredient(ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (ingredient.isOf(RegCustomItem.UNTREATED_MOONDUST)) cir.setReturnValue(true);
    }

    @Inject(method = "hasRecipe(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void ssca$hasAddonRecipe(ItemStack input, ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (EnergyAndWitherBrewing.output(input, ingredient) != null || MoonDustBrewing.output(input, ingredient) != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "craft(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Lnet/minecraft/item/ItemStack;",
            at = @At("HEAD"), cancellable = true)
    private static void ssca$craftAddonRecipe(ItemStack ingredient, ItemStack input, CallbackInfoReturnable<ItemStack> cir) {
        Item output = EnergyAndWitherBrewing.output(input, ingredient);
        if (output != null) {
            cir.setReturnValue(new ItemStack(output));
            return;
        }
        Item moonDustOutput = MoonDustBrewing.output(input, ingredient);
        if (moonDustOutput != null) cir.setReturnValue(MoonDustBrewing.craft(input, moonDustOutput));
    }
}


