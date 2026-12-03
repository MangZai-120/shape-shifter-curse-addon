package net.jackcooper.shapeShifterCurseAddon.recipe;

import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSoul;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSouls;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public final class FamiliarSoulRecipe extends SpecialCraftingRecipe {
    private static final TagKey<Item> MEATS = TagKey.of(RegistryKeys.ITEM, new Identifier("ssc_addon", "familiar_meats"));
    private final boolean meatball;

    public FamiliarSoulRecipe(Identifier id, CraftingRecipeCategory category, boolean meatball) {
        super(id, category);
        this.meatball = meatball;
    }

    public boolean makesMeatball() { return meatball; }

    public static List<ItemStack> meatOptions() {
        return Arrays.stream(Ingredient.fromTag(MEATS).getMatchingStacks()).filter(FamiliarSoulRecipe::meat).toList();
    }

    private static boolean meat(ItemStack stack) {
        return stack.isIn(MEATS) && !stack.isOf(Items.ROTTEN_FLESH) && !stack.isIn(ItemTags.FISHES);
    }

    private ItemStack ingredient(RecipeInputInventory input) {
        if (meatball) {
            if (input.getWidth() != 3 || input.getHeight() != 3 || !input.getStack(4).isOf(RegAddonItems.FAMILIAR_SOUL_BOTTLE))
                return ItemStack.EMPTY;
            for (int i = 0; i < 9; i++) if (i != 4 && !meat(input.getStack(i))) return ItemStack.EMPTY;
            return input.getStack(4);
        }
        ItemStack soul = ItemStack.EMPTY;
        boolean compass = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getStack(i);
            if (stack.isEmpty()) continue;
            if (stack.isOf(RegAddonItems.FAMILIAR_SOUL) && soul.isEmpty()) soul = stack;
            else if (stack.isOf(Items.COMPASS) && !compass) compass = true;
            else return ItemStack.EMPTY;
        }
        return compass ? soul : ItemStack.EMPTY;
    }

    @Override public boolean matches(RecipeInputInventory input, World world) {
        ItemStack soul = ingredient(input);
        UUID ownerId = FamiliarSoul.owner(soul);
        if (ownerId == null || FamiliarSoul.id(soul) == null) return false;
        if (!meatball || !(world instanceof ServerWorld server)) return true;
        ServerPlayerEntity owner = server.getServer().getPlayerManager().getPlayer(ownerId);
        // Both vanilla grids expose the actual input inventory through their player's public slots.
        return owner != null && owner.getWorld() == server && !owner.isSpectator()
                && owner.currentScreenHandler.slots.stream().anyMatch(slot -> slot.inventory == input)
                && FamiliarSouls.get(server).mayCraftMeatball(owner, soul);
    }

    @Override public ItemStack craft(RecipeInputInventory input, DynamicRegistryManager registries) {
        return FamiliarSoul.changeItem(ingredient(input), meatball ? RegAddonItems.FAMILIAR_MEATBALL : RegAddonItems.SOUL_COMPASS);
    }
    @Override public boolean fits(int width, int height) { return meatball ? width == 3 && height == 3 : width * height >= 2; }
    @Override public RecipeSerializer<?> getSerializer() {
        return meatball ? RegAddonRecipeSerializers.FAMILIAR_MEATBALL : RegAddonRecipeSerializers.SOUL_COMPASS;
    }
}
