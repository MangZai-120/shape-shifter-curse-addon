package net.jackcooper.shapeShifterCurseAddon.item;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.loot.ChestLootPools;
import net.jackcooper.shapeShifterCurseAddon.util.EquippedTracker;
import net.minecraft.loot.LootTables;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;

/**
 * 枯沙指环 - SP金沙岚专属饰品（戒指槽）
 * 效果：侵蚀烙印的被动爆发与引爆伤害上限提高30%（20 → 26）
 * 获取途径：沙漠神殿战利品箱，15%概率
 */
public class WitheredSandRingItem extends FormAccessoryItem.Tracked {

	/** 服务端装备状态追踪（统一 EquippedTracker） */
	private static final EquippedTracker TRACKER = new EquippedTracker();

	public WitheredSandRingItem(Settings settings) {
		super(settings, TRACKER,
				new Line(".tooltip_1", Formatting.GOLD),
				new Line(".tooltip_2", Formatting.GRAY));
	}

	/**
	 * 注册到沙漠神殿战利品表（15%概率，1个）
	 */
	public static void registerLootTable() {
		ChestLootPools.register(SscAddon.WITHERED_SAND_RING, 0.15F, LootTables.DESERT_PYRAMID_CHEST);
	}

	/**
	 * 检查玩家是否装备了枯沙指环（基于tick回调追踪，比isEquipped API更可靠）
	 */
	public static boolean isEquippedBy(ServerPlayerEntity player) {
		return TRACKER.isEquippedBy(player);
	}

	/** 清理玩家数据（退出/切换形态时调用） */
	public static void clearPlayer(UUID uuid) {
		TRACKER.remove(uuid);
	}
}
