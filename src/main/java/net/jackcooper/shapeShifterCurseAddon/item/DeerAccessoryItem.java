package net.jackcooper.shapeShifterCurseAddon.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.items.accessory.AccessoryItem;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Deer skills read effective accessories at the action that benefits from them. */
final class DeerAccessoryItem extends AccessoryItem {
    private final Formatting accent;

    DeerAccessoryItem(Formatting accent) {
        super(new Settings().maxCount(1).fireproof());
        this.accent = accent;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        String key = getTranslationKey();
        tooltip.add(Text.translatable(key + ".tooltip_1").formatted(accent));
        tooltip.add(Text.translatable(key + ".tooltip_2").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable(key + ".tooltip_exclusive").formatted(Formatting.LIGHT_PURPLE));
        super.appendTooltip(stack, world, tooltip, context);
    }
}
