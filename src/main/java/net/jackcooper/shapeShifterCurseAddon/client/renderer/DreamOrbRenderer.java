package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.client.renderer.ExplosionRenderer.Sphere;
import net.jackcooper.shapeShifterCurseAddon.entity.DreamOrbEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** An indigo globe with moving currents and a steady four-point gold core. */
public final class DreamOrbRenderer extends EntityRenderer<DreamOrbEntity> {
    private static final Identifier WHITE = new Identifier("minecraft", "textures/misc/white.png");
    private static final RenderLayer SOLID = RenderLayer.getEntityCutoutNoCull(WHITE, false);
    private static final RenderLayer GLOW = RenderLayer.getEntityTranslucentEmissive(WHITE, false);
    private static final int SECTORS = 40;
    private static final Sphere GLOBE = new Sphere(24, SECTORS);
    private static final int[] SURFACE = new int[GLOBE.vertexCount() / 2];

    static {
        // Bake the spiral and the grazing highlights once. The sphere's north pole faces the eye.
        for (int i = 0; i < SURFACE.length; i++) {
            double angle = Math.atan2(-GLOBE.z(i), GLOBE.x(i));
            double depth = GLOBE.y(i);
            double radius = Math.sqrt(Math.max(0, 1 - depth * depth));
            double phase = 3 * angle + 5.5 * radius + 2 * depth + .55 * Math.sin(angle + radius * 4);
            double sweep = .5 + .5 * Math.cos(phase);
            double blue = .5 + .5 * Math.sin(angle * 2 - radius * 3);
            int shadow = mix(0x210455, 0x0c1171, blue);
            int color = mix(shadow, mix(0xab22ff, 0x155bff, blue), sweep * (.29 + .66 * radius));
            double crest = Math.pow(sweep, 8) * (.65 + .35 * Math.sin(2 * angle + 4 * radius));
            color = mix(color, mix(0xf09cff, 0x39f4ff, blue), crest);
            double arc = .5 + .5 * Math.sin(2 * angle + 9 * radius - 3 * depth);
            color = mix(color, mix(0xc16aff, 0x1edbff, blue), Math.pow(arc, 6) * radius * .8);
            color = mix(color, 0xff9514, Math.exp(-19 * radius * radius));
            double cyan = .5 + .5 * Math.cos(2 * angle - .45);
            int edge = mix(0xb25aff, 0x19eaff, cyan);
            edge = mix(edge, 0xe5ffff, .9 * Math.pow(.5 + .5 * Math.sin(4 * angle), 4));
            SURFACE[i] = mix(color, edge, Math.exp(-115 * Math.pow(depth, 4)));
        }
    }

    public DreamOrbRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override public Identifier getTexture(DreamOrbEntity orb) { return WHITE; }

    @Override public void render(DreamOrbEntity orb, float yaw, float delta, MatrixStack stack,
                                 VertexConsumerProvider consumers, int light) {
        Vec3d eye = dispatcher.camera.getPos().subtract(orb.getLerpedPos(delta));
        double distance = eye.length();
        if (distance < .65) return;
        float age = orb.age + delta;
        float radius = .405f * (float) Math.min(1, distance / 3);
        // Write depth for the entire globe so water and particles behind it cannot show through.
        VertexConsumer out = consumers.getBuffer(SOLID);
        stack.push();
        stack.scale(radius, radius, radius);
        stack.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(eye.x, eye.z)));
        stack.multiply(RotationAxis.POSITIVE_X.rotation((float) -Math.atan2(eye.y, eye.horizontalLength())));

        stack.push();
        stack.multiply(RotationAxis.POSITIVE_Z.rotation(.13f * age));
        Matrix4f pose = stack.peek().getPositionMatrix();
        // Only the front hemisphere is visible. Its curved depth still clips against entities and blocks.
        for (int i = 0; i < SURFACE.length; i++) {
            vertex(out, pose, (float) GLOBE.x(i), (float) -GLOBE.z(i), (float) GLOBE.y(i), SURFACE[i], 255);
        }
        stack.pop();

        float pulse = 1 + .065f * MathHelper.sin(.5f * age);
        pose = stack.peek().getPositionMatrix();
        star(out, pose, .37f * pulse, 1.005f, 0xffaf19, 0xff710b);
        VertexConsumer glow = consumers.getBuffer(GLOW);
        star(glow, pose, .29f * pulse, 1.012f, 0xfff783, 0xffda30);
        star(glow, pose, .19f * pulse, 1.02f, 0xfffee0, 0xffffaf);
        stack.multiply(RotationAxis.POSITIVE_Z.rotation(-.18f * age));
        halo(glow, stack.peek().getPositionMatrix());
        stack.pop();
    }

    private static void halo(VertexConsumer out, Matrix4f pose) {
        for (int i = 0; i < SECTORS; i++) {
            for (int corner = 0; corner < 4; corner++) {
                float angle = MathHelper.TAU * (i + (corner >= 2 ? 1 : 0)) / SECTORS;
                float arc = .5f + .5f * MathHelper.cos(3 * angle);
                boolean outer = corner == 1 || corner == 2;
                float r = outer ? 1.06f + .15f * arc : .995f;
                int color = mix(0xa249ff, 0x49daff, .5 + .5 * MathHelper.sin(2 * angle));
                vertex(out, pose, r * MathHelper.cos(angle), r * MathHelper.sin(angle), 0,
                        color, outer ? 0 : 90 + (int) (110 * arc));
            }
        }
    }

    private static void star(VertexConsumer out, Matrix4f pose, float size, float z, int body, int tip) {
        for (int i = 0; i < 4; i++) {
            int x = i == 0 ? 1 : i == 2 ? -1 : 0;
            int y = i == 1 ? 1 : i == 3 ? -1 : 0;
            float w = size * .23f;
            vertex(out, pose, 0, 0, z, 0xfffdeb, 255);
            vertex(out, pose, w * (x + y), w * (y - x), z, body, 255);
            vertex(out, pose, x * size, y * size, z, tip, 255);
            vertex(out, pose, w * (x - y), w * (y + x), z, body, 255);
        }
    }

    private static int mix(int a, int b, double t) {
        return ColorHelper.Argb.lerp((float) t, a, b);
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, int rgb, int alpha) {
        out.vertex(pose, x, y, z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha)
                .texture(.5f, .5f).overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(0, 1, 0).next();
    }
}
