package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.client.CastingVisualState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;
import net.jackcooper.shapeShifterCurseAddon.spell.ExplosionRules;
import net.minecraft.util.math.Direction;

public final class CastingCircleRenderer {
	private CastingCircleRenderer() {}

	/** 零旋转圆环的角度恒定，独立初始化便于脱离渲染环境核对原公式。 */
	static final class RingTrig {
		private static final double[] COS = new double[65];
		private static final double[] SIN = new double[65];
		static {
			for (int point = 0; point <= 64; point++) {
				double angle = 0 + point * Math.PI / 32;
				COS[point] = Math.cos(angle);
				SIN[point] = Math.sin(angle);
			}
		}
		private RingTrig() {}
		static double cos(int point) { return COS[point]; }
		static double sin(int point) { return SIN[point]; }
	}

	public static void render(WorldRenderContext context) {
		if (!CastingVisualState.hasVisuals()) return;
		var client = MinecraftClient.getInstance();
		if (client.world == null || context.consumers() == null) return;
		Vec3d camera = context.camera().getPos();
		for (var player : client.world.getPlayers()) {
			if (!CastingVisualState.hasCircle(player.getUuid()) || !player.isAlive() || player.isSpectator()
					|| player.isInvisible() || DomainRenderer.isCharging(player.getUuid())
					|| CastingVisualState.isExplosion(player.getUuid()) || CastingVisualState.isDeathFinale(player.getUuid())) continue;
			Vec3d feet = player.getLerpedPos(context.tickDelta());
			if (feet.squaredDistanceTo(camera) > 32 * 32) continue;
			var ground = client.world.raycast(new RaycastContext(feet.add(0, 0.15, 0),
					feet.add(0, -0.35, 0), RaycastContext.ShapeType.COLLIDER,
					RaycastContext.FluidHandling.NONE, player));
			double circleY = ground.getType() == HitResult.Type.BLOCK
					&& ground.getSide() == Direction.UP
					&& Math.abs(ground.getPos().y - feet.y) <= 0.16 ? ground.getPos().y : feet.y;
			if (!SpellSprites.visible(context, feet, circleY - feet.y + .025, .72)) continue;
			var matrices = context.matrixStack();
			matrices.push();
			matrices.translate(feet.x - camera.x, circleY + 0.025 - camera.y, feet.z - camera.z);
			VertexConsumer vertices = SpellSprites.circles(context.consumers());
			// 与归林印共用像素边框。主色随卷轴稀有度，紫色图案保持原色。
			int color = CastingVisualState.circleColor(player.getUuid());
			float age = player.age + context.tickDelta();
			float progress = CastingVisualState.circleAlpha(player.getUuid(), context.tickDelta());
			SpellSprites.ground(vertices, matrices, .72 * (.72 + .28 * progress), 0, age * .02, progress, color);
			matrices.pop();
		}
		for(var cancelled:CastingVisualState.cancellations()) {
			Vec3d position=cancelled.position();if(position.squaredDistanceTo(camera)>32*32)continue;
			float age = client.world.getTime() - cancelled.started() + context.tickDelta();
			float since = Math.max(0, age - ExplosionRules.FINALE_HOLD_TICKS);
			float fade = cancelled.opacity() * SpellSprites.fade(1 - since / ExplosionRules.FINALE_RISE_TICKS);
			double lift = ExplosionRules.finaleLift(0, since);
			if (fade <= 0 || !SpellSprites.visible(context, position, .025 + lift, .72)) continue;
			var matrices = context.matrixStack();
			matrices.push();
			matrices.translate(position.x-camera.x,position.y+.025-camera.y,position.z-camera.z);
			SpellSprites.ground(SpellSprites.circles(context.consumers()), matrices,
					.72 * (.72 + .28 * fade), lift,
					cancelled.rotation() + age * .02, fade, cancelled.color());
			matrices.pop();
		}
	}

	public static void ring(VertexConsumer vertices, Matrix4f matrix, double radius, double width,
	                         double rotation, int color, float alpha) {
		if (rotation == 0) {
			for (int segment = 0; segment < 64; segment++) {
				line(vertices, matrix, RingTrig.cos(segment) * radius, RingTrig.sin(segment) * radius,
						RingTrig.cos(segment + 1) * radius, RingTrig.sin(segment + 1) * radius, width, color, alpha);
			}
			return;
		}
		for (int segment = 0; segment < 64; segment++) {
			double start = rotation + segment * Math.PI / 32;
			double end = rotation + (segment + 1) * Math.PI / 32;
			line(vertices, matrix, Math.cos(start) * radius, Math.sin(start) * radius,
					Math.cos(end) * radius, Math.sin(end) * radius, width, color, alpha);
		}
	}

	public static void line(VertexConsumer vertices, Matrix4f matrix, double startX, double startZ,
	                         double endX, double endZ, double width, int color, float alpha) {
		double length = Math.hypot(endX - startX, endZ - startZ);
		double offsetX = -(endZ - startZ) / length * width * 0.5;
		double offsetZ = (endX - startX) / length * width * 0.5;
		vertex(vertices, matrix, startX + offsetX, startZ + offsetZ, color, alpha);
		vertex(vertices, matrix, endX + offsetX, endZ + offsetZ, color, alpha);
		vertex(vertices, matrix, endX - offsetX, endZ - offsetZ, color, alpha);
		vertex(vertices, matrix, startX - offsetX, startZ - offsetZ, color, alpha);
	}

	private static void vertex(VertexConsumer vertices, Matrix4f matrix, double horizontal, double depth, int color, float alpha) {
		vertices.vertex(matrix, (float) horizontal, 0, (float) depth)
				.color(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F, alpha).next();
	}
}
