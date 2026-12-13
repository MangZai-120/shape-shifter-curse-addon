package net.jackcooper.shapeShifterCurseAddon.mixin.compat;

import com.llamalad7.mixinextras.sugar.Local;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.jackcooper.shapeShifterCurseAddon.compat.jei.SscClickTransferHandler;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscTransferPlan.Outcome;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI keeps just one handler per menu/category. Leave the registered handler intact for all other recipes. */
@Pseudo
@Mixin(targets = "mezz.jei.library.transfer.BasicRecipeTransferHandler", remap = false)
public abstract class JeiRecipeTransferMixin {
    @Shadow @Final private IRecipeTransferHandlerHelper handlerHelper;

    // JEI 15.20 checks the connection in transferRecipe, newer versions in transferRecipeInternal.
    @Inject(method = {"transferRecipe", "transferRecipeInternal"}, at = @At(value = "INVOKE", remap = false,
            target = "Lmezz/jei/common/network/IConnectionToServer;isJeiOnServer()Z"),
            cancellable = true, remap = false, require = 0)
    private void ssca$transferInputs(CallbackInfoReturnable<IRecipeTransferError> cir,
                                     @Local(argsOnly = true) ScreenHandler menu,
                                     @Local(argsOnly = true, index = 2) Object recipe,
                                     @Local(argsOnly = true, ordinal = 1) boolean doTransfer) {
        Outcome outcome = SscClickTransferHandler.transferVanilla(menu, recipe, !doTransfer);
        if (outcome != null) {
            cir.setReturnValue(outcome == Outcome.SUCCESS ? null : handlerHelper.createUserErrorWithTooltip(outcome.error()));
        }
    }
}
