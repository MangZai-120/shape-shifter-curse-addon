package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.GeoBoneCubes;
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

import static net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView.ease;

/** Render-thread workspace shared by the stems in one draw, with no retained player or buffer. */
final class BoughVines {
    private static final Identifier MODEL = new Identifier("ssc_addon", "geo/binding_vine.geo.json");
    private static final RenderLayer LAYER = RenderLayer.getEntityCutout(
            new Identifier("ssc_addon", "textures/entity/bough/vine_blocks.png"));
    private enum Binding { ANKLE, TORSO, WRIST }

    private final GeoBoneCubes geometry = new GeoBoneCubes();
    private BakedGeoModel baked;
    private GeoBone stem, moss, knot, leaf, bud;

    private final Vector3f anchor = new Vector3f(), contact = new Vector3f();
    private final Vector3f point = new Vector3f(), previous = new Vector3f();
    private final Vector3f tangent = new Vector3f(), axis = new Vector3f(), across = new Vector3f();
    private final Vector3f out = new Vector3f(), leafSide = new Vector3f(), leafNormal = new Vector3f();
    private final Matrix3f basis = new Matrix3f(), normals = new Matrix3f();
    private final Matrix4f local = new Matrix4f(), position = new Matrix4f();

    private record Draw(Matrix4f position, Matrix3f normals, VertexConsumer vertices, int light, boolean perspective) {}

    private Draw prepare(MatrixStack.Entry entry, VertexConsumerProvider buffers, int light) {
        var current = GeckoLibCache.getBakedModels().get(MODEL);
        if (current == null) throw new IllegalStateException("Missing " + MODEL);
        if (current != baked) {
            stem = bone(current, "stem");
            moss = bone(current, "moss");
            knot = bone(current, "knot");
            leaf = bone(current, "leaf");
            bud = bone(current, "bud");
            baked = current;
        }
        return new Draw(entry.getPositionMatrix(), entry.getNormalMatrix(), buffers.getBuffer(LAYER), light,
                RenderSystem.getProjectionMatrix().m33() == 0);
    }

    private static GeoBone bone(BakedGeoModel model, String name) {
        return model.getBone(name).orElseThrow(() -> new IllegalStateException(MODEL + " missing bone " + name));
    }

    void render(MatrixStack.Entry entry, VertexConsumerProvider buffers, int light, float time, Matrix4f waist,
                Matrix4f rightArm, Matrix4f leftArm, Matrix4f rightLeg, Matrix4f leftLeg) {
        Draw draw = prepare(entry, buffers, light);
        wrap(draw, time, Binding.ANKLE, rightLeg, 1, 0, .94f, -9.5f, -2, .82f, 10, 3);
        wrap(draw, time, Binding.ANKLE, leftLeg, -1, 1.42f, 2.26f, -10, -2.5f, .86f, 11, -4);
        wrap(draw, time, Binding.TORSO, waist, 1, 2.14f, 4.13f, -.6f, 11.9f, 1.16f, 13, 7);
        wrap(draw, time, Binding.TORSO, waist, -1, 2.83f, 4.57f, .7f, 10.8f, .91f, 14, -6);
        wrap(draw, time, Binding.WRIST, rightArm, 1, 3.84f, 5.48f, -9, -2.9f, .73f, 20, -8);
        wrap(draw, time, Binding.WRIST, leftArm, -1, 4.03f, 5.86f, -8.4f, -2.4f, .78f, 19, -11);
    }

    void bindFeet(MatrixStack.Entry entry, VertexConsumerProvider buffers, int light, int seed,
                  float age, float base, float radius, float height) {
        if (age <= 0) return;
        Draw draw = prepare(entry, buffers, light);
        float width = Math.min(.079f, radius * .18f);
        float length = 7 * ease(age, 0, 5);
        float sway = .08f * MathHelper.sin(age * .16f);
        for (int root = 0; root < 3; root++) {
            float start = seed + root * (MathHelper.TAU / 3);
            float top = height * (1 - root * .09f);
            begin(radius * 1.4f * MathHelper.cos(start), base, radius * 1.4f * MathHelper.sin(start));
            for (int i = 1; i <= 7 && i - 1 < length; i++) {
                float t = Math.min(i, length) / 7;
                float angle = start + (4.24f + sway) * t;
                float x = MathHelper.cos(angle), z = MathHelper.sin(angle);
                float reach = radius * (1 + .4f * (1-t) * (1-t) * (1-t) + .11f * MathHelper.sin(MathHelper.PI * t));
                point.set(x * reach, MathHelper.lerp(t, base, top), z * reach);
                if (!segment(draw, i + root * 5, width * (1 - .60f * t), base)) break;
                if (i == 3 || i == 6) {
                    float size = Math.min(.34f, radius * .78f) * ease(length, i, i + 1);
                    out.set(x, i == 6 ? 1.28f : .54f, z);
                    sprig(draw, size, i == 6);
                }
            }
        }
    }

