package net.jackcooper.shapeShifterCurseAddon.item;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.loot.ChestLootPools;
import net.jackcooper.shapeShifterCurseAddon.util.EquippedTracker;
import net.minecraft.loot.LootTables;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;

/**
 * 蚀沙棱晶 - SP金沙岚专属饰品（项链槽）
 * 效果：引爆/被动爆发时，主目标承受60%伤害，40%伤害扩散给周围5格内其它目标，并给4格内目标额外叠1层烙印
 * 副作用：烙印叠加冷却从1秒变为1.3秒
 * 获取途径：沙漠神殿战利品箱，15%概率
 */
public class ErosionSandPrismItem extends FormAccessoryItem.Tracked {

	/** 服务端装备状态追踪（统一 EquippedTracker） */
	private static final EquippedTracker TRACKER = new EquippedTracker();

	public ErosionSandPrismItem(Settings settings) {
		super(settings, TRACKER,
				new Line(".tooltip_1", Formatting.GOLD),
				new Line(".tooltip_2", Formatting.GRAY),
				new Line(".tooltip_3", Formatting.RED));
	}

	/**
	 * 注册到沙漠神殿战利品表（15%概率，1个）
	 */
	public static void registerLootTable() {
		ChestLootPools.register(SscAddon.EROSION_SAND_PRISM, 0.15F, LootTables.DESERT_PYRAMID_CHEST);
	}

	/**
	 * 检查玩家是否装备了蚀沙棱晶（基于tick回调追踪，比isEquipped API更可靠）
	 */
	public static boolean isEquippedBy(ServerPlayerEntity player) {
		return TRACKER.isEquippedBy(player);
	}

	/** 清理玩家数据（退出/切换形态时调用） */
	public static void clearPlayer(UUID uuid) {
		TRACKER.remove(uuid);
	}
}
