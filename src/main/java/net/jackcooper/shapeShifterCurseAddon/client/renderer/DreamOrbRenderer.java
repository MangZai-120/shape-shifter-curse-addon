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
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** An indigo globe with moving currents and a steady four-point gold core. */
public final class DreamOrbRenderer extends EntityRenderer<DreamOrbEntity> {
    private static final Identifier WHITE = new Identifier("minecraft", "textures/misc/white.png");
    private static final RenderLayer SOLID = RenderLayer.getEntityCutoutNoCull(WHITE, false);
    private static final RenderLayer GLOW = RenderLayer.getEntityTranslucentEmissive(WHITE, false);
    private static final int SECTORS = 40;
    private static final int STRIDE = 7; // xyz, rgba
    private static final float[] SURFACE = surface();
    private static final float[] HALO = halo();

    private final Matrix4f pose = new Matrix4f();
    private final Matrix4f spin = new Matrix4f();
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f position = new Vector3f();

    private static float[] surface() {
        // Only the front hemisphere is visible. Its curved depth still clips against entities and blocks.
        Sphere globe = new Sphere(24, SECTORS);
        int count = globe.vertexCount() / 2;
        float[] vertices = new float[count * STRIDE];
        for (int i = 0; i < count; i++) {
            double angle = Math.atan2(-globe.z(i), globe.x(i));
            double depth = globe.y(i);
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
            color = mix(color, edge, Math.exp(-115 * Math.pow(depth, 4)));
            put(vertices, i, (float) globe.x(i), (float) -globe.z(i), (float) depth, color, 255);
        }
        return vertices;
    }

    public DreamOrbRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override public Identifier getTexture(DreamOrbEntity orb) { return WHITE; }

    @Override public void render(DreamOrbEntity orb, float yaw, float delta, MatrixStack stack,
                                 VertexConsumerProvider consumers, int light) {
        Vec3d eye = dispatcher.camera.getPos();
        double dx = eye.x - MathHelper.lerp(delta, orb.prevX, orb.getX());
        double dy = eye.y - MathHelper.lerp(delta, orb.prevY, orb.getY());
        double dz = eye.z - MathHelper.lerp(delta, orb.prevZ, orb.getZ());
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < .65) return;
        float age = orb.age + delta;
        float radius = .405f * (float) Math.min(1, distance / 3);
        // Write depth for the entire globe so water and particles behind it cannot show through.
        VertexConsumer out = consumers.getBuffer(SOLID);
        pose.set(stack.peek().getPositionMatrix()).scale(radius)
                .rotate(rotation.rotationY((float) Math.atan2(dx, dz)))
                .rotate(rotation.rotationX((float) -Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        draw(out, spin.set(pose).rotate(rotation.rotationZ(.13f * age)), SURFACE);

        float pulse = 1 + .065f * MathHelper.sin(.5f * age);
        star(out, .37f * pulse, 1.005f, 0xffaf19, 0xff710b);
        VertexConsumer glow = consumers.getBuffer(GLOW);
        star(glow, .29f * pulse, 1.012f, 0xfff783, 0xffda30);
        star(glow, .19f * pulse, 1.02f, 0xfffee0, 0xffffaf);
        draw(glow, pose.rotate(rotation.rotationZ(-.18f * age)), HALO);
    }

    private static float[] halo() {
        float[] vertices = new float[SECTORS * 4 * STRIDE];
        for (int i = 0; i < SECTORS; i++) {
            for (int corner = 0; corner < 4; corner++) {
                float angle = MathHelper.TAU * (i + (corner >= 2 ? 1 : 0)) / SECTORS;
                float arc = .5f + .5f * MathHelper.cos(3 * angle);
                boolean outer = corner == 1 || corner == 2;
                float r = outer ? 1.06f + .15f * arc : .995f;
                int color = mix(0xa249ff, 0x49daff, .5 + .5 * MathHelper.sin(2 * angle));
                put(vertices, i * 4 + corner, r * MathHelper.cos(angle), r * MathHelper.sin(angle), 0,
                        color, outer ? 0 : 90 + (int) (110 * arc));
            }
        }
        return vertices;
    }

    private static void put(float[] vertices, int index, float x, float y, float z, int rgb, int alpha) {
        int i = index * STRIDE;
        vertices[i] = x;
        vertices[i + 1] = y;
        vertices[i + 2] = z;
        vertices[i + 3] = (rgb >> 16 & 255) / 255f;
        vertices[i + 4] = (rgb >> 8 & 255) / 255f;
        vertices[i + 5] = (rgb & 255) / 255f;
        vertices[i + 6] = alpha / 255f;
    }

    private void draw(VertexConsumer out, Matrix4f matrix, float[] vertices) {
        for (int i = 0; i < vertices.length; i += STRIDE) {
            matrix.transformPosition(vertices[i], vertices[i + 1], vertices[i + 2], position);
            out.vertex(position.x, position.y, position.z,
                    vertices[i + 3], vertices[i + 4], vertices[i + 5], vertices[i + 6],
                    .5f, .5f, OverlayTexture.DEFAULT_UV, LightmapTextureManager.MAX_LIGHT_COORDINATE, 0, 1, 0);
        }
    }

    private void star(VertexConsumer out, float size, float z, int body, int tip) {
        for (int i = 0; i < 4; i++) {
            int x = i == 0 ? 1 : i == 2 ? -1 : 0;
            int y = i == 1 ? 1 : i == 3 ? -1 : 0;
            float w = size * .23f;
            vertex(out, 0, 0, z, 0xfffdeb);
            vertex(out, w * (x + y), w * (y - x), z, body);
            vertex(out, x * size, y * size, z, tip);
            vertex(out, w * (x - y), w * (y + x), z, body);
        }
    }

    private static int mix(int a, int b, double t) {
        return ColorHelper.Argb.lerp((float) t, a, b);
    }

    private void vertex(VertexConsumer out, float x, float y, float z, int rgb) {
        pose.transformPosition(x, y, z, position);
        out.vertex(position.x, position.y, position.z,
                (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1,
                .5f, .5f, OverlayTexture.DEFAULT_UV, LightmapTextureManager.MAX_LIGHT_COORDINATE, 0, 1, 0);
    }
}
