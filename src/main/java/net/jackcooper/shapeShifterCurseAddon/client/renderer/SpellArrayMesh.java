package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Full-bright, double-sided ribbons for the laser and frost spell arrays. */
final class SpellArrayMesh {
	private SpellArrayMesh() {}

	static void ring(VertexConsumer vertices, Matrix4f pose, Matrix3f normal,
	                 float radius, float halfWidth, int segments, float spin, float[] color) {
		float inner = radius - halfWidth;
		float outer = radius + halfWidth;
		for (int i = 0; i < segments; i++) {
			double start = spin + Math.PI * 2 * i / segments;
			double end = spin + Math.PI * 2 * (i + 1) / segments;
			float x1 = (float) Math.cos(start), y1 = (float) Math.sin(start);
			float x2 = (float) Math.cos(end), y2 = (float) Math.sin(end);
			quad(vertices, pose, normal,
					inner * x1, inner * y1, 0f, outer * x1, outer * y1, 0f,
					outer * x2, outer * y2, 0f, inner * x2, inner * y2, 0f, color);
		}
	}

	static void line(VertexConsumer vertices, Matrix4f pose, Matrix3f normal,
	                 float x1, float y1, float x2, float y2, float halfWidth, float[] color) {
		float dx = x2 - x1, dy = y2 - y1;
		float length = (float) Math.sqrt(dx * dx + dy * dy);
		if (length < 1.0e-4f) length = 1f;
		float px = -dy / length * halfWidth, py = dx / length * halfWidth;
		quad(vertices, pose, normal,
				x1 - px, y1 - py, 0f, x2 - px, y2 - py, 0f,
				x2 + px, y2 + py, 0f, x1 + px, y1 + py, 0f, color);
	}

	static void quad(VertexConsumer vertices, Matrix4f pose, Matrix3f normal,
	                 float ax, float ay, float az, float bx, float by, float bz,
	                 float cx, float cy, float cz, float dx, float dy, float dz, float[] color) {
		vertex(vertices, pose, normal, ax, ay, az, color);
		vertex(vertices, pose, normal, bx, by, bz, color);
		vertex(vertices, pose, normal, cx, cy, cz, color);
		vertex(vertices, pose, normal, dx, dy, dz, color);
		vertex(vertices, pose, normal, dx, dy, dz, color);
		vertex(vertices, pose, normal, cx, cy, cz, color);
		vertex(vertices, pose, normal, bx, by, bz, color);
		vertex(vertices, pose, normal, ax, ay, az, color);
	}

	private static void vertex(VertexConsumer vertices, Matrix4f pose, Matrix3f normal,
	                           float x, float y, float z, float[] color) {
		vertices.vertex(pose, x, y, z).color(color[0], color[1], color[2], color[3]).texture(0.5f, 0.5f)
				.overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(normal, 0f, 0f, 1f).next();
	}
}
