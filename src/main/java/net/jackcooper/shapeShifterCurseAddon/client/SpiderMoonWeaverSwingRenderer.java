package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.client.SpiderMoonWeaverSwingClient.LocalSwing;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.entity.SpiderSwingBullet;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;

/**
 * 月织蛛「蛛丝荡漾」绳索渲染器（纯客户端）。
 *
 * <p>逐帧从 {@link SpiderMoonWeaverSwingClient} 镜像读取每个摆荡玩家的销点 + 躯干位置，
 * 在 {@code WorldRenderEvents.AFTER_ENTITIES} 画一条蛛丝绳索（贴图沿绳身滚动形成延伸/流动感）。
 */
@Environment(EnvType.CLIENT)
public final class SpiderMoonWeaverSwingRenderer {

	private SpiderMoonWeaverSwingRenderer() {}

	public static void render(WorldRenderContext ctx) {
		VertexConsumerProvider vcp = ctx.consumers();
		if (vcp == null) return;
		ClientWorld world = MinecraftClient.getInstance().world;
		if (world == null || world != ctx.world() || !SpiderMoonWeaverSwingClient.hasRenderData()) return;

		float tickDelta = ctx.tickDelta();
		Camera cam = ctx.camera();
		Vec3d camPos = cam.getPos();
		MatrixStack ms = ctx.matrixStack();
		VertexConsumer vc = SilkRope.vertices(vcp);
		float age = (float) world.getTime() + tickDelta;

		Iterator<Map.Entry<UUID, LocalSwing>> it = SpiderMoonWeaverSwingClient.iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, LocalSwing> me = it.next();
			LocalSwing sw = me.getValue();
			if (!sw.active) continue;
			PlayerEntity entity = world.getPlayerByUuid(me.getKey());
			if (entity == null || BanishmentClient.hideModel(entity)) continue;

			// 蛛丝起点 = 玩家手部高度（躯干中心），终点 = 销点(SWINGING) 或 目标生物(TETHER)
			Vec3d hand = entity.getLerpedPos(tickDelta).add(0, entity.getHeight() * 0.5, 0);
			Vec3d anchor;
			if (sw.state == SpiderMoonWeaverSwingClient.STATE_TETHER) {
				Entity target = world.getEntityById(sw.tetherEntityId);
				if (target == null || BanishmentClient.hideModel(target)) continue;
				anchor = target.getLerpedPos(tickDelta).add(0, target.getHeight() * 0.5, 0);
			} else {
				anchor = new Vec3d(sw.anchorX, sw.anchorY, sw.anchorZ);
			}

			ms.push();
			ms.translate(anchor.x - camPos.x, anchor.y - camPos.y, anchor.z - camPos.z);
			drawRope(ms, vc, hand.x - anchor.x, hand.y - anchor.y, hand.z - anchor.z, age, sw.state);
			ms.pop();
		}

		// 飞行绳仍在已挂接的绳之后绘制。ID 被重用时，旧发射记录不能指向新实体。
		var flights = SpiderMoonWeaverSwingClient.flights();
		while (flights.hasNext()) {
			var flight = flights.next();
			if (!(world.getEntityById(flight.getIntKey()) instanceof SpiderSwingBullet bullet)
					|| bullet.isRemoved() || bullet.getWorld() != world || !bullet.getUuid().equals(flight.getValue())) {
				flights.remove();
				continue;
			}
			Entity owner = bullet.getOwner();
			if (owner == null || owner.isRemoved() || owner.getWorld() != world || BanishmentClient.hideModel(owner)) continue;
			Vec3d bp = bullet.getLerpedPos(tickDelta);
			Vec3d hand = owner.getLerpedPos(tickDelta).add(0, owner.getHeight() * 0.5, 0);
			ms.push();
			ms.translate(hand.x - camPos.x, hand.y - camPos.y, hand.z - camPos.z);
			drawRope(ms, vc, bp.x - hand.x, bp.y - hand.y, bp.z - hand.z, age, SpiderMoonWeaverSwingClient.STATE_FIRING);
			ms.pop();
		}
	}

	/** 从本地原点（销点）沿 (relX,relY,relZ) 到玩家手部画一条蛛丝。 */
	private static void drawRope(MatrixStack ms, VertexConsumer vc, double relX, double relY, double relZ, float age, int state) {
		boolean firing = state == SpiderMoonWeaverSwingClient.STATE_FIRING;
		SilkRope.draw(ms, vc, relX, relY, relZ, -(age * (firing ? 0.3f : 0.05f)), firing ? 0.95f : 0.8f);
	}
}
