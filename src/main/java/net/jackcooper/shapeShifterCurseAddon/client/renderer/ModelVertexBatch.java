package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.util.IrisShadowPassDetector;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

/** Render-thread scratch for one uninterrupted run of entity quads, in submission order. */
final class ModelVertexBatch {
    private static final int STRIDE = 36;
    private static final int CAPACITY = 4096;
    private static final Object FORMAT = SodiumVertexWriter.format("ModelVertex", STRIDE);
    private ByteBuffer vertices;
    private long base;
    private int count;
    private Object writer;

    boolean begin(VertexConsumer target) {
        if (FORMAT == null || IrisShadowPassDetector.isShaderPackInUse()) return false;
        writer = SodiumVertexWriter.tryOf(target);
        if (writer == null) return false;
        if (vertices == null) {
            vertices = BufferUtils.createByteBuffer(CAPACITY * STRIDE);
            base = MemoryUtil.memAddress(vertices);
        }
        count = 0;
        return true;
    }

    // Match ModelVertex, ColorABGR and NormI8: truncate rather than round.
    static int color(float r, float g, float b, float a) {
        return ((int) (r * 255) & 255) | ((int) (g * 255) & 255) << 8
                | ((int) (b * 255) & 255) << 16 | (int) (a * 255) << 24;
    }

    static int normal(Vector3f n) {
        return component(n.x) | component(n.y) << 8 | component(n.z) << 16;
    }

    private static int component(float value) {
        return (int) (MathHelper.clamp(value, -1f, 1f) * 127) & 255;
    }

    void put(Vector3f p, int color, float u, float v, int overlay, int light, int normal) {
        // One bounds check per vertex. The backing buffer stays reachable through the final push.
        if (count == CAPACITY) flush();
        long ptr = base + count * STRIDE;
        MemoryUtil.memPutFloat(ptr, p.x);
        MemoryUtil.memPutFloat(ptr + 4, p.y);
        MemoryUtil.memPutFloat(ptr + 8, p.z);
        MemoryUtil.memPutInt(ptr + 12, color);
        MemoryUtil.memPutFloat(ptr + 16, u);
        MemoryUtil.memPutFloat(ptr + 20, v);
        MemoryUtil.memPutInt(ptr + 24, overlay);
        MemoryUtil.memPutInt(ptr + 28, light);
        MemoryUtil.memPutInt(ptr + 32, normal);
        count++;
    }

    private void flush() {
        SodiumVertexWriter.push(writer, base, count, FORMAT);
        count = 0;
    }

    void end() {
        try {
            if (count != 0) flush();
        } finally {
            writer = null;
        }
    }
}
