package net.jackcooper.shapeShifterCurseAddon.recipe;

import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.item.PortableMoisturizerItem;

public class RefillMoisturizerRecipe extends SpecialCraftingRecipe {

	public RefillMoisturizerRecipe(Identifier id, CraftingRecipeCategory category) {
		super(id, category);
	}

	@Override
	public boolean matches(RecipeInputInventory inventory, World world) {
		boolean hasMoisturizer = false;
		boolean hasBucket = false;

		for (int i = 0; i < inventory.size(); ++i) {
			ItemStack stack = inventory.getStack(i);
			if (!stack.isEmpty()) {
				if (stack.getItem() == RegAddonItems.PORTABLE_MOISTURIZER && !hasMoisturizer) {
					hasMoisturizer = true;
				} else if (stack.getItem() == Items.AXOLOTL_BUCKET && !hasBucket) {
					hasBucket = true;
				} else {
					return false;
				}
			}
		}
		return hasMoisturizer && hasBucket;
	}

	@Override
	public ItemStack craft(RecipeInputInventory inventory, DynamicRegistryManager registryManager) {
		ItemStack moisturizer = ItemStack.EMPTY;

		// Find input moisturizer to copy NBT if needed (though we reset charge anyway)
		// We might want to preserve "Active" state? Or reset it?
		// Let's create a fresh one with max charge.

		// Actually, we should probably output a copy of the input moisturizer but with full charge.
		for (int i = 0; i < inventory.size(); ++i) {
			ItemStack stack = inventory.getStack(i);
			if (stack.getItem() == RegAddonItems.PORTABLE_MOISTURIZER) {
				moisturizer = stack.copy();
				break;
			}
		}

		if (!moisturizer.isEmpty()) {
			moisturizer.setCount(1);
			// 按当前等级上限充满使用时间
			PortableMoisturizerItem.setFullCharge(moisturizer);
			return moisturizer;
		}

		return ItemStack.EMPTY;
	}

	@Override
	public boolean fits(int width, int height) {
		return width * height >= 2;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return RegAddonRecipeSerializers.REFILL_MOISTURIZER_SERIALIZER;
	}
}
