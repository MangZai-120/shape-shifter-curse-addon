package net.jackcooper.shapeShifterCurseAddon.ability;

import com.jamieswhiteshirt.reachentityattributes.ReachEntityAttributes;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class BoughWoodFood {
    public static final float MAX_WOOD_HEARTS = 24;
    private static final Identifier DIET = new Identifier("ssc_addon", "bough_diet");
    private static final TagKey<Item> BARK_BLOCKS = TagKey.of(RegistryKeys.ITEM, new Identifier("ssc_addon", "bough_bark_blocks"));
    private static final Map<RecipeManager, Map<Item, Double>> MENUS = new WeakHashMap<>();

    private BoughWoodFood() {}

    public static boolean appliesTo(PlayerEntity player) {
        return PowerTypeRegistry.contains(DIET) && PowerHolderComponent.KEY.get(player).hasPower(PowerTypeRegistry.get(DIET));
    }

    public static void copyOnRespawn(ServerPlayerEntity previous, ServerPlayerEntity current, boolean alive) {
        if (!alive) return;
        BoughFoodAccess from = (BoughFoodAccess)previous;
        BoughFoodAccess to = (BoughFoodAccess)current;
        float wood = from.ssca$woodHearts();
        // Returning from the End replaces the living player. Some mods already copy the shared pool.
        if (wood > 0) {
            float missing = Math.max(0, previous.getAbsorptionAmount() - current.getAbsorptionAmount());
            current.setAbsorptionAmount(current.getAbsorptionAmount() + Math.min(wood, missing));
            to.ssca$setWoodHearts(wood);
        }
        to.ssca$setWoodRemainder(from.ssca$woodRemainder());
    }

    public static synchronized void invalidate(RecipeManager manager) {
        MENUS.remove(manager);
    }

    // Resolve pure crafting recipes one ingredient-depth at a time. Mixed recipes cannot
    // introduce an ingredient into the menu. Divide the batch cost among all outputs.
    private static Map<Item, Double> buildMenu(World world) {
        Map<Item, Double> values = new IdentityHashMap<>();
        // Tags can overlap. Bark and planks take precedence over logs, then bamboo.
        Registries.ITEM.iterateEntries(ItemTags.BAMBOO_BLOCKS).forEach(entry -> values.put(entry.value(), 3.0));
        Registries.ITEM.iterateEntries(ItemTags.LOGS).forEach(entry -> values.put(entry.value(), 8.0));
        Registries.ITEM.iterateEntries(ItemTags.PLANKS).forEach(entry -> values.put(entry.value(), 6.0));
        Registries.ITEM.iterateEntries(BARK_BLOCKS).forEach(entry -> values.put(entry.value(), 6.0));
        values.put(Items.STICK, 3.0);
        var recipes = world.getRecipeManager().listAllOfType(RecipeType.CRAFTING);
        while (true) {
            Map<Item, Double> next = new HashMap<>();
            for (CraftingRecipe recipe : recipes) {
                if (recipe.isIgnoredInRecipeBook()) continue;
                ItemStack result = recipe.getOutput(world.getRegistryManager());
                if (result.isEmpty() || values.containsKey(result.getItem())) continue;
                double cost = 0;
                for (Ingredient ingredient : recipe.getIngredients()) {
                    if (ingredient.isEmpty()) continue;
                    double least = Double.POSITIVE_INFINITY;
                    for (ItemStack choice : ingredient.getMatchingStacks()) {
                        Double value = values.get(choice.getItem());
                        if (value != null && !choice.getItem().hasRecipeRemainder()) least = Math.min(least, value);
                    }
                    cost += least;
                    if (!Double.isFinite(cost)) break;
                }
                if (Double.isFinite(cost) && cost > 0) next.merge(result.getItem(), cost / result.getCount(), Math::min);
            }
            if (next.isEmpty()) return values;
            values.putAll(next);
        }
    }

    public static double value(World world, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.isOf(Items.BONE_MEAL)) return 12;
        Double value;
        RecipeManager manager = world.getRecipeManager();
        synchronized (BoughWoodFood.class) {
            var menu = MENUS.get(manager);
            if (menu == null) {
                menu = buildMenu(world);
                MENUS.put(manager, menu);
            }
            value = menu.get(stack.getItem());
        }
        if (value == null) return 0;
        if (stack.isDamageable()) return value * (Math.max(0, stack.getMaxDamage() - stack.getDamage()) / (double)stack.getMaxDamage());
        return value;
    }

    public static boolean canEat(PlayerEntity player, ItemStack stack) {
        return player.isAlive() && !player.isSpectator() && !stack.isEmpty() && appliesTo(player)
                && (player.getHungerManager().isNotFull() || stack.isIn(ItemTags.LOGS)
                && ((BoughFoodAccess)player).ssca$woodHearts() < MAX_WOOD_HEARTS)
                && value(player.getWorld(), stack) > 0;
    }

    public static boolean lookingDown(PlayerEntity player) {
        return player.isSneaking() && player.getPitch() >= 85;
    }

    public static boolean canEatAtTarget(PlayerEntity player) {
        if (lookingDown(player)) return true;
        double reach = ReachEntityAttributes.getReachDistance(player, player.getAbilities().creativeMode ? 5 : 4.5);
        return player.raycast(reach, 1, false).getType() == HitResult.Type.MISS;
    }

    public static boolean start(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (player.isUsingItem() || !canEat(player, stack)) return false;
        ((BoughEatingStack)(Object)stack).ssca$setEatingTicks(stack.isIn(ItemTags.LOGS) ? 48 : 32);
        player.setCurrentHand(hand);
        if (!player.isUsingItem()) ((BoughEatingStack)(Object)stack).ssca$setEatingTicks(0);
        return player.isUsingItem();
    }

    public static void finish(ServerPlayerEntity player, ItemStack stack) {
        if (!canEat(player, stack)) return;
        BoughFoodAccess store = (BoughFoodAccess)player;
        var hunger = player.getHungerManager();
        double food = value(player.getWorld(), stack);
        double sum = store.ssca$woodRemainder() + food;
        int previous = Math.max(0, Math.min(20, hunger.getFoodLevel()));
        int whole = (int)Math.min(20 - previous, Math.floor(sum + 1e-9));
        int level = previous + whole;
        hunger.setFoodLevel(level);
        store.ssca$setWoodRemainder(level == 20 ? 0 : Math.max(0, sum - whole));
        hunger.setSaturationLevel(Math.min(level, hunger.getSaturationLevel() + (float)(food * 1.2)));
        if (stack.isIn(ItemTags.LOGS)) restoreWoodHearts(player, 7);
        Criteria.CONSUME_ITEM.trigger(player, stack);
        player.incrementStat(Stats.USED.getOrCreateStat(stack.getItem()));
        player.emitGameEvent(GameEvent.EAT);
        if (!player.getAbilities().creativeMode) stack.decrement(1);
    }

    static void restoreWoodHearts(ServerPlayerEntity player, float amount) {
        BoughFoodAccess store = (BoughFoodAccess)player;
        float gain = Math.min(amount, MAX_WOOD_HEARTS - store.ssca$woodHearts());
        if (gain <= 0) return;
        player.setAbsorptionAmount(player.getAbsorptionAmount() + gain);
        store.ssca$setWoodHearts(store.ssca$woodHearts() + gain);
    }
}
