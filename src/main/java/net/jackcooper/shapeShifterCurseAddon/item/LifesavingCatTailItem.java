package net.jackcooper.shapeShifterCurseAddon.item;

import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.minecraft.loot.condition.RandomChanceLootCondition;

public class LifesavingCatTailItem extends CooldownAccessoryItem {

	public static final int MAX_COOLDOWN = 3600;

	public LifesavingCatTailItem(Settings settings) {
		super(settings, MAX_COOLDOWN);
	}

	public static void registerLootTable() {
		LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
			// Add Lifesaving Cat Tail to Cat drops (1% chance)
			if (id.equals(new Identifier("minecraft", "entities/cat"))) {
				LootPool.Builder poolBuilder = LootPool.builder()
						.rolls(ConstantLootNumberProvider.create(1.0f))
						.conditionally(RandomChanceLootCondition.builder(0.01f))
						.with(ItemEntry.builder(SscAddon.LIFESAVING_CAT_TAIL));
				tableBuilder.pool(poolBuilder);
			}
		});
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return false;
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("item.ssc_addon.lifesaving_cat_tail.tooltip.2").formatted(Formatting.BLUE));

		tooltip.add(cooldownStatus("item.ssc_addon.lifesaving_cat_tail"));

		tooltip.add(Text.translatable("item.ssc_addon.lifesaving_cat_tail.tooltip.exclusive").formatted(Formatting.LIGHT_PURPLE));
		super.appendTooltip(stack, world, tooltip, context);
	}
}
