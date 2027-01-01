package net.jackcooper.shapeShifterCurseAddon.item;

import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.jackcooper.shapeShifterCurseAddon.loot.ChestLootPools;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.items.accessory.AccessoryItem;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;

/** 寒棘项圈使普通冰刺命中时回补一格，代价是降低命中伤害、延长每格的恢复时间。 */
public class FrostSpineCollarItem extends AccessoryItem {

	/** 雪屋（igloo 楼上chest）战利品表 id。 */
	private static final Identifier IGLOO_LOOT = new Identifier("minecraft", "chests/igloo_chest");

	/** 地牢（怪物房间）战利品表 id。 */
	private static final Identifier DUNGEON_LOOT = new Identifier("minecraft", "chests/simple_dungeon");

	/** 每个空槽多等 2 秒，默认 5 秒变为 7 秒。 */
	public static final int EXTRA_RECHARGE_TICKS = 40;

	/** 普通冰锥伤害倍率（×80%）。 */
	public static final float DAMAGE_MULTIPLIER = 0.8f;

	public FrostSpineCollarItem(Settings settings) {
		super(settings);
	}

	/**
	 * 注册寒棘项圈到雪屋 / 地牢战利品表。
	 */
	public static void registerLootTable() {
		LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
			float chance;
			if (IGLOO_LOOT.equals(id)) {
				chance = 0.15F;
			} else if (DUNGEON_LOOT.equals(id)) {
				chance = 0.10F;
			} else {
				return;
			}
			tableBuilder.pool(ChestLootPools.singleItem(ItemEntry.builder(SscAddon.FROST_SPINE_COLLAR), chance));
		});
	}

	/** 佩戴者是否正戴着寒棘项圈（框架无关检测：SSC 抽象层 + Curios 反射兜底，统一走 TrinketUtils.isWearingAuto）。 */
	public static boolean isWearingBy(LivingEntity entity) {
		return TrinketUtils.isWearingAuto(entity, SscAddon.FROST_SPINE_COLLAR);
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("item.ssc_addon.frost_spine_collar.tooltip_1").formatted(Formatting.AQUA));
		tooltip.add(Text.translatable("item.ssc_addon.frost_spine_collar.tooltip_2").formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("item.ssc_addon.frost_spine_collar.tooltip_3").formatted(Formatting.RED));
		tooltip.add(Text.translatable("item.ssc_addon.frost_spine_collar.tooltip_4").formatted(Formatting.RED));
		tooltip.add(Text.translatable("item.ssc_addon.frost_spine_collar.tooltip_exclusive").formatted(Formatting.LIGHT_PURPLE));
		super.appendTooltip(stack, world, tooltip, context);
	}
}
