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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

abstract class FruitRenderer<T extends Entity & GeoEntity> extends GeoEntityRenderer<T> {
    private final List<MatrixStack> boneMatrices = new ArrayList<>();
    private int depth;
    private final GeoBoneCubes geometry = new GeoBoneCubes();
    private final Quaternionf rotation = new Quaternionf();

    FruitRenderer(EntityRendererFactory.Context context, GeoModel<T> model) {
        super(context, model);
    }

    // Prepare only the baked tracks. Playing them here would advance the model clock
    // and could trigger sounds or particles from a resource pack before a real spawn.
    static <T extends Entity & GeoEntity> void prepareModel(GeoModel<T> model, T sample) {
        model.getBakedModel(model.getModelResource(sample));
        var animations = GeckoLibCache.getBakedAnimations().get(model.getAnimationResource(sample));
        if (animations != null) {
            for (String name : animations.animations().keySet()) model.getAnimation(sample, name);
        }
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
        if (bone.getPosX() != 0 || bone.getPosY() != 0 || bone.getPosZ() != 0) {
            RenderUtils.translateMatrixToBone(pose, bone);
        }
        RenderUtils.translateToPivotPoint(pose, bone);
        // Match GeckoLib's Z, Y, X transforms. MatrixStack consumes each rotation immediately.
        if (bone.getRotZ() != 0) pose.multiply(rotation.rotationZ(bone.getRotZ()));
        if (bone.getRotY() != 0) pose.multiply(rotation.rotationY(bone.getRotY()));
        if (bone.getRotX() != 0) pose.multiply(rotation.rotationX(bone.getRotX()));
        if (bone.getScaleX() != 1 || bone.getScaleY() != 1 || bone.getScaleZ() != 1) {
            RenderUtils.scaleMatrixForBone(pose, bone);
        }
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
        if (!bone.isHidden()) geometry.draw(matrices, bone, buffer, light, overlay, red, green, blue, alpha);
    }
}
