package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.jackcooper.shapeShifterCurseAddon.compat.DualAccessoryEquipment;
import org.jetbrains.annotations.Nullable;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.TidalOrbEntity;
import net.jackcooper.shapeShifterCurseAddon.power.BatHuntPower;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;

/**
 * 客户端每 tick 数据缓存（jackcooper，2026-09-23）：把「不逐帧变化、但被 HUD 每帧查询」
 * 的重查询收敛到每 tick 最多一次，渲染帧复用缓存值：
 * <ul>
 *   <li>佩戴魔法书 ItemStack（{@link #equippedBook()}，含 null 负缓存）——原每帧全饰品扫描 +
 *       Curios 反射链（{@link SpellcastClient#getEquippedBook} 同源复用）；</li>
 *   <li>指定饰品物品的佩戴布尔（{@link #isWearing}）——护符/吊坠等装备判定；</li>
 *   <li>寒棘狐的环绕冰锥数量和荧光幼灵的潮汐球持续时间。</li>
 * </ul>
 * 粒度为 1 tick（20 次/秒）：换装/装备变化后 HUD 最多延迟 1 tick（50ms）反映，无感；
 * 本地玩家为空/换世界时自动清空。
 */
@Environment(EnvType.CLIENT)
public final class ClientTickCache {
	private ClientTickCache() {}

	/** 缓存锚定的客户端 tick（world.getTime()）。 */
	private static long cachedTick = Long.MIN_VALUE;
	private static ClientWorld cachedWorld;
	private static ClientPlayerEntity cachedPlayer;
	@Nullable
	private static ItemStack equippedBook;
	private static boolean wearingSeaCrystal;
	private static boolean wearingBlueFire;
	private static boolean hoverCountRead;
	private static boolean launchRead;
	private static boolean batCanLaunch;
	private static int hoverThornCount;
	/** 荧光幼灵/阿澪：潮汐球拴人剩余占比（-1 无拴人球；每 tick 扫一次，避免 HUD 每帧实体盒扫描）。 */
	private static double tidalTetherFraction = -1.0;

	/** 注册 tick 刷新（客户端初始化时调用一次）。 */
	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(ClientTickCache::refresh);
	}

	private static void refresh(MinecraftClient client) {
		if (client.player == null || client.world == null) {
			invalidate();
			return;
		}
		long now = client.world.getTime();
		if (now == cachedTick && client.world == cachedWorld && client.player == cachedPlayer) return;
		cachedWorld = client.world;
		cachedPlayer = client.player;
		cachedTick = now;
		// 沿用有效槽位顺序，保留第一本魔法书的实际栈。
		equippedBook = null;
		wearingSeaCrystal = wearingBlueFire = false;
		var equipment = DualAccessoryEquipment.effective(client.player);
		for (int i = 0; i < equipment.size(); i++) {
			ItemStack stack = equipment.get(i).stack();
			if (equippedBook == null && stack.isOf(SscAddon.MOON_DUST_SPELLBOOK)) equippedBook = stack;
			if (stack.isOf(SscAddon.SEA_CRYSTAL_PENDANT)) wearingSeaCrystal = true;
			if (stack.isOf(SscAddon.BLUE_FIRE_AMULET)) wearingBlueFire = true;
		}
		// 寒棘狐数据在对应 HUD 首次读取时查询，其他形态不遍历实体。
		hoverThornCount = 0;
		hoverCountRead = false;
		launchRead = false;
		// 荧光幼灵/阿澪：潮汐球拴人剩余（仅拴人阶段；分母 = 拴人总时长，阿澪 +20% 与服务端同源）
		tidalTetherFraction = -1.0;
		// 没有球时省去整片区域遍历。有球时沿用原查询时点、空间顺序与放逐筛选。
		if (!ClientAxolotlEntities.hasTidalOrbs(client.world)) return;
		var form = client.player.getComponent(RegPlayerFormComponent.PLAYER_FORM).nowForm;
		var formId = form == null ? null : form.getFormID();
		boolean tidalForm = FormIdentifiers.AXOLOTL_FLUORESCENT.equals(formId)
				|| FormIdentifiers.AXOLOTL_ALING.equals(formId);
		if (tidalForm) {
			var orbs = client.world.getEntitiesByClass(TidalOrbEntity.class,
					client.player.getBoundingBox().expand(64.0),
					orb -> orb.isTetherActive() && orb.getTetherRemain() > 0
							&& client.player.getUuid().equals(orb.getTrackedOwnerUuid().orElse(null)));
			if (!orbs.isEmpty()) {
				var orb = orbs.get(0);
				tidalTetherFraction = Math.min(1.0, orb.getTetherRemain() / (double) orb.getTetherTotal());
			}
		}
	}

	static void invalidate() {
		cachedTick = Long.MIN_VALUE;
		cachedWorld = null;
		cachedPlayer = null;
		equippedBook = null;
		wearingSeaCrystal = wearingBlueFire = false;
		hoverCountRead = false;
		hoverThornCount = 0;
		launchRead = false;
		tidalTetherFraction = -1.0;
	}

	/** 当前佩戴的魔法书（未佩戴返回 null；本 tick 未刷新时同步兜底刷新一次）。 */
	@Nullable
	public static ItemStack equippedBook() {
		ensureFresh();
		return equippedBook;
	}

	/** 指定饰品物品是否佩戴（本 tick 未刷新时同步兜底刷新一次；未登记的物品返回 false）。 */
	public static boolean isWearing(Item item) {
		ensureFresh();
		return item == SscAddon.SEA_CRYSTAL_PENDANT && wearingSeaCrystal
				|| item == SscAddon.BLUE_FIRE_AMULET && wearingBlueFire;
	}

	/** 仅供本地冲刺 HUD 使用。吸附能力的查询结果不可替代服务端起掠判定。 */
	public static boolean canLaunchBat() {
		ensureFresh();
		if (cachedPlayer == null) return false;
		if (!launchRead) {
			batCanLaunch = BatHuntPower.canLaunch(cachedPlayer);
			launchRead = true;
		}
		return batCanLaunch;
	}

	/** 寒棘狐环绕冰锥是否存在（凝棘门槛）。 */
	public static boolean hasHoverThorn() {
		return hoverThornCount() > 0;
	}

	/** 寒棘狐环绕冰锥数量（主技能辅助栏：每根 +1/5）。 */
	public static int hoverThornCount() {
		ensureFresh();
		if (cachedPlayer != null && !hoverCountRead) {
			hoverThornCount = cachedWorld.getEntitiesByClass(FrostThornEntity.class,
					cachedPlayer.getBoundingBox().expand(3.0),
					t -> t.isHover() && cachedPlayer.getUuid().equals(t.getOwnerUuid().orElse(null))).size();
			hoverCountRead = true;
		}
		return hoverThornCount;
	}

	/** 荧光幼灵/阿澪潮汐球拴人剩余占比（1→0；无拴人球 -1）。 */
	public static double tidalTetherFraction() {
		ensureFresh();
		return tidalTetherFraction;
	}

	/** 世界时间锚已过期（如换世界后 HUD 先于 tick 回调执行）时兜底同步刷新。 */
	private static void ensureFresh() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.world == null) {
			invalidate();
			return;
		}
		if (cachedTick != client.world.getTime() || cachedWorld != client.world || cachedPlayer != client.player) refresh(client);
	}
}
