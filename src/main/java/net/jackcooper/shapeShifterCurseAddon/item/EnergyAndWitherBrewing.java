package net.jackcooper.shapeShifterCurseAddon.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.jetbrains.annotations.Nullable;

/** 能量和凋零药水共用普通瓶、喷溅瓶、滞留瓶三种酿造形态。 */
public final class EnergyAndWitherBrewing {
    private EnergyAndWitherBrewing() {}

    public static boolean isBottle(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof InfiniteEnergyPotionItem
                || item instanceof WitherPotionItem
                || item instanceof UniversalEnergyPotionItem;
    }

    public static @Nullable Item output(ItemStack input, ItemStack ingredient) {
        if (input == null || input.isEmpty() || ingredient == null || ingredient.isEmpty()) return null;
        if (ingredient.isOf(Items.GUNPOWDER)) {
            if (input.isOf(RegAddonItems.INFINITE_ENERGY_POTION)) return RegAddonItems.INFINITE_ENERGY_POTION_SPLASH;
            if (input.isOf(RegAddonItems.WITHER_POTION)) return RegAddonItems.WITHER_POTION_SPLASH;
            if (input.isOf(RegAddonItems.UNIVERSAL_ENERGY_POTION)) return RegAddonItems.UNIVERSAL_ENERGY_POTION_SPLASH;
        } else if (ingredient.isOf(Items.DRAGON_BREATH)) {
            if (input.isOf(RegAddonItems.INFINITE_ENERGY_POTION_SPLASH)) return RegAddonItems.INFINITE_ENERGY_POTION_LINGERING;
            if (input.isOf(RegAddonItems.WITHER_POTION_SPLASH)) return RegAddonItems.WITHER_POTION_LINGERING;
            if (input.isOf(RegAddonItems.UNIVERSAL_ENERGY_POTION_SPLASH)) return RegAddonItems.UNIVERSAL_ENERGY_POTION_LINGERING;
        }
        return null;
    }
}
