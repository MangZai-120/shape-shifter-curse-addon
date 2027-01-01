package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

/** Two runners and a thinner counter-wound tendril wind around the victim. A short pair of shoots marks a buried seed. */
public final class GrudgeVineRenderer {
    private static final Identifier MODEL = new Identifier("ssc_addon", "geo/grudge_vine.geo.json");
    private static final RenderLayer VINE = RenderLayer.getEntityCutout(
            new Identifier("ssc_addon", "textures/entity/grudge_vine.png"));

    private final GeoBoneCubes cubes = new GeoBoneCubes();
    private final Vector3f last = new Vector3f(), tip = new Vector3f(), axis = new Vector3f();
    private final Vector3f side = new Vector3f(), outward = new Vector3f();
    private final Matrix3f basis = new Matrix3f(), normals = new Matrix3f();
    private final Matrix4f local = new Matrix4f(), position = new Matrix4f();
    private BakedGeoModel baked;
    private GeoBone bark, grain, leaf, shoot;

    private record Draw(MatrixStack.Entry base, VertexConsumer buffer, int light, boolean perspective) {}

    private Draw prepare(MatrixStack.Entry base, VertexConsumerProvider buffers, int light) {
        var current = GeckoLibCache.getBakedModels().get(MODEL);
        if (current == null) throw new IllegalStateException("Missing " + MODEL);
        if (baked != current) {
            bark = requireBone(current, "bark");
            grain = requireBone(current, "grain");
            leaf = requireBone(current, "leaf");
            shoot = requireBone(current, "shoot");
            baked = current;
        }
        return new Draw(base, buffers.getBuffer(VINE), light, RenderSystem.getProjectionMatrix().m33() == 0);
    }

    private static GeoBone requireBone(BakedGeoModel model, String name) {
        return model.getBone(name).orElseThrow(() -> new IllegalStateException(MODEL + " missing " + name));
    }

    public void marker(MatrixStack.Entry base, VertexConsumerProvider buffers, int seed, float time) {
        Draw draw = prepare(base, buffers, 0xF000F0);
        float yaw = (seed & 255) * MathHelper.TAU / 256;
        float sway = MathHelper.sin(time * .13f + yaw) * .1f;
        tip.set(0, -.016f, 0);
        sprig(draw, yaw, .6f + sway, .21f, leaf);
        sprig(draw, yaw + MathHelper.PI, .38f - sway, .18f, leaf);
        sprig(draw, yaw + 1.4f, 1.23f + sway, .17f, shoot);
    }

    public void bind(MatrixStack.Entry base, VertexConsumerProvider buffers, int light, int seed,
                     float time, float growth, float width, float height) {
        if (growth <= 0) return;
        Draw draw = prepare(base, buffers, light);
        cubes.beginBatch(draw.buffer);
        try {
            bindStrands(draw, seed, time, growth, width, height);
        } finally {
            cubes.endBatch();
        }
    }

    private void bindStrands(Draw draw, int seed, float time, float growth, float width, float height) {
        float turn = seed * 2.4f + .045f * MathHelper.sin(time * .16f);
        float radius = width * (.618f + .215f * (1 - growth));
        float thickness = Math.min(.066f, width * .105f);
        float length = growth * growth * (3 - 2 * growth) * 11;
        for (int strand = 0; strand < 3; strand++) {
            boolean crossing = strand == 2;
            float sign = crossing ? -1 : 1;
            float start = turn + (crossing ? MathHelper.HALF_PI : strand * MathHelper.PI);
            float reach = radius + (crossing ? thickness * .88f : 0);
            last.set(MathHelper.cos(start) * reach * 1.36f, -.035f, MathHelper.sin(start) * reach * 1.36f);
            for (int i = 0; i < length; i++) {
                float t = Math.min(i + 1, length) / 11;
                float yaw = start + sign * t * 5.72f;
                float r = reach * (1 + .36f * (1-t) * (1-t) * (1-t));
                tip.set(r * MathHelper.cos(yaw), height * (.73f - strand * .085f) * t - .035f, r * MathHelper.sin(yaw));
                segment(draw, thickness * (crossing ? .66f : 1) * (1 - t * .49f), sign);
                last.set(tip);
                if (i == 10 || !crossing && (i == 3 || i == 7)) {
                    float size = Math.min(.235f, width * .34f) * MathHelper.clamp(length - i, 0, 1);
                    sprig(draw, yaw + sign * .43f, .7f + .08f * MathHelper.sin(time * .2f + i), size, leaf);
                    if (i == 10) sprig(draw, yaw - sign * .39f, .98f, size * .81f, shoot);
                }
            }
        }
    }

    private void segment(Draw draw, float radius, float sign) {
        axis.set(tip).sub(last);
        float span = axis.length();
        if (span < .0001f) return;
        axis.div(span);
        // GeckoLib mirrors X on the baked cubes. Keep the raised grain on the outside of both windings.
        side.set(-axis.z * sign, 0, axis.x * sign).normalize();
        float joint = Math.min(span * .32f, radius * .51f);
        orient(draw, last, -joint, radius * 16, (span + 2 * joint) * 3.2f);
        paint(draw, bark, .88f, .94f, 1f);
        paint(draw, grain, 1f, 1f, .95f);
    }

    private void sprig(Draw draw, float yaw, float tilt, float size, GeoBone part) {
        if (size <= .001f) return;
        float x = MathHelper.cos(yaw), z = MathHelper.sin(yaw), slope = MathHelper.cos(tilt);
        axis.set(slope * x, MathHelper.sin(tilt), slope * z);
        side.set(z, 0, -x);
        orient(draw, tip, 0, size * 3.2f, size * 3.2f);
        if (part == leaf) paint(draw, leaf, .93f, 1f, .86f);
        else paint(draw, shoot, 1f, 1f, .84f);
    }

    private void orient(Draw draw, Vector3f origin, float offset, float width, float height) {
        side.cross(axis, outward);
        basis.setColumn(0, side).setColumn(1, axis).setColumn(2, outward);
        local.set(basis).setTranslation(origin).translate(0, offset, 0).scale(width, height, width);
        draw.base.getPositionMatrix().mul(local, position);
        draw.base.getNormalMatrix().mul(basis, normals);
    }

    private void paint(Draw draw, GeoBone part, float red, float green, float blue) {
        cubes.draw(position, normals, part, draw.buffer, draw.light, OverlayTexture.DEFAULT_UV,
                red, green, blue, 1, draw.perspective);
    }
}
