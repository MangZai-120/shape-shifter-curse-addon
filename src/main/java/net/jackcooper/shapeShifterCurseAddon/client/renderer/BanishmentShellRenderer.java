package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.CastingCircleRenderer.RingTrig;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentArena;
import net.jackcooper.shapeShifterCurseAddon.util.IrisShadowPassDetector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public abstract class BanishmentShellRenderer extends RenderLayer {
    private static final int RING_SEGMENTS = 64;
    private static final int BUFFER_BYTES = 2 * (DomainSphereGeometry.vertexCount() + 8 * RING_SEGMENTS)
            * VertexFormats.POSITION_COLOR.getVertexSizeByte();
    private static final BufferBuilder BUFFER = new BufferBuilder(BUFFER_BYTES);
    private static final SpellMesh INTERIOR = new SpellMesh(vertices -> drawShells(vertices, new MatrixStack()));
    private static final RenderLayer SHELLS = of("ssc_addon_banishment_shells", VertexFormats.POSITION_COLOR,
            VertexFormat.DrawMode.QUADS, BUFFER_BYTES, false, true, MultiPhaseParameters.builder()
                    .program(COLOR_PROGRAM).transparency(TRANSLUCENT_TRANSPARENCY)
                    .cull(DISABLE_CULLING).writeMaskState(COLOR_MASK).build(false));

    private BanishmentShellRenderer(String name, VertexFormat format, VertexFormat.DrawMode mode, int size,
                                    boolean crumbling, boolean translucent, Runnable start, Runnable end) {
        super(name, format, mode, size, crumbling, translucent, start, end);
    }

    public static void render(WorldRenderContext context) {
        BanishmentArena arena = Banishment.arena(MinecraftClient.getInstance().player);
        if (arena == null || IrisShadowPassDetector.isRenderingShadowPass()) return;
        Vec3d offset = arena.center.subtract(context.camera().getPos());
        MatrixStack matrices = context.matrixStack();
        matrices.push();
        matrices.translate(offset.x, offset.y, offset.z);
        try {
            // Inside both shells every ray hits the outer surface farther away. Near the
            // faceted inner boundary or outside it, let vanilla sort individual quads.
            double inside = BanishmentArena.RADIUS - 0.1;
            if (offset.lengthSquared() < inside * inside) {
                SHELLS.startDrawing();
                try {
                    INTERIOR.draw(matrices.peek().getPositionMatrix());
                } finally {
                    SHELLS.endDrawing();
                }
            } else {
                BUFFER.begin(SHELLS.getDrawMode(), SHELLS.getVertexFormat());
                drawShells(BUFFER, matrices);
                SHELLS.draw(BUFFER, RenderSystem.getVertexSorting());
            }
        } finally {
            matrices.pop();
        }
    }

    private static void drawShells(VertexConsumer vertices, MatrixStack matrices) {
        drawSurface(vertices, matrices, BanishmentArena.RADIUS + 1, -12, 65, 36, 113, 36);
        drawSurface(vertices, matrices, BanishmentArena.RADIUS, 10, 99, 56, 141, 43);
    }

    private static void drawSurface(VertexConsumer vertices, MatrixStack matrices, double radius, float tilt,
                                    int red, int green, int blue, int alpha) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tilt));
        float scale = (float) radius;
        matrices.scale(scale, scale, scale);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        for (int i = 0; i < DomainSphereGeometry.vertexCount(); i++) {
            vertices.vertex(matrix, DomainSphereGeometry.x(i, 1), DomainSphereGeometry.y(i, 1), DomainSphereGeometry.z(i, 1))
                    .color(red, green, blue, alpha).next();
        }
        // Real strips keep the two contours continuous with shader packs that use flat vertex colors.
        drawBand(vertices, matrix, 0.022f, red + 78, green + 62, blue + 68, 26);
        drawBand(vertices, matrix, 0.007f, red + 78, green + 62, blue + 68, 68);
        matrices.pop();
    }

    private static void drawBand(VertexConsumer vertices, Matrix4f matrix, float halfHeight,
                                 int red, int green, int blue, int alpha) {
        float width = (float) Math.sqrt(1 - halfHeight * halfHeight);
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float x1 = (float) RingTrig.cos(i) * width, z1 = (float) RingTrig.sin(i) * width;
            float x2 = (float) RingTrig.cos(i + 1) * width, z2 = (float) RingTrig.sin(i + 1) * width;
            vertices.vertex(matrix, x1, -halfHeight, z1).color(red, green, blue, alpha).next();
            vertices.vertex(matrix, x1, halfHeight, z1).color(red, green, blue, alpha).next();
            vertices.vertex(matrix, x2, halfHeight, z2).color(red, green, blue, alpha).next();
            vertices.vertex(matrix, x2, -halfHeight, z2).color(red, green, blue, alpha).next();
        }
    }
}
