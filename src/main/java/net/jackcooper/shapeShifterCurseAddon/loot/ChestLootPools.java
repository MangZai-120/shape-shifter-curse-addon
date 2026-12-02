package net.jackcooper.shapeShifterCurseAddon.loot;

import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.EmptyEntry;
import net.minecraft.loot.entry.LeafEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.util.math.MathHelper;

public final class ChestLootPools {
	private ChestLootPools() {
	}

	public static LootPool.Builder singleItem(LeafEntry.Builder<?> item, float chance) {
		// nextFloat() 有 2^24 个等概率结果。保留原 random_chance 判定的精度，也支持故事书配置的小数。
		int outcomes = 1 << 24;
		int hits = MathHelper.clamp(MathHelper.ceil(chance * outcomes), 0, outcomes);
		LootPool.Builder pool = LootPool.builder().rolls(ConstantLootNumberProvider.create(1));
		if (hits > 0) {
			pool.with(item.weight(hits));
		}
		if (hits < outcomes) {
			pool.with(EmptyEntry.builder().weight(outcomes - hits));
		}
		return pool;
	}
}
