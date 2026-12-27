package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * 跳蛛「安全丝」客户端渲染器。
 *
 * <p>服务端按追踪范围同步建立、续期、拉回和断丝。本类维护
 * UUID→锚点镜像表，在 {@code WorldRenderEvents.AFTER_ENTITIES} 逐帧从玩家躯干到锚点画一条
 * 蛛丝（复用月织蛛蛛丝荡漾的绳索贴图 {@code web_swing_rope.png} 与双面 quad 几何）。</p>
 */
@Environment(EnvType.CLIENT)
public final class JumpKillSilkClient {

	private record Anchor(Vec3d point, int window, long deadline, long visibleUntil) {}

	// Packet application, tracking events and rendering all run on the client thread.
	private static final Map<UUID, Anchor> ANCHORS = new HashMap<>();

	private JumpKillSilkClient() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_JUMP_KILL_SILK_STATE,
				(client, handler, buf, responseSender) -> {
					UUID uuid = buf.readUuid();
					boolean active = buf.readBoolean();
					Vec3d point = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
					int window = buf.readVarInt();
					long deadline = buf.readLong() + window;
					Identifier dimension = buf.isReadable() ? buf.readIdentifier() : null;
					long visibleUntil = buf.readableBytes() >= Long.BYTES ? buf.readLong() : deadline;
					AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
						if (!active || window <= 0 || client.world.getTime() > visibleUntil) {
							remove(uuid);
						} else {
							ANCHORS.put(uuid, new Anchor(point, window, deadline, visibleUntil));
						}
					});
				});
	}

	static void clear() {
		ANCHORS.clear();
	}

	static void remove(UUID id) {
		ANCHORS.remove(id);
	}

	/** Only the original recall window counts toward the HUD, even when a pull is still moving. */
	public static double recallWindowFraction() {
		ClientPlayerEntity self = MinecraftClient.getInstance().player;
		if (self == null) return -1.0;
		Anchor anchor = ANCHORS.get(self.getUuid());
		if (anchor == null) return -1.0;
		long now = self.getWorld().getTime();
		if (now > anchor.visibleUntil) return -1.0;
		return MathHelper.clamp((double) (anchor.deadline - now) / anchor.window, 0, 1);
	}

	public static void render(WorldRenderContext ctx) {
		VertexConsumerProvider vcp = ctx.consumers();
		if (vcp == null) return;
		World world = MinecraftClient.getInstance().world;
		if (world == null || ANCHORS.isEmpty()) return;

		float tickDelta = ctx.tickDelta();
		Camera cam = ctx.camera();
		Vec3d camPos = cam.getPos();
		MatrixStack ms = ctx.matrixStack();
		VertexConsumer vc = SilkRope.vertices(vcp);
		float age = (float) world.getTime() + tickDelta;

		long now = world.getTime();
		Iterator<Map.Entry<UUID, Anchor>> it = ANCHORS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Anchor> me = it.next();
			if (now > me.getValue().visibleUntil) {
				it.remove();
				continue;
			}
			PlayerEntity e = world.getPlayerByUuid(me.getKey());
			if (e == null || e.isRemoved() || BanishmentClient.hideModel(e)) continue;
			Vec3d anchor = me.getValue().point;
			Vec3d hand = e.getLerpedPos(tickDelta).add(0, e.getHeight() * 0.5, 0);
			ms.push();
			ms.translate(anchor.x - camPos.x, anchor.y - camPos.y, anchor.z - camPos.z);
			drawRope(ms, vc, hand.x - anchor.x, hand.y - anchor.y, hand.z - anchor.z, age);
			ms.pop();
		}
	}

	/** 从锚点本地原点沿 (relX,relY,relZ) 到玩家躯干画蛛丝（双面 quad，贴图滚动）。 */
	private static void drawRope(MatrixStack ms, VertexConsumer vc, double relX, double relY, double relZ, float age) {
		SilkRope.draw(ms, vc, relX, relY, relZ, -(age * 0.05f), 0.8f);
	}
}
