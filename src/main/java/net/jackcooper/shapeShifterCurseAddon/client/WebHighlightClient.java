package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 仅维护当前客户端自己的描边。入梦可提前撤销，不能覆盖掉同一实体的其它高亮。 */
@Environment(EnvType.CLIENT)
public final class WebHighlightClient {
	private record Highlight(long endTick, int color, long order) {}

	private static final Map<Integer, Highlight> HIGHLIGHT = new HashMap<>();
	private static final Map<UUID, Highlight> DREAMS = new HashMap<>();
	private static final int DEFAULT_COLOR = 0x3AA0FF;
	private static long order;

	private WebHighlightClient() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_WEB_HIGHLIGHT,
				(client, handler, buf, responseSender) -> {
					int entityId = buf.readVarInt();
					int duration = buf.readVarInt();
					int color = buf.readInt();
					// 旧包和通用高亮到颜色为止。入梦附带 UUID，目标离开追踪范围后仍可单独撤销。
					UUID dreamTarget = buf.isReadable() ? buf.readUuid() : null;
					AbilityVisualLifecycle.receive(client, handler, null, () -> {
						if (duration <= 0) {
							if (dreamTarget == null) HIGHLIGHT.remove(entityId);
							else DREAMS.remove(dreamTarget);
							return;
						}
						var glow = new Highlight(client.world.getTime() + duration, color, ++order);
						if (dreamTarget == null) HIGHLIGHT.put(entityId, glow);
						else DREAMS.put(dreamTarget, glow);
					});
				});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.world == null || HIGHLIGHT.isEmpty() && DREAMS.isEmpty()) return;
			long now = client.world.getTime();
			if (!HIGHLIGHT.isEmpty()) HIGHLIGHT.values().removeIf(glow -> glow.endTick <= now);
			if (!DREAMS.isEmpty()) DREAMS.values().removeIf(glow -> glow.endTick <= now);
		});
	}

	static void clear() {
		HIGHLIGHT.clear();
		DREAMS.clear();
		order = 0;
	}

	static void untrack(int id) {
		HIGHLIGHT.remove(id);
	}

	public static boolean isHighlighted(Entity entity) {
		return !HIGHLIGHT.isEmpty() && HIGHLIGHT.containsKey(entity.getId())
				|| !DREAMS.isEmpty() && DREAMS.containsKey(entity.getUuid());
	}

	public static boolean isHighlighted(int id) {
		if (HIGHLIGHT.containsKey(id)) return true;
		if (DREAMS.isEmpty()) return false;
		var world = MinecraftClient.getInstance().world;
		var entity = world == null ? null : world.getEntityById(id);
		return entity != null && DREAMS.containsKey(entity.getUuid());
	}

	/** 保留最近一次高亮的颜色。该来源失效就恢复另一条尚未到期的描边。 */
	public static int getHighlightColor(Entity entity) {
		return color(HIGHLIGHT.get(entity.getId()), DREAMS.get(entity.getUuid()));
	}

	public static int getHighlightColor(int id) {
		var world = MinecraftClient.getInstance().world;
		var entity = world == null ? null : world.getEntityById(id);
		return color(HIGHLIGHT.get(id), entity == null ? null : DREAMS.get(entity.getUuid()));
	}

	private static int color(Highlight normal, Highlight dream) {
		if (dream != null && (normal == null || dream.order > normal.order)) return dream.color;
		return normal == null ? DEFAULT_COLOR : normal.color;
	}

	/** 月相按住瞄准时本地续约，松手或移开后自然到期。 */
	public static void highlightLocal(int entityId, int color) {
		var world = MinecraftClient.getInstance().world;
		if (world != null) HIGHLIGHT.put(entityId, new Highlight(world.getTime() + 5, color, ++order));
	}
}
