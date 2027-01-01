package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.network.SustainedVisuals.View;
import net.jackcooper.shapeShifterCurseAddon.network.VisualRecipe.Kind;
import net.jackcooper.shapeShifterCurseAddon.util.IrisShadowPassDetector;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.List;

public final class CrownwoodVisuals {
    private static final Identifier MODEL = new Identifier("ssc_addon", "geo/effect/crownwood.geo.json");
    private static final RenderLayer LAYER = RenderLayer.getEntityTranslucent(
            new Identifier("ssc_addon", "textures/effect/crownwood.png"));
    private static final GeoBoneCubes CUBES = new GeoBoneCubes();
    private static final GrudgeVineRenderer ROOTS = new GrudgeVineRenderer();
    private static final MatrixStack PLANT_POSE = new MatrixStack();
    private static BakedGeoModel cached;
    private static GeoBone shield;
    private static Plant sapling, flower;

    // Each cube rotates about its own pivot. Its pivot-to-corner radius bounds every rotation,
    // including resource-pack replacements. The entire plant then only sways around the Y axis.
    private record Plant(GeoBone bone, double radius, double bottom, double top) {
        static Plant measure(GeoBone bone) {
            double radius = 0, bottom = 0, top = 0;
            for (var cube : bone.getCubes()) {
                var pivot = cube.pivot();
                double x = pivot.x / 16, y = pivot.y / 16, z = pivot.z / 16;
                double extent = 0;
                for (var face : cube.quads()) {
                    if (face == null) continue;
                    for (var vertex : face.vertices()) {
                        var pos = vertex.position();
                        double dx = pos.x - x, dy = pos.y - y, dz = pos.z - z;
                        extent = Math.max(extent, dx * dx + dy * dy + dz * dz);
                    }
                }
                extent = Math.sqrt(extent) + 1.0 / 64;
                radius = Math.max(radius, Math.hypot(x, z) + extent);
                bottom = Math.min(bottom, y - extent);
                top = Math.max(top, y + extent);
            }
            return new Plant(bone, radius, bottom, top);
        }

        Box bounds(double x, double y, double z, float size) {
            double r = radius * size;
            return new Box(x - r, y + bottom * size, z - r, x + r, y + top * size, z + r);
        }
    }

    private CrownwoodVisuals() {}

    private static void prepare() {
        var model = GeckoLibCache.getBakedModels().get(MODEL);
        if (model == null) throw new IllegalStateException("Missing " + MODEL);
        if (model == cached) return;
        shield = model.getBone("shield").orElseThrow();
        sapling = Plant.measure(model.getBone("sapling").orElseThrow());
        flower = Plant.measure(model.getBone("flower").orElseThrow());
        cached = model;
    }

    public static void render(WorldRenderContext context, List<View> views) {
        if (context.consumers() == null) return;
        var matrices = context.matrixStack();
        Vec3d eye = context.camera().getPos();
        float delta = context.tickDelta();
        for (View view : views) {
            Kind kind = view.key().kind();
            if (kind != Kind.CROWN_GUARD && kind != Kind.CROWN_GROVE && kind != Kind.CROWN_ROOT) continue;
            float age = context.world().getTime() - view.epoch() + delta;
            var owner = context.world().getEntityById(view.entityId());
            boolean wall = kind == Kind.CROWN_GUARD && view.duration() > 0;
            boolean fixed = kind == Kind.CROWN_GROVE || wall;
            if (!fixed && (owner == null || !owner.getUuid().equals(view.key().source()))) continue;
            Vec3d at = fixed ? view.pos() : owner.getLerpedPos(delta);
            if (at.squaredDistanceTo(eye) > 56 * 56) continue;
            float growth = wall ? 1 : MathHelper.clamp(age / 6, 0, 1);
            if (view.duration() > 0)
                growth = Math.min(growth, MathHelper.clamp((view.duration() - age) / 8, 0, 1));
            if (growth <= 0) continue;
            matrices.push();
            try {
                matrices.translate(at.x - eye.x, at.y - eye.y, at.z - eye.z);
                if (kind == Kind.CROWN_ROOT) {
                    ROOTS.bind(matrices.peek(), context.consumers(), 0xf000f0, owner.getId(), age, growth,
                            owner.getWidth(), Math.min(1.7f, owner.getHeight()));
                    continue;
                }
                prepare();
                var buffer = context.consumers().getBuffer(LAYER);
                if (kind == Kind.CROWN_GROVE) {
                    grove(context, view, matrices, buffer, growth, age);
                } else {
                    CUBES.beginBatch(buffer);
                    float yaw = wall ? (float) Math.toDegrees(view.outerRadius())
                            : MathHelper.lerpAngleDegrees(delta, owner.prevYaw, owner.getYaw());
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                    matrices.translate(0, 0, .85);
                    matrices.scale((.65f + growth * .35f) * (float) (view.radius() / 2.5), growth, 1);
                    boolean ownView = context.camera().getFocusedEntity() == owner && !context.camera().isThirdPerson();
                    draw(matrices, buffer, shield, growth * (ownView ? .15f : .38f));
                }
            } finally {
                matrices.pop();
                CUBES.endBatch();
            }
        }
    }

    // Place each sprout on the nearest surface. No blocks or display entities persist in the world.
    private static void grove(WorldRenderContext context, View view, MatrixStack matrices,
                              VertexConsumer buffer, float growth, float age) {
        var frustum = IrisShadowPassDetector.isShaderPackInUse() ? null : context.frustum();
        var parent = matrices.peek();
        var pose = PLANT_POSE.peek();
        var floor = new BlockPos.Mutable();
        for (int i = 0; i < 28; i++) {
            boolean tree = i < 10;
            float angle = tree ? i * MathHelper.TAU / 10 : i * 2.4f;
            double radius = tree ? view.radius() - .4 : 1.5 + (i * 13 % 17) * .26;
            double x = view.pos().x + MathHelper.sin(angle) * radius;
            double z = view.pos().z + MathHelper.cos(angle) * radius;
            floor.set(x, view.pos().y, z).move(Direction.UP);
            var state = context.world().getBlockState(floor);
            for (int k = 0; k < 5 && state.isAir(); k++)
                state = context.world().getBlockState(floor.move(Direction.DOWN));
            var ground = state.getCollisionShape(context.world(), floor);
            if (ground.isEmpty()) continue;
            double height = floor.getY() + ground.getMax(Direction.Axis.Y);
            if (!context.world().getBlockState(floor.move(Direction.UP)).isAir()) continue;
            float size = .82f + (i % 4) * .11f;
            Plant plant = tree ? sapling : flower;
            if (frustum != null && !frustum.isVisible(plant.bounds(x, height, z, size))) continue;
            pose.getPositionMatrix().set(parent.getPositionMatrix());
            pose.getNormalMatrix().set(parent.getNormalMatrix());
            PLANT_POSE.translate(x - view.pos().x, height - view.pos().y, z - view.pos().z);
            PLANT_POSE.multiply(RotationAxis.POSITIVE_Y.rotation(angle + MathHelper.sin(age * .07f + i) * .08f));
            PLANT_POSE.scale(size, size * growth, size);
            draw(PLANT_POSE, buffer, plant.bone, .84f * growth);
        }
    }

    private static void draw(MatrixStack matrices, VertexConsumer vertices, GeoBone bone, float alpha) {
        CUBES.draw(matrices, bone, vertices, 0xf000f0, OverlayTexture.DEFAULT_UV, 1, 1, 1, alpha);
    }
}
