package net.jackcooper.shapeShifterCurseAddon.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.recipe.RecipeMatcher;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.recipes.altar.AltarShapedRecipe;

public final class MoonRingAltarRecipe extends AltarShapedRecipe {
    private MoonRingAltarRecipe(AltarShapedRecipe pattern) {
        super(pattern.id, pattern.width, pattern.height, pattern.input, pattern.catalyst, pattern.output,
                pattern.recipeTime, pattern.fuelCostPerTick, pattern.requireAdvancement);
        if (width != 3 || height != 3) {
            throw new JsonSyntaxException("Moon ring altar recipe " + id + " requires a 3x3 pattern");
        }
    }

    @Override
    public boolean matches(SidedInventory inventory, World world) {
        if (catalyst != null && !catalyst.test(inventory.getStack(9))) {
            return false;
        }
        RecipeMatcher materials = new RecipeMatcher();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getStack(slot);
            // In a 3x3 grid the corners and center have even indices. Only the four edges may swap.
            if (slot % 2 == 0 && !input.get(slot).test(stack)) {
                return false;
            }
            materials.addInput(stack, 1);
        }
        return materials.match(this, null);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RegAddonRecipeSerializers.MOON_RING_ALTAR;
    }

    public static final class Serializer extends AltarShapedRecipe.Serializer {
        @Override
        public MoonRingAltarRecipe read(Identifier id, JsonObject json) {
            return new MoonRingAltarRecipe(super.read(id, json));
        }

        @Override
        public MoonRingAltarRecipe read(Identifier id, PacketByteBuf buffer) {
            return new MoonRingAltarRecipe(super.read(id, buffer));
        }
    }
}
