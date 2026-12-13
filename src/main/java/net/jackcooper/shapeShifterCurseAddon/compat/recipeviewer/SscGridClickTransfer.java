package net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer;

import net.jackcooper.shapeShifterCurseAddon.block.EnergyBottlerBlockEntity;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscTransferPlan.Outcome;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscViewerRecipes.Crafting;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSoul;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.screen.EnergyBottlerScreenHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.recipe.SmithingTransformRecipe;
import net.minecraft.screen.BrewingStandScreenHandler;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.SmithingScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.onixary.shapeShifterCurseFabric.custom_ui.AltarCraftUIHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** Shared client adapter for JEI, REI and EMI. The server processes ordinary inventory clicks. */
public final class SscGridClickTransfer {
    private SscGridClickTransfer() {}
    public static boolean supports(ScreenHandler handler, Crafting recipe) {
        return handler instanceof CraftingScreenHandler || (recipe.shapeless() && handler instanceof PlayerScreenHandler);
    }
    public static Outcome transfer(ScreenHandler handler, Crafting recipe, boolean checkOnly) {
        if (!supports(handler, recipe)) return Outcome.FAILED;
        int width = handler instanceof CraftingScreenHandler ? 3 : 2;
        return move(handler, 1, SscTransferPlan.ingredients(recipe.gridFor(width)), checkOnly);
    }

    public static Outcome transfer(PlayerScreenHandler player, ShapelessRecipe recipe, boolean checkOnly) {
        if (!recipe.fits(2, 2)) return Outcome.FAILED;
        var grid = new ArrayList<>(recipe.getIngredients());
        while (grid.size() < 4) grid.add(Ingredient.EMPTY);
        return move(player, 1, grid, checkOnly);
    }

    public static Outcome transfer(SmithingScreenHandler smith, SmithingTransformRecipe recipe, boolean checkOnly) {
        // Smithing has three inputs, followed by the result. Match the actual recipe, including tags.
        return move(smith, SmithingScreenHandler.TEMPLATE_ID,
                List.of(recipe::testTemplate, recipe::testBase, recipe::testAddition), checkOnly);
    }

    public static Outcome brew(BrewingStandScreenHandler stand, ItemStack bottle, ItemStack reagent, boolean checkOnly) {
        if (stand.getBrewTime() > 0) return Outcome.BREWING;
        Predicate<ItemStack> matchesBottle = stack -> SscViewerRecipes.matches(stack, bottle);
        var inputs = new ArrayList<Predicate<ItemStack>>(4);
        // Preserve bottles in their original positions. New bottles go into free positions before the reagent.
        int occupied = 0;
        for (int i = 0; i < 3; i++) {
            boolean present = matchesBottle.test(stand.getSlot(i).getStack());
            inputs.add(present ? matchesBottle : Ingredient.EMPTY);
            if (present) occupied++;
        }
        int available = 0;
        for (Slot slot : stand.slots) {
            if (slot.inventory instanceof PlayerInventory && slot.getIndex() < PlayerInventory.MAIN_SIZE
                    && matchesBottle.test(slot.getStack())) available += slot.getStack().getCount();
        }
        if (occupied + available == 0) return Outcome.NOT_ENOUGH;
        for (int i = 0; i < 3 && available > 0; i++) {
            if (inputs.get(i) == Ingredient.EMPTY) {
                inputs.set(i, matchesBottle);
                available--;
            }
        }
        inputs.add(stack -> SscViewerRecipes.matches(stack, reagent));
        return move(stand, 0, inputs, checkOnly);
    }

    public static Outcome transfer(AltarCraftUIHandler altar, AltarViewerRecipe recipe, boolean checkOnly) {
        // Match SSC's JEI transfer. Slot 10 burns fuel immediately and slot 11 is the result.
        var inputs = new ArrayList<>(recipe.grid());
        inputs.add(recipe.catalyst());
        return move(altar, 0, inputs, checkOnly);
    }

    public static Outcome transferBottle(EnergyBottlerScreenHandler bottler, boolean checkOnly) {
        // Inputs alternate with outputs. Leave other lines and their progress untouched.
        for (int line = 0; line < EnergyBottlerBlockEntity.LINES; line++) {
            int input = line * 2;
            if (!bottler.getSlot(input).hasStack())
                return move(bottler, input, List.of(Ingredient.ofItems(Items.GLASS_BOTTLE)), checkOnly);
        }
        return Outcome.SUCCESS;
    }

    private static Outcome move(ScreenHandler handler, int first, List<? extends Predicate<ItemStack>> required, boolean checkOnly) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.interactionManager == null || client.player.currentScreenHandler != handler)
            return Outcome.FAILED;
        var grid = handler.slots.subList(first, first + required.size());
        var inventory = handler.slots.stream().filter(slot -> slot.inventory == client.player.getInventory()
                && slot.getIndex() < PlayerInventory.MAIN_SIZE).toList();
        UUID player = client.player.getUuid();
        var plan = SscTransferPlan.create(required, grid.stream().map(Slot::getStack).toList(),
                inventory.stream().map(Slot::getStack).toList(), handler.getCursorStack(), stack -> usableBy(stack, player));
        if (plan.outcome() != Outcome.SUCCESS) return plan.outcome();
        for (int i = 0; i < grid.size(); i++) {
            ItemStack stack = plan.result().get(i);
            if (!stack.isEmpty() && !grid.get(i).canInsert(stack)) return Outcome.FAILED;
        }
        if (checkOnly) return Outcome.SUCCESS;
        for (var click : plan.clicks()) {
            Slot slot = click.slot() < grid.size() ? grid.get(click.slot()) : inventory.get(click.slot() - grid.size());
            client.interactionManager.clickSlot(handler.syncId, slot.id, click.button(), SlotActionType.PICKUP, client.player);
        }
        return handler.getCursorStack().isEmpty() ? Outcome.SUCCESS : Outcome.FAILED;
    }

    private static boolean usableBy(ItemStack stack, UUID player) {
        if (stack.isOf(RegAddonItems.FAMILIAR_SOUL_BOTTLE))
            return player.equals(FamiliarSoul.owner(stack)) && FamiliarSoul.id(stack) != null;
        if (stack.isOf(RegAddonItems.FAMILIAR_SOUL))
            return FamiliarSoul.owner(stack) != null && FamiliarSoul.id(stack) != null;
        return true;
    }
}
