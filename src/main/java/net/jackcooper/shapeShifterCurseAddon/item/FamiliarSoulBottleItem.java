package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSoul;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class FamiliarSoulBottleItem extends Item {
    public FamiliarSoulBottleItem(Settings settings) { super(settings); }

    @Override public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> lines, TooltipContext context) {
        if (FamiliarSoul.id(stack) == null) return;
        String name = FamiliarSoul.name(stack);
        lines.add((name.isEmpty() ? Text.translatable(getTranslationKey() + ".unnamed")
                : Text.translatable(getTranslationKey() + ".named", name)).formatted(Formatting.GRAY));
    }
}
