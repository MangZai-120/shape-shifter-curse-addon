package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.util.math.Box;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** The circle sheet is laid out by SpellEffectAssets. Each tile has a transparent edge between its corner jewels. */
public final class SpellSprites {
    static final Identifier CIRCLES = new Identifier("ssc_addon", "textures/effect/spell_circles.png");
    static final Identifier BLAST = new Identifier("ssc_addon", "textures/effect/spell_blast.png");
    private static final float AIR_OPACITY = .82f;
    private static final BufferBuilder DIRECT = new BufferBuilder(16384);
    private static final int RIM = 0, INLAY = 1, HOURGLASS = 2, RED_GROUND = 15;
    static final int DOMAIN = 3, TICKS = 4, TIDE = 5, STAR = 6, SNOW = 7, AERIAL = 8;

    private SpellSprites() {}

    public static float fade(float progress) {
        float t = Math.max(0, Math.min(1, progress));
        return t * t * (3 - 2 * t);
    }

    static boolean visible(WorldRenderContext context, Vec3d center, double height, double radius) {
        if (context.frustum() == null) return true;
        // A rotating square can project past its nominal radius at 45 degrees.
        double extent = radius * Math.sqrt(2);
        double y = center.y + height;
        Box bounds = new Box(center.x - extent, y - .02, center.z - extent,
                center.x + extent, y + .02, center.z + extent);
        return bounds.contains(context.camera().getPos()) || context.frustum().isVisible(bounds);
    }

    static VertexConsumer circles(VertexConsumerProvider provider) {
        return provider.getBuffer(RenderLayer.getEntityTranslucentEmissive(CIRCLES, false));
    }

    // LAST has no shared entity consumers. Use the caller's depth/blend state and preserve layer order.
    static VertexConsumer begin() {
        DIRECT.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE);
        return DIRECT;
    }

    static void flush(Identifier texture) {
        var data = DIRECT.endNullable();
        if (data == null) return;
        int previous = RenderSystem.getShaderTexture(0);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionColorTexProgram);
        try {
            BufferRenderer.drawWithGlobalProgram(data);
        } finally {
            RenderSystem.setShaderTexture(0, previous);
            RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        }
    }

    public static void hourglass(VertexConsumerProvider provider, MatrixStack matrices, float age, float alpha) {
        float visible = fade(age / 7) * fade(alpha);
        horizontal(circles(provider), matrices, HOURGLASS, 2.8 * (.75 + .25 * visible), 0, age * .008, visible);
    }

    static void ground(VertexConsumer out, MatrixStack matrices, double radius, double height,
                       double rotation, float alpha, int color) {
        if (radius <= .05 || alpha <= 0) return;
        matrices.push();
        matrices.translate(0, height, 0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float)rotation));
        if ((color & 0xFFFFFF) == 0xFF5555) {
            tile(out, matrices.peek(), RED_GROUND, (float)radius, 0xFFFFFF, alpha, true);
        } else {
            tile(out, matrices.peek(), RIM, (float)radius, color, alpha, true);
            tile(out, matrices.peek(), INLAY, (float)radius, 0xFFFFFF, alpha, true);
        }
        matrices.pop();
    }

    static void horizontal(VertexConsumer out, MatrixStack matrices, int tile, double radius,
                           double height, double rotation, float alpha) {
        if (radius <= .05 || alpha <= 0) return;
        matrices.push();
        matrices.translate(0, height, 0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float)rotation));
        tile(out, matrices.peek(), tile, (float)radius, 0xFFFFFF, alpha, true);
        matrices.pop();
    }

    // Use the real camera, including third-person collision and spectator movement. Distance only affects ink,
    // never the animated radius, aim, beam or projectiles.
    static void upright(VertexConsumer out, MatrixStack matrices, Vec3d center, int tile,
                        float radius, float spin, float visibility) {
        Vec3d eye = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        float proximity = fade((float)eye.distanceTo(center) / (2.75f * radius));
        if (visibility <= 0) return;
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(spin));
        tile(out, matrices.peek(), tile, radius * (.68f + .32f * visibility), 0xFFFFFF, .92f * visibility * proximity, false);
        matrices.pop();
    }

    private static void tile(VertexConsumer out, MatrixStack.Entry pose, int tile, float r, int color,
                             float alpha, boolean floor) {
        if (tile != RIM && tile != INLAY && tile != RED_GROUND && tile != HOURGLASS) alpha *= AIR_OPACITY;
        quad(out, pose, r, color, alpha, floor, (tile % 4) * .25f, (tile / 4) * .25f, .25f);
    }

    static void blast(MatrixStack matrices, int row, int frame, float radius, float alpha, boolean floor) {
        if (radius <= 0 || alpha <= 0) return;
        quad(DIRECT, matrices.peek(), radius, 0xFFFFFF, alpha, floor, frame * .125f, row * .25f, .125f);
    }

    private static void quad(VertexConsumer out, MatrixStack.Entry pose, float r, int color, float alpha,
                             boolean floor, float u, float v, float width) {
        int a = (int)(255 * alpha);
        corner(out, pose, -r, -r, color, a, floor, u, v + .25f);
        corner(out, pose,  r, -r, color, a, floor, u + width, v + .25f);
        corner(out, pose,  r,  r, color, a, floor, u + width, v);
        corner(out, pose, -r,  r, color, a, floor, u, v);
    }

    private static void corner(VertexConsumer out, MatrixStack.Entry pose, float x, float y, int rgb, int a,
                               boolean floor, float u, float v) {
        out.vertex(pose.getPositionMatrix(), x, floor ? 0 : y, floor ? -y : 0)
                .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, a).texture(u, v);
        if (out != DIRECT) {
            out.overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                    .normal(pose.getNormalMatrix(), 0, floor ? 1 : 0, floor ? 0 : 1);
        }
        out.next();
    }
}
