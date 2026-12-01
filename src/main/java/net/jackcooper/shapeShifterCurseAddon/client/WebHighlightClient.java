package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

/**
 * 月织蛛减速网「踩网蓝色高亮」- 客户端专属发光表。
 * 服务端仅向施法者发 {@link SscAddonNetworking#PACKET_WEB_HIGHLIGHT}，只有施法者本机把受害者
 * 的 entityId 记进本表；{@code EntityWebGlowMixin} 据此对这些实体本地描蓝边——实现「仅施法者可见」。
 */
@Environment(EnvType.CLIENT)
public final class WebHighlightClient {

	/** entityId -> {高亮到期的世界时间(tick), 描边颜色RGB}。 */
	private static final Map<Integer, long[]> HIGHLIGHT = new ConcurrentHashMap<>();

	/** 默认描边色（蓝）。 */
	private static final int DEFAULT_COLOR = 0x3AA0FF;

	private WebHighlightClient() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_WEB_HIGHLIGHT,
				(client, handler, buf, responseSender) -> {
					int entityId = buf.readVarInt();
					int duration = buf.readVarInt();
					int color = buf.readInt();
					client.execute(() -> {
						if (client.world == null) return;
						HIGHLIGHT.put(entityId, new long[]{client.world.getTime() + duration, color});
					});
				});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.world == null) {
				HIGHLIGHT.clear();
				return;
			}
			if (HIGHLIGHT.isEmpty()) return; // 空表短路，避免每 tick 无意义 removeIf + lambda 捕获分配
			long now = client.world.getTime();
			HIGHLIGHT.entrySet().removeIf(e -> e.getValue()[0] <= now);
		});
	}

	/** {@code EntityWebGlowMixin} 每帧查询：该实体当前是否处于高亮。 */
	public static boolean isHighlighted(int entityId) {
		return HIGHLIGHT.containsKey(entityId);
	}

	/** {@code EntityWebGlowMixin} 查询描边颜色（RGB）；未高亮返回默认蓝。 */
	public static int getHighlightColor(int entityId) {
		long[] v = HIGHLIGHT.get(entityId);
		return v != null ? (int) v[1] : DEFAULT_COLOR;
	}

	/** 本地直写高亮（月相按住瞄准，2026-09-24）：不走网络包，客户端每 tick 续约。
	 * duration 用短租约（5t），按住期间持续调用即持续描边；松手/无目标停止续约后自然过期消失。 */
	public static void highlightLocal(int entityId, int color) {
		if (clientWorld() == null) return;
		HIGHLIGHT.put(entityId, new long[]{clientWorld().getTime() + 5, color});
	}

	private static ClientWorld clientWorld() {
		var client = MinecraftClient.getInstance();
		return client.world != null && client.world.isClient
				? (ClientWorld) client.world : null;
	}
}
