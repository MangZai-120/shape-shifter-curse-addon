package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
final class SilkRope {
	private static final Identifier ROPE_TEXTURE = new Identifier("ssc_addon", "textures/entity/web_swing_rope.png");
	private static final float ROPE_HALF_WIDTH = 0.04f;

	private SilkRope() {}

	static VertexConsumer vertices(VertexConsumerProvider consumers) {
		return consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(ROPE_TEXTURE));
	}

	static void draw(MatrixStack ms, VertexConsumer vc, double relX, double relY, double relZ,
	                 float scroll, float alpha) {
		double full = Math.sqrt(relX * relX + relY * relY + relZ * relZ);
		if (full < 0.05) return;
		double inv = 1.0 / full;
		double dny = relY * inv;
		float pitch = (float) Math.acos(MathHelper.clamp(dny, -1.0, 1.0));
		float yaw = (float) Math.atan2(relZ * inv, relX * inv);

		ms.push();
		ms.multiply(RotationAxis.POSITIVE_Y.rotation(1.5707964f - yaw));
		ms.multiply(RotationAxis.POSITIVE_X.rotation(pitch));

		MatrixStack.Entry e = ms.peek();
		Matrix4f pose = e.getPositionMatrix();
		Matrix3f nrm = e.getNormalMatrix();

		float len = (float) full;
		float halfW = ROPE_HALF_WIDTH;
		float v0 = scroll;
		float v1 = len * 1.5f + scroll;
		float r = 0.93f, g = 0.93f, b = 0.96f;

		for (int q = 0; q < 2; q++) {
			float ox = (q == 0) ? halfW : 0f;
			float oz = (q == 0) ? 0f : halfW;
			vtx(vc, pose, nrm, -ox, 0f, -oz, 0f, v1, r, g, b, alpha);
			vtx(vc, pose, nrm, -ox, len, -oz, 0f, v0, r, g, b, alpha);
			vtx(vc, pose, nrm, ox, len, oz, 1f, v0, r, g, b, alpha);
			vtx(vc, pose, nrm, ox, 0f, oz, 1f, v1, r, g, b, alpha);
		}
		ms.pop();
	}

	private static void vtx(VertexConsumer vc, Matrix4f pose, Matrix3f nrm,
	                        float x, float y, float z, float u, float v,
	                        float r, float g, float b, float a) {
		vc.vertex(pose, x, y, z).color(r, g, b, a).texture(u, v)
				.overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nrm, 0f, 1f, 0f).next();
	}
}
