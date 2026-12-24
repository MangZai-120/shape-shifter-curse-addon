package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Collection;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.client.FinalityClient.View;
import net.jackcooper.shapeShifterCurseAddon.spell.Finality;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class FinalityRenderer {
    private static final BufferBuilder BUFFER = new BufferBuilder(131072);
    private static final int CYAN = 0x69F6FF, VIOLET = 0x9958FF, ROSE = 0xFF68BF, GOLD = 0xFFCE84;
    private static final int[] STARS = {CYAN, VIOLET, ROSE, GOLD, 0xEEEEFF};
    private static final Identifier NOISE = new Identifier("ssc_addon", "textures/effect/finality_noise.png");
    private static ShaderProgram horizon;

    private static boolean visible(WorldRenderContext context, View field) {
        // Include the tilted disk, ground ring and collapse flash even if the core is off screen.
        double reach = Math.max(13, field.radius() + 2);
        return context.frustum() == null || context.frustum().isVisible(Box.of(field.center(),
                2 * reach, 2 * reach, 2 * reach));
    }

    private FinalityRenderer() {}

    public static void register() {
        CoreShaderRegistrationCallback.EVENT.register(context ->
                context.register(Finality.SNAPSHOT, VertexFormats.POSITION_TEXTURE, shader -> horizon = shader));
    }

    public static void blocks(WorldRenderContext context, View field) {
        if (field.debris().isEmpty() || context.consumers() == null || !visible(context, field)) return;
        float age = age(context, field) - field.liftedAt();
        var matrices = context.matrixStack();
        var blocks = MinecraftClient.getInstance().getBlockRenderManager();
        Vec3d origin = field.center().subtract(context.camera().getPos());
        for (var fragment : field.debris()) {
            Vec3d d = fragment.offset();
            float spin = (float) (d.x * 3.7 + d.z * 5.81);
            float t = MathHelper.clamp(age / (Finality.FLIGHT - 4 + 3 * MathHelper.sin(spin)), 0, 1);
            if (t >= 1) continue;
            float s = smooth(t);
            double a = s * (2.25 + .6 * MathHelper.sin(spin));
            double dx = (d.x * Math.cos(a) - d.z * Math.sin(a)) * (1 - s);
            double dz = (d.z * Math.cos(a) + d.x * Math.sin(a)) * (1 - s);
            float size = 1 - .96f * smooth(t * t);
            matrices.push();
            matrices.translate(origin.x + dx, origin.y + d.y * (1 - s) + 1.6 * Math.sin(t * Math.PI), origin.z + dz);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation(t * (4 + 2 * MathHelper.sin(spin))));
            matrices.multiply(RotationAxis.POSITIVE_X.rotation(t * (5 + 2 * MathHelper.cos(spin))));
            matrices.scale(size, size, size);
            matrices.translate(-.5, -.5, -.5);
            blocks.renderBlockAsEntity(fragment.state(), matrices, context.consumers(), 0xF000F0, OverlayTexture.DEFAULT_UV);
            matrices.pop();
        }
    }

    public static void render(WorldRenderContext context, Collection<View> fields, View aim) {
        int texture = RenderSystem.getShaderTexture(0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        try {
            var matrices = context.matrixStack();
            Vec3d camera = context.camera().getPos();
            BUFFER.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            if (aim != null) {
                Vec3d offset = aim.center().subtract(camera);
                matrices.push();
                matrices.translate(offset.x, offset.y, offset.z);
                float time = context.world().getTime() % 4000 + context.tickDelta();
                ground(matrices, aim.radius(), time, 1, .85f);
                streak(matrices.peek().getPositionMatrix(), offset, new Vec3d(0, -Finality.HEIGHT, 0),
                        Vec3d.ZERO, .035, CYAN, .75f);
                star(context, .48f, CYAN, .92f);
                matrices.pop();
            }
            for (var field : fields) {
                if (!visible(context, field)) continue;
                float age = age(context, field);
                Vec3d offset = field.center().subtract(camera);
                matrices.push();
                matrices.translate(offset.x, offset.y, offset.z);
                if (age < Finality.COLLAPSE) {
                    float alpha = smooth(age / 7) * smooth((Finality.COLLAPSE - age) / 9);
                    ground(matrices, field.radius(), age, alpha, alpha * .52f);
                    infall(matrices.peek().getPositionMatrix(), offset, field.radius(), age, alpha);
                } else burst(context, offset, field.radius(), age - Finality.COLLAPSE);
                matrices.pop();
            }
            RenderSystem.setShader(GameRenderer::getPositionColorProgram);
            var geometry = BUFFER.endNullable();
            if (geometry != null) BufferRenderer.drawWithGlobalProgram(geometry);
            if (!fields.isEmpty()) RenderSystem.setShaderTexture(0, NOISE);
            for (var field : fields) {
                if (!visible(context, field)) continue;
                float age = age(context, field);
                if (age > 0 && age < Finality.COLLAPSE + 10) disk(context, field, age);
            }
        } finally {
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        }
    }

    private static float age(WorldRenderContext context, View field) {
        return context.world().getTime() - field.start() + context.tickDelta();
    }

    private static float smooth(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static void ground(MatrixStack matrices, double radius, float age, float sealAlpha, float alpha) {
        matrices.push();
        matrices.translate(0, .045 - Finality.HEIGHT, 0);
        SpellSprites.ground(SpellSprites.begin(), matrices, Math.min(2.5, radius * .33), 0, age * .022, sealAlpha, CYAN);
        SpellSprites.flush(SpellSprites.CIRCLES);
        var m = matrices.peek().getPositionMatrix();
        CastingCircleRenderer.ring(BUFFER, m, radius, .045, 0, CYAN, alpha);
        CastingCircleRenderer.ring(BUFFER, m, radius - .18, .08, 0, VIOLET, alpha * .72f);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12 + age * .009;
            double x = Math.cos(a), z = Math.sin(a);
            double inner = radius - (i % 3 == 0 ? .88 : .38);
            CastingCircleRenderer.line(BUFFER, m, x * inner, z * inner, x * radius, z * radius, .10, GOLD, alpha);
        }
        matrices.pop();
    }

    private static void disk(WorldRenderContext context, View field, float age) {
        var matrices = context.matrixStack();
        Vec3d d = field.center().subtract(context.camera().getPos());
        float distance = (float) d.length();
        float close = smooth((distance - .45f) / 3);
        float intake = smooth(age / 13);
        float collapse = smooth((age - Finality.COLLAPSE + 10) / 10);
        float pulse = (float) Math.pow(.5 + .5 * Math.cos(age * Math.PI * 2 / Finality.PULSE), 4);
        float flash = age - Finality.COLLAPSE;
        float size = flash >= 0 ? 2.5f : (float) (1.06 + field.radius() * .051) * (1 + pulse * .059f) * intake * (1 - collapse);
        if (size < .01 || close < .01) return;
        // Draw at the near face of the horizon so swallowed mobs disappear behind the shadow.
        // Scale position and diameter together to preserve the projected size and center.
        float depth = Math.max(.45f, 1 - size / distance);
        matrices.push();
        matrices.translate(d.x * depth, d.y * depth, d.z * depth);
        matrices.multiply(context.camera().getRotation());
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(.24f + .09f * MathHelper.sin(age * .051f)));
        matrices.scale(size * depth, size * depth, size * depth);
        Matrix4f m = matrices.peek().getPositionMatrix();
        RenderSystem.setShader(() -> horizon);
        float tilt = (float) Math.min(.83, .22 + Math.abs(d.y) / distance * .43);
        float time = flash >= 0 ? -1 - flash / 10 : age * .05f + collapse * .84f;
        horizon.getUniform("Phase").set(time, pulse + collapse, tilt, close);
        BUFFER.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        BUFFER.vertex(m, -4.8f, -4.8f, 0).texture(-4.8f, -4.8f).next();
        BUFFER.vertex(m,  4.8f, -4.8f, 0).texture( 4.8f, -4.8f).next();
        BUFFER.vertex(m,  4.8f,  4.8f, 0).texture( 4.8f,  4.8f).next();
        BUFFER.vertex(m, -4.8f,  4.8f, 0).texture(-4.8f,  4.8f).next();
        BufferRenderer.drawWithGlobalProgram(BUFFER.end());
        matrices.pop();
    }

    private static final double[] REACH = new double[84];
    private static final double[] HEIGHT = new double[REACH.length];
    static {
        for (int i = 0; i < REACH.length; i++) {
            REACH[i] = .62 + .38 * Math.sin(i * 13.3 + .4);
            HEIGHT[i] = i % 4 == 0 ? 1.5 + 3 * Math.sin(i) : -Finality.HEIGHT;
        }
    }

    private static void infall(Matrix4f m, Vec3d offset, double radius, float age, float alpha) {
        // Staggered streams rise from the perimeter. Each head accelerates through its own spiral.
        for (int i = 0; i < REACH.length; i++) {
            double t = (age / (29.0 + i % 17) + i * .61803399) % 1;
            double a = i * 2.399963 + age * .017;
            double reach = radius * REACH[i];
            double height = HEIGHT[i];
            int color = STARS[i % STARS.length];
            float fade = alpha * smooth((float) t * 5);
            Vec3d head = path(t, a, reach, height);
            int steps = i % 7 == 0 ? 12 : 3;
            for (int j = 0; j < steps; j++) {
                t -= .019;
                if (t < 0) break;
                Vec3d tail = path(t, a, reach, height);
                float intensity = 1 - (float) j / steps;
                double width = (steps > 3 ? .065 : .033) * intensity;
                Vec3d normal = head.subtract(tail).crossProduct(offset.add(head)).normalize().multiply(width * .5);
                ribbon(m, head, tail, normal.multiply(3.2), color, intensity * fade * .17f);
                ribbon(m, head, tail, normal, j == 0 ? 0xFFF6EE : color, intensity * fade);
                head = tail;
            }
        }
    }

    private static Vec3d path(double t, double angle, double reach, double height) {
        double r = reach * (1 - t * t) + .64;
        double a = angle + 4.2 * t * t;
        return new Vec3d(r * Math.cos(a), height * (1 - t), r * Math.sin(a));
    }

    private static void burst(WorldRenderContext context, Vec3d offset, double radius, float elapsed) {
        float t = elapsed / Finality.FADE;
        if (t >= 1) return;
        float progress = 1 - (1 - t) * (1 - t);
        float fade = 1 - smooth(t);
        var matrices = context.matrixStack();
        star(context, 4 * (1 - smooth(t * 1.65f)), GOLD, fade);
        for (int i = 0; i < 3; i++) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotation((i - 1) * .48f));
            var m = matrices.peek().getPositionMatrix();
            double r = Math.max(.1, radius * progress * (1 - i * .13));
            CastingCircleRenderer.ring(BUFFER, m, r, .65 * fade, 0, STARS[i], fade * .24f);
            CastingCircleRenderer.ring(BUFFER, m, r, .11 * fade, 0, 0xFFE9ED, fade);
            matrices.pop();
        }
        for (int i = 0; i < 96; i++) {
            double a = i * 2.399963;
            double y = (i + .5) / 48 - 1;
            double xz = Math.sqrt(1 - y * y);
            Vec3d dir = new Vec3d(xz * Math.cos(a), y, xz * Math.sin(a));
            double d = radius * (.52 + .46 * Math.abs(Math.cos(i * 3.3))) * progress;
            streak(matrices.peek().getPositionMatrix(), offset, dir.multiply(d),
                    dir.multiply(d * (.72 + .24 * t)), .08 * fade, STARS[i % STARS.length], fade);
        }
    }

    private static void star(WorldRenderContext context, float size, int color, float alpha) {
        var matrices = context.matrixStack();
        matrices.push();
        matrices.multiply(context.camera().getRotation());
        matrices.scale(size, size, size);
        for (int arm = 0; arm < 8; arm++) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45));
            var m = matrices.peek().getPositionMatrix();
            float length = arm % 2 == 0 ? .7f : arm % 4 == 1 ? 1.25f : 2.2f;
            vertex(m, 0, -.16, 0, color, 0);
            vertex(m, length, 0, 0, color, 0);
            vertex(m, 0, .16, 0, color, 0);
            vertex(m, -.2, 0, 0, 0xFFFFFF, alpha);
        }
        matrices.pop();
    }

    private static void streak(Matrix4f m, Vec3d offset, Vec3d head, Vec3d tail, double width, int color, float alpha) {
        Vec3d normal = head.subtract(tail).crossProduct(offset.add(head)).normalize().multiply(width * .5);
        ribbon(m, head, tail, normal, color, alpha);
    }

    private static void ribbon(Matrix4f m, Vec3d head, Vec3d tail, Vec3d normal, int color, float alpha) {
        vertex(m, head.x + normal.x, head.y + normal.y, head.z + normal.z, color, alpha);
        vertex(m, tail.x + normal.x, tail.y + normal.y, tail.z + normal.z, color, alpha);
        vertex(m, tail.x - normal.x, tail.y - normal.y, tail.z - normal.z, color, alpha);
        vertex(m, head.x - normal.x, head.y - normal.y, head.z - normal.z, color, alpha);
    }

    private static void vertex(Matrix4f matrix, double x, double y, double z, int color, float alpha) {
        BUFFER.vertex(matrix, (float) x, (float) y, (float) z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (alpha * 255)).next();
    }
}
