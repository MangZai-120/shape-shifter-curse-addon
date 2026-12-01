package net.jackcooper.shapeShifterCurseAddon.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.items.accessory.AccessoryItem;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.util.Identifier;

/**
 * 毒液腺体（跳蛛专属头部饰品，jackcooper）。
 * <p><b>加强</b>：跳蛛施加的中毒效果等级 +1（毒牙/跳杀/毒液技能全部生效）。
 * <b>削弱</b>：中毒持续时间缩短至正常的 70%。</p>
 * <p>数值逻辑在施加侧（{@code VenomSkillManager} / {@code JumpKillManager} / 毒牙 power）：
 * 施加前经 {@link #ampBonus} / {@link #durationScale} 查询佩戴状态。</p>
 *
 * <p>获取途径：废弃矿井（矿车箱子）15% + 地牢 10%。</p>
 */
public class VenomGlandItem extends AccessoryItem {

	/** 中毒持续时间缩放（70%）。 */
	public static final float DURATION_SCALE = 0.7f;

	/** 废弃矿井（矿车箱子）战利品表 id。 */
	private static final Identifier MINESHAFT_LOOT =
			new Identifier("minecraft", "chests/abandoned_mineshaft");

	/** 地牢（怪物房间）战利品表 id。 */
	private static final Identifier DUNGEON_LOOT =
			new Identifier("minecraft", "chests/simple_dungeon");

	public VenomGlandItem(Settings settings) {
		super(settings);
	}

	/**
	 * 注册毒液腺体到废弃矿井 / 地牢战利品表（矿井 15% + 地牢 10%，与蛛类栖息地契合）。
	 */
	public static void registerLootTable() {
		LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
			float chance;
			if (MINESHAFT_LOOT.equals(id)) {
				chance = 0.15F;
			} else if (DUNGEON_LOOT.equals(id)) {
				chance = 0.10F;
			} else {
				return;
			}
			tableBuilder.pool(LootPool.builder()
					.rolls(ConstantLootNumberProvider.create(1.0F))
					.conditionally(RandomChanceLootCondition.builder(chance))
					.with(ItemEntry.builder(SscAddon.VENOM_GLAND)));
		});
	}

	/** 佩戴者是否正戴着毒液腺体（框架无关检测：SSC 抽象层 + Curios 反射兜底，统一走 TrinketUtils.isWearingAuto）。 */
	public static boolean isWearingBy(LivingEntity entity) {
		return TrinketUtils.isWearingAuto(entity, SscAddon.VENOM_GLAND);
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("item.ssc_addon.venom_gland.tooltip_1").formatted(Formatting.DARK_GREEN));
		tooltip.add(Text.translatable("item.ssc_addon.venom_gland.tooltip_2").formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("item.ssc_addon.venom_gland.tooltip_exclusive").formatted(Formatting.LIGHT_PURPLE));
		super.appendTooltip(stack, world, tooltip, context);
	}
}
