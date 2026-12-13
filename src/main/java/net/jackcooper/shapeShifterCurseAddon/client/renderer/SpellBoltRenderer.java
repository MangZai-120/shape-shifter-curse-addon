package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.jackcooper.shapeShifterCurseAddon.entity.ReturningMoonEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellBolts;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/** 不受环境光照影响的月刃与蚀环。以相机朝向为基准，让施法者也能看清月牙。 */
public final class SpellBoltRenderer<T extends ProjectileEntity> extends EntityRenderer<T> {
    private static final Identifier MOON = new Identifier("ssc_addon", "textures/gui/spell_icons/returning_moon.png");
    private static final Identifier ECLIPSE = new Identifier("ssc_addon", "textures/gui/spell_icons/light_eater.png");
    private static final int SIDES = 32;
    private static final float[] X = new float[SIDES + 1];
    private static final float[] Y = new float[SIDES + 1];

    static {
        for (int i = 0; i <= SIDES; i++) {
            double angle = i * Math.PI * 2 / SIDES - Math.PI * .5;
            X[i] = (float)Math.cos(angle);
            Y[i] = (float)Math.sin(angle);
        }
    }

    private SpellBoltRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    public static void register() {
        EntityRendererRegistry.register(SpellBolts.RETURNING_MOON, SpellBoltRenderer::new);
        EntityRendererRegistry.register(SpellBolts.LIGHT_EATER, SpellBoltRenderer::new);
    }

    @Override
    public Identifier getTexture(T entity) {
        return entity instanceof ReturningMoonEntity ? MOON : ECLIPSE;
    }

    @Override
    public void render(T entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light) {
        float age = entity.age + tickDelta;
        matrices.push();
        matrices.multiply(dispatcher.getRotation());
        VertexConsumer vertices = consumers.getBuffer(RenderLayer.getDebugQuads());
        if (entity instanceof ReturningMoonEntity moon) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(age * (moon.isReturning() ? -13 : 13)));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(24 * (float)Math.sin(age * .29)));
            crescent(matrices.peek().getPositionMatrix(), vertices, moon, age);
        } else {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(age * 8));
            eclipse(matrices, vertices, age);
        }
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }

    private static void crescent(Matrix4f pose, VertexConsumer out, ReturningMoonEntity moon, float age) {
        int edge = moon.isReturning() ? 0x54f7d6 : 0x68b4ff;
        int inner = moon.isCharged() ? 0xffe294 : 0xc7faff;
        // 同一对尖端之间以不同曲率构成刃面，高光脊随弧度收窄。
        blade(pose, out, .59f, .08f, -.01f, -.01f, edge, edge, 0, 45);
        blade(pose, out, .49f, .4f, 0, .055f, edge, 0xffffff, 255, 255);
        blade(pose, out, .4f, .225f, .055f, 0, 0xffffff, inner, 255, 230);
        blade(pose, out, .225f, .16f, 0, -.01f, inner, edge, 160, 0);
        float pulse = .1f + .023f * (float)Math.sin(age * .7);
        star(pose, out, .12f, .04f, pulse, inner);
        if (moon.isCharged()) {
            star(pose, out, .25f, -.13f, .05f, inner);
            star(pose, out, .27f, .19f, .035f, 0xffffff);
        }
    }

    private static void blade(Matrix4f pose, VertexConsumer out, float outer, float inner, float oz, float iz,
                              int a, int b, int alpha, int beta) {
        for (int i = 0; i < SIDES / 2; i++) {
            point(pose, out, .19f - outer * X[i], .42f * Y[i], oz * X[i], a, alpha);
            point(pose, out, .19f - inner * X[i], .42f * Y[i], iz * X[i], b, beta);
            point(pose, out, .19f - inner * X[i + 1], .42f * Y[i + 1], iz * X[i + 1], b, beta);
            point(pose, out, .19f - outer * X[i + 1], .42f * Y[i + 1], oz * X[i + 1], a, alpha);
        }
    }

    private static void eclipse(MatrixStack matrices, VertexConsumer out, float age) {
        float pulse = 1 + .055f * (float)Math.sin(age * .75);
        matrices.scale(pulse, pulse, pulse);
        Matrix4f pose = matrices.peek().getPositionMatrix();
        ring(pose, out, 0, .135f, 0x04020c, 0x210e39, 255, 255);
        ring(pose, out, .135f, .16f, 0x6a27bf, 0xffbcfd, 255, 255);
        ring(pose, out, .16f, .25f, 0xd13eea, 0x4c12d8, 185, 0);
        for (int side = -1; side <= 1; side += 2) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 29));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side * 65));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * age * 18));
            Matrix4f orbit = matrices.peek().getPositionMatrix();
            ring(orbit, out, .276f, .293f, 0xe8a4ff, 0x792be4, 235, 80);
            star(orbit, out, .284f * side, 0, .045f, 0xffe7ff);
            matrices.pop();
        }
    }

    private static void ring(Matrix4f pose, VertexConsumer out, float inner, float outer,
                             int a, int b, int alpha, int beta) {
        for (int i = 0; i < SIDES; i++) {
            point(pose, out, X[i] * inner, Y[i] * inner, 0, a, alpha);
            point(pose, out, X[i] * outer, Y[i] * outer, 0, b, beta);
            point(pose, out, X[i + 1] * outer, Y[i + 1] * outer, 0, b, beta);
            point(pose, out, X[i + 1] * inner, Y[i + 1] * inner, 0, a, alpha);
        }
    }

    private static void star(Matrix4f pose, VertexConsumer out, float x, float y, float size, int color) {
        for (int i = 0; i < SIDES; i += 8) {
            point(pose, out, x, y, .01f, 0xffffff, 255);
            point(pose, out, x + X[i] * size, y + Y[i] * size, .01f, color, 200);
            point(pose, out, x + X[i + 4] * size * .27f, y + Y[i + 4] * size * .27f, .01f, color, 255);
            point(pose, out, x + X[i + 8] * size, y + Y[i + 8] * size, .01f, color, 200);
        }
    }

    private static void point(Matrix4f pose, VertexConsumer out, float x, float y, float z, int color, int alpha) {
        out.vertex(pose, x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha).next();
    }
}