    private void wrap(Draw draw, float time, Binding binding, Matrix4f bone, int side, float start, float caught,
                      float low, float high, float width, float groundX, float groundZ) {
        if (time <= start) return;
        boolean torso = binding == Binding.TORSO;
        int length = torso ? 25 : 17;
        float grown = length * ease(time, start, caught);
        float loose = 1 - ease(time, caught - .34f, caught + .21f);
        float sink = ease(time, 14.08f, 14.46f) * 8;
        float turn = torso ? 12.75f + side * .36f : 7.8f;
        float radius = (torso ? 5.4f : 3.14f) + loose * 1.8f;
        float depth = (torso ? 3.68f : 3.14f) + loose * 1.8f;
        float offset = binding == Binding.WRIST ? side * .82f : 0;
        float archHeight = 3.4f + .45f * MathHelper.sin(time * 4 + side);
        anchor.set(groundX * side, -2, groundZ);
        bone.transformPosition(contact.set(side * radius + offset, low, 0));
        begin(anchor.x, anchor.y - sink, anchor.z);
        for (int i = 1; i - 1 < grown; i++) {
            float step = Math.min(i, grown);
            float coil = Math.max(0, (step - 5) / (length - 5));
            float angle = turn * coil;
            if (step < 5) {
                float t = step / 5;
                point.set(anchor).lerp(contact, t);
                float arch = 4 * t * (1 - t);
                point.y += arch * (archHeight + 1.3f * MathHelper.sin(6 * t));
                point.z += arch * side * (2.4f + 1.55f * MathHelper.cos(6 * t));
            } else {
                bone.transformPosition(point.set(side * radius * MathHelper.cos(angle) + offset,
                        MathHelper.lerp(coil, low, high), depth * MathHelper.sin(angle)));
            }
            point.y -= sink;
            float thickness = width * (1 - .34f * coil) * (.38f + .62f * ease(grown - step, 0, 2.5f));
            if (!segment(draw, i + (side > 0 ? 4 : 0), thickness, -2)) break;
            if (i == 3 || i == 12 || torso && i == 22) {
                float size = ease(grown - step, 0, 1.8f) * (torso ? 5.2f : 4.2f);
                if (i == 3) out.set(side, .95f, -.3f);
                else bone.transformDirection(out.set(side * MathHelper.cos(angle), .48f, MathHelper.sin(angle)));
                sprig(draw, size, i == 22 || i == 3 && side > 0);
            }
        }
    }

    private void begin(float x, float y, float z) {
        previous.set(x, y, z);
        axis.set(0, 0, 1);
    }

    private boolean segment(Draw draw, int index, float width, float floor) {
        tangent.set(point).sub(previous);
        float length = tangent.length();
        if (length < .0001f) return false;
        tangent.div(length);
        // Keep the square faces aligned as each wrist turns over.
        if (Math.abs(tangent.dot(axis)) > .999f) {
            if (Math.abs(tangent.y) < .9f) axis.set(0, 1, 0);
            else axis.set(1, 0, 0);
        }
        axis.fma(-axis.dot(tangent), tangent).normalize();
        if (previous.y > floor || point.y > floor) {
            axis.cross(tangent, across);
            basis.setColumn(0, axis).setColumn(1, tangent).setColumn(2, across);
            // Each 2 x 4 x 2 block extends a little past its neighbours to close the outside of a bend.
            float joint = Math.min(width * .52f, length * .42f);
            local.set(basis).setTranslation(previous.x - tangent.x * joint,
                    previous.y - tangent.y * joint, previous.z - tangent.z * joint);
            GeoBone block = index % 7 == 0 ? knot : index % 3 == 0 ? moss : stem;
            drawBlock(draw, block, width * 16, (length + 2 * joint) * 4);
        }
        previous.set(point);
        return true;
    }

    private void sprig(Draw draw, float size, boolean golden) {
        if (size <= 0) return;
        out.normalize().fma(.28f, tangent).normalize();
        tangent.cross(out, leafNormal);
        if (leafNormal.lengthSquared() < .0001f) return;
        leafNormal.normalize();
        out.cross(leafNormal, leafSide);
        basis.setColumn(0, leafSide).setColumn(1, out).setColumn(2, leafNormal);
        local.set(basis).setTranslation(point);
        float scale = size * (16 / 5f);
        drawBlock(draw, golden ? bud : leaf, scale, scale);
    }

    private void drawBlock(Draw draw, GeoBone block, float width, float height) {
        draw.position.mul(local.scale(width, height, width), position);
        draw.normals.mul(basis, normals);
        geometry.draw(position, normals, block, draw.vertices, draw.light, OverlayTexture.DEFAULT_UV,
                1, 1, 1, 1, draw.perspective);
    }
}
