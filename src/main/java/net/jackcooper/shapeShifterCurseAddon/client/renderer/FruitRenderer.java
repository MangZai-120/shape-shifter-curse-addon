package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

abstract class FruitRenderer<T extends Entity & GeoEntity> extends GeoEntityRenderer<T> {
    private final List<MatrixStack> boneMatrices = new ArrayList<>();
    private int depth;
    private final MatrixStack cubeMatrices = new MatrixStack();
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f normal = new Vector3f();
    private final Vector4f position = new Vector4f();

    FruitRenderer(EntityRendererFactory.Context context, GeoModel<T> model) {
        super(context, model);
    }

    private static void copyPose(MatrixStack source, MatrixStack target) {
        var entry = source.peek();
        target.peek().getPositionMatrix().set(entry.getPositionMatrix());
        target.peek().getNormalMatrix().set(entry.getNormalMatrix());
    }

    @Override public void renderRecursively(MatrixStack matrices, T fruit, GeoBone bone, RenderLayer layer,
            VertexConsumerProvider vertices, VertexConsumer buffer, boolean reRender, float delta, int light,
            int overlay, float red, float green, float blue, float alpha) {
        if (bone.isTrackingMatrices() || !getRenderLayers().isEmpty()) {
            super.renderRecursively(matrices, fruit, bone, layer, vertices, buffer, reRender, delta,
                    light, overlay, red, green, blue, alpha);
            return;
        }
        // Siblings share storage, while each ancestor keeps its pose until its last child is drawn.
        if (depth == boneMatrices.size()) boneMatrices.add(new MatrixStack());
        MatrixStack pose = boneMatrices.get(depth);
        copyPose(matrices, pose);
        RenderUtils.translateMatrixToBone(pose, bone);
        RenderUtils.translateToPivotPoint(pose, bone);
        // Match GeckoLib's Z, Y, X transforms. MatrixStack consumes each rotation immediately.
        if (bone.getRotZ() != 0) pose.multiply(rotation.rotationZ(bone.getRotZ()));
        if (bone.getRotY() != 0) pose.multiply(rotation.rotationY(bone.getRotY()));
        if (bone.getRotX() != 0) pose.multiply(rotation.rotationX(bone.getRotX()));
        RenderUtils.scaleMatrixForBone(pose, bone);
        RenderUtils.translateAwayFromPivotPoint(pose, bone);
        renderCubesOfBone(pose, bone, buffer, light, overlay, red, green, blue, alpha);
        if (bone.isHidingChildren()) return;
        var children = bone.getChildBones();
        depth++;
        try {
            for (int i = 0; i < children.size(); i++) {
                renderRecursively(pose, fruit, children.get(i), layer, vertices, buffer, reRender, delta,
                        light, overlay, red, green, blue, alpha);
            }
        } finally {
            depth--;
        }
    }

    @Override public void renderCubesOfBone(MatrixStack matrices, GeoBone bone, VertexConsumer buffer, int light,
            int overlay, float red, float green, float blue, float alpha) {
        if (bone.isHidden()) return;
        var cubes = bone.getCubes();
        for (int i = 0; i < cubes.size(); i++) {
            renderCube(matrices, cubes.get(i), buffer, light, overlay, red, green, blue, alpha);
        }
    }

    @Override public void renderCube(MatrixStack matrices, GeoCube cube, VertexConsumer buffer, int light,
                                     int overlay, float red, float green, float blue, float alpha) {
        // Preserve cube-local transforms, including those supplied by resource packs.
        if (cube.rotation().lengthSquared() != 0 || cube.pivot().lengthSquared() != 0) {
            copyPose(matrices, cubeMatrices);
            matrices = cubeMatrices;
            RenderUtils.translateToPivotPoint(matrices, cube);
            RenderUtils.rotateMatrixAroundCube(matrices, cube);
            RenderUtils.translateAwayFromPivotPoint(matrices, cube);
        }
        var entry = matrices.peek();
        for (var face : cube.quads()) {
            if (face == null) continue;
            entry.getNormalMatrix().transform(face.normal(), normal);
            RenderUtils.fixInvertedFlatCube(cube, normal);
            for (var vertex : face.vertices()) {
                entry.getPositionMatrix().transform(position.set(vertex.position(), 1f));
                buffer.vertex(position.x, position.y, position.z, red, green, blue, alpha, vertex.texU(),
                        vertex.texV(), overlay, light, normal.x, normal.y, normal.z);
            }
        }
    }
}
