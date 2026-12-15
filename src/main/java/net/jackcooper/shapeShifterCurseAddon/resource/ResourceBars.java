package net.jackcooper.shapeShifterCurseAddon.resource;

import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import io.github.apace100.apoli.component.PowerHolderComponent;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.MinecraftServer;

/**
 * 统一资源条门面（jackcooper）：所有资源条读写的唯一入口。
 *
 * <p>职责：clamp 到 [0,max] → 写 apoli resource（经 PowerUtils，同步不变）→ 触发该条全部
 * {@link BarTrigger}；原版 mana（{@link BarKeys#VANILLA_MANA}）直通 {@link ManaUtils} 不绕层。
 * 现有各 Manager / 技能扣费点逐步切换到本门面（迁移期两边共存，落点相同可随时回退）。
 *
 * <p>线程与端别：全部方法仅服务端调用（写路径）；{@link #get} 双端可读。
 */
public final class ResourceBars {

	private ResourceBars() {}

	// ==================== 写路径（服务端） ====================

	/** 回复 n 点（clamp 到 max），返回实际值。 */
	public static int gain(ServerPlayerEntity player, ResourceBarDef bar, int n) {
		if (bar == BarKeys.VANILLA_MANA) {
			ManaUtils.gainPlayerMana(player, n);
			return (int) ManaUtils.getPlayerMana(player);
		}
		int oldV = get(player, bar);
		int max = maxOf(player, bar);
		int newV = Math.max(0, Math.min(max, oldV + n));
		apply(player, bar, oldV, newV);
		return newV;
	}

	/**
	 * 消耗 n 点：不足返回 false 且不扣；足够则扣并返回 true。
	 */
	public static boolean consume(ServerPlayerEntity player, ResourceBarDef bar, int n) {
		if (bar == BarKeys.VANILLA_MANA) {
			if (ManaUtils.getPlayerMana(player) < n) {
				return false;
			}
			ManaUtils.consumePlayerMana(player, n);
			return true;
		}
		int oldV = get(player, bar);
		if (oldV < n) {
			return false;
		}
		apply(player, bar, oldV, oldV - n);
		return true;
	}

	/** 直接设值（clamp），触发回调。 */
	public static void set(ServerPlayerEntity player, ResourceBarDef bar, int value) {
		if (bar == BarKeys.VANILLA_MANA) {
			ManaUtils.setPlayerMana(player, value);
			return;
		}
		int oldV = get(player, bar);
		int max = maxOf(player, bar);
		int newV = Math.max(0, Math.min(max, value));
		apply(player, bar, oldV, newV);
	}

	/** 内部：写 resource + 触发回调（唯一落点，迁移期与旧直调等价）。 */
	private static void apply(ServerPlayerEntity player, ResourceBarDef bar, int oldV, int newV) {
		if (oldV != newV) {
			PowerUtils.setResourceValueAndSync(player, bar.id, newV);
			for (BarTrigger t : bar.triggers()) {
				t.onChange(player, oldV, newV, maxOf(player, bar));
			}
		}
	}

	// ==================== 读路径（双端） ====================

	/** 当前值。原版 mana 直通；客户端可读（apoli resource 自动同步）。 */
	public static int get(PlayerEntity player, ResourceBarDef bar) {
		if (bar == BarKeys.VANILLA_MANA) {
			return (int) ManaUtils.getPlayerMana(player);
		}
		if (player.getWorld().isClient()) {
			return PowerUtils.getClientResourceValue(player, bar.id);
		}
		return PowerUtils.getResourceValue((ServerPlayerEntity) player, bar.id);
	}

	/** 上限。 */
	public static int maxOf(PlayerEntity player, ResourceBarDef bar) {
		if (bar == BarKeys.VANILLA_MANA) {
			return (int) ManaUtils.getPlayerMaxMana(player);
		}
		if (player.getWorld().isClient()) {
			return PowerUtils.getClientResourceValueAndMax(player, bar.id)[1];
		}
		return PowerUtils.getResourceMax((ServerPlayerEntity) player, bar.id);
	}

	// ==================== 判定 ====================

	/** 玩家是否持有该条（resource power 存在 / 原版 mana 类型存在）。 */
	public static boolean has(PlayerEntity player, ResourceBarDef bar) {
		if (bar == BarKeys.VANILLA_MANA) {
			return ManaUtils.getPlayerManaTypeID(player) != null;
		}
		return hasPowerId(player, bar.id);
	}

	/** 持有指定 id 的 power（PowerTypeRegistry 查表，/reload 安全）。 */
	public static boolean hasPowerId(LivingEntity entity, Identifier id) {
		try {
			PowerType<?> powerType = PowerTypeRegistry.get(id);
			return PowerHolderComponent.KEY.get(entity).hasPower(powerType);
		} catch (IllegalArgumentException e) {
			return false; // power 未注册（数据包未加载/极端时序）
		}
	}

	// ==================== 统一 tick 调度（服务端） ====================

	/** formID → 该形态唯一绑定的资源条（从 BarKeys.ALL 的 ownerFormId 自动构建，单一数据源、无手工同步遗漏）。 */
	private static final Map<Identifier, ResourceBarDef> FORM_TO_BAR;
	static {
		Map<Identifier, ResourceBarDef> m = new HashMap<>();
		for (ResourceBarDef bar : BarKeys.ALL) {
			if (bar.ownerFormId != null) {
				m.put(bar.ownerFormId, bar);
			}
		}
		FORM_TO_BAR = Collections.unmodifiableMap(m);
	}

	// 规则允许运行时注册。只有写入回调时，整服都无需按刻查玩家的形态和资源。
	private static boolean hasTickRules() {
		for (ResourceBarDef bar : BarKeys.ALL) {
			if (!bar.regenRules().isEmpty() || !bar.thresholds().isEmpty()) return true;
		}
		return false;
	}

	/**
	 * 服务端每 tick 调度入口（由 {@code ResourceBarsTicker} 挂 ServerTickEvents）：
	 * 对每个在线玩家持有的条，按各 RegenRule 的 interval 轮询回复/衰减，
	 * 并对命中的 ThresholdEffect 段逐 tick 施加效果。
	 */
	public static void serverTick(MinecraftServer server) {
		if (!hasTickRules()) return;
		int tick = server.getTicks();
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			ResourceBarDef bar = FORM_TO_BAR.get(FormUtils.getCurrentFormId(player));
			if (bar == null) continue;
			var regen = bar.regenRules();
			var thresholds = bar.thresholds();
			boolean checkThresholds = !thresholds.isEmpty();
			if ((regen.isEmpty() && !checkThresholds) || !has(player, bar)) continue;
			// 分段效果按本轮回复前的值判定，在回复后执行。
			int current = checkThresholds ? get(player, bar) : 0;
			int max = checkThresholds ? maxOf(player, bar) : 0;
			for (RegenRule rule : regen) {
				int interval = Math.max(1, rule.interval());
				if (tick % interval == 0) {
					int delta = rule.tickRegen(player, bar);
					if (delta != 0) {
						gain(player, bar, delta);
					}
				}
			}
			if (!checkThresholds) continue;
			for (ThresholdEffect te : thresholds) {
				if (te.isInSegment(current, max)) {
					te.applyTick(player, current, max);
				}
			}
		}
	}
}
