package net.jackcooper.shapeShifterCurseAddon.compat.rei;

import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.plugin.common.displays.DefaultSmithingDisplay;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultShapelessDisplay;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscGridClickTransfer;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscTransferPlan.Outcome;
import net.jackcooper.shapeShifterCurseAddon.compat.rei.SSCA_REIPlugin.BrewingDisplay;
import net.jackcooper.shapeShifterCurseAddon.screen.EnergyBottlerScreenHandler;
import net.minecraft.recipe.SmithingTransformRecipe;
import net.minecraft.screen.BrewingStandScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.SmithingScreenHandler;
import net.onixary.shapeShifterCurseFabric.custom_ui.AltarCraftUIHandler;

/** Restrict native displays by recipe ID. Other datapacks may craft the same output differently. */
public final class SscSpecialRecipeTransferHandler implements TransferHandler {
    @Override public double getPriority() { return 50; }
    @Override public ApplicabilityResult checkApplicable(Context context) {
        var display = context.getDisplay();
        var menu = context.getMenu();
        boolean supported = display instanceof SscSpecialCraftingDisplay crafting && SscGridClickTransfer.supports(menu, crafting.recipe())
                || display instanceof AltarDisplay && menu instanceof AltarCraftUIHandler
                || display instanceof SscProcessingDisplay && menu instanceof EnergyBottlerScreenHandler
                || display instanceof BrewingDisplay && menu instanceof BrewingStandScreenHandler
                || display instanceof DefaultSmithingDisplay && menu instanceof SmithingScreenHandler
                    && display.getDisplayLocation().filter(id -> id.getNamespace().equals("ssc_addon")).isPresent()
                // REI 12.1.785 computes a width of three for three shapeless inputs in a 2x2 menu.
                || display instanceof DefaultShapelessDisplay shapeless && menu instanceof PlayerScreenHandler
                    && shapeless.getOptionalRecipe().filter(recipe -> recipe.getId().getNamespace().equals("ssc_addon")
                        && recipe.getIngredients().size() == 3).isPresent();
        return supported ? ApplicabilityResult.createApplicable() : ApplicabilityResult.createNotApplicable();
    }
    @Override public Result handle(Context context) {
        var display = context.getDisplay();
        var menu = context.getMenu();
        boolean checkOnly = !context.isActuallyCrafting();
        Outcome outcome;
        if (display instanceof SscSpecialCraftingDisplay crafting) {
            outcome = SscGridClickTransfer.transfer(menu, crafting.recipe(), checkOnly);
        } else if (display instanceof AltarDisplay altar && menu instanceof AltarCraftUIHandler handler) {
            outcome = SscGridClickTransfer.transfer(handler, altar.recipe(), checkOnly);
        } else if (display instanceof SscProcessingDisplay && menu instanceof EnergyBottlerScreenHandler handler) {
            outcome = SscGridClickTransfer.transferBottle(handler, checkOnly);
        } else if (display instanceof BrewingDisplay brew && menu instanceof BrewingStandScreenHandler stand) {
            outcome = SscGridClickTransfer.brew(stand, brew.recipe.input(), brew.recipe.ingredient(), checkOnly);
        } else if (display instanceof DefaultSmithingDisplay smithing && menu instanceof SmithingScreenHandler smith) {
            var world = context.getMinecraft().world;
            if (world == null) return Result.createNotApplicable();
            var recipe = smithing.getDisplayLocation().flatMap(world.getRecipeManager()::get);
            if (!(recipe.orElse(null) instanceof SmithingTransformRecipe transform)) return Result.createNotApplicable();
            outcome = SscGridClickTransfer.transfer(smith, transform, checkOnly);
        } else if (display instanceof DefaultShapelessDisplay shapeless && menu instanceof PlayerScreenHandler player) {
            outcome = SscGridClickTransfer.transfer(player, shapeless.getOptionalRecipe().orElseThrow(), checkOnly);
        } else return Result.createNotApplicable();
        if (outcome == Outcome.SUCCESS) {
            if (context.isActuallyCrafting()) context.getMinecraft().setScreen(context.getContainerScreen());
            return Result.createSuccessful();
        }
        // A generic recipe-book handler would retry by raw item ID, losing level, potion or owner checks.
        return Result.createFailed(outcome.error()).blocksFurtherHandling();
    }
}
