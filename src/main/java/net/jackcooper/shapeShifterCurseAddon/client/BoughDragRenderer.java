package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.UncheckedIOException;

import static net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView.ease;

public final class BoughDragRenderer implements SimpleSynchronousResourceReloadListener {
    // Only this renderer samples the human rig. Keep it out of GeckoLib's animation scan.
    private static final Identifier FILE = new Identifier("ssc_addon", "bough_root_drag.json");
    private static final String[] BONES = {"Root", "UpBody", "Legs", "head", "rightArm", "leftArm", "rightLeg", "leftLeg"};
    public static final BoughDragRenderer INSTANCE = new BoughDragRenderer();
    private final float[] pose = new float[BONES.length * BoughClips.STRIDE];
    private final Matrix4f[] transforms = new Matrix4f[BONES.length];
    private final Matrix4f identity = new Matrix4f();
    private final Matrix4f chest = new Matrix4f();
    private final Matrix3f partNormal = new Matrix3f();
    private final BoughVines vines = new BoughVines();
    private final ModelPart wide = skin(false), slim = skin(true);
    private BoughClips.Clip drag;

    private BoughDragRenderer() {
        for (int i = 0; i < transforms.length; i++) transforms[i] = new Matrix4f();
    }

    @Override public Identifier getFabricId() { return FILE; }

    @Override public void reload(ResourceManager manager) {
        try (var reader = manager.getResourceOrThrow(FILE).getReader()) {
            var animations = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
            drag = new BoughClips.Clip(animations.getAsJsonObject("tree_root_drag_v3_smooth_yank"), BONES);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ModelPart skin(boolean slim) {
        ModelPart model = PlayerEntityModel.getTexturedModelData(Dilation.NONE, slim).getRoot().createPart(64, 64);
        model.traverse().forEach(part -> part.setPivot(0, 0, 0));
        return model;
    }

    // Blockbench's free rig has a separate waist and leg pivot, both under the falling root.
    private Matrix4f bone(Matrix4f parent, int index, float x, float y) {
        int i = index * BoughClips.STRIDE;
        return transforms[index].set(parent).translate(x + pose[i + 3], y + pose[i + 4], pose[i + 5])
                .rotateZYX(pose[i + 2] * MathHelper.RADIANS_PER_DEGREE,
                        pose[i + 1] * MathHelper.RADIANS_PER_DEGREE, pose[i] * MathHelper.RADIANS_PER_DEGREE);
    }

    public static boolean underground(AbstractClientPlayerEntity player, float delta) {
        if (player.getVehicle() instanceof BrainFruitEntity fruit && fruit.sprouting()) return true;
        var scene = BoughAnimation.transformation(player);
        if (scene == null) return false;
        if (scene.dragging()) return scene.elapsed(delta) >= 14.32f * 20;
        // Form sync can precede the fruit passenger packet on an observing client.
        int arrival = scene.arrivalAge(player);
        return arrival >= 0 && arrival < 3;
    }

    public boolean render(AbstractClientPlayerEntity player, float delta, MatrixStack matrices,
                          VertexConsumerProvider buffers, int light) {
        var scene = BoughAnimation.transformation(player);
        if (scene == null || !scene.dragging()) return false;
        float seconds = scene.elapsed(delta) / 20f;
        if (player.isInvisibleTo(MinecraftClient.getInstance().player)) return true;
        drag.sample(seconds, pose);

        // Keep the chest above the terrain during the struggle. Release the offset on the final yank.
        float lift = (2 * ease(seconds, 0, .16f) + 2 * ease(seconds, 4.56f, 4.74f)
                + 4 * ease(seconds, 6.55f, 7.8f) + 4 * ease(seconds, 8.45f, 9.48f)
                + 2 * ease(seconds, 9.6f, 11.28f)) * (1 - ease(seconds, 14.1f, 14.36f));
        Matrix4f root = bone(identity, 0, 0, lift - .5f);
        Matrix4f waist = bone(root, 1, 0, 12);
        Matrix4f legs = bone(root, 2, 2, 12.5f);
        Matrix4f head = bone(waist, 3, 0, 12.5f);
        Matrix4f rightArm = bone(waist, 4, 5, 10.5f), leftArm = bone(waist, 5, -5, 10.5f);
        Matrix4f rightLeg = bone(legs, 6, 0, 0), leftLeg = bone(legs, 7, -4, 0);

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180 - scene.yaw));
        float pixel = .9375f / 16;
        matrices.scale(pixel, pixel, pixel);
        ModelPart model = "slim".equals(player.getModel()) ? slim : wide;
        VertexConsumer skin = buffers.getBuffer(RenderLayer.getEntityTranslucent(player.getSkinTexture()));
        part(matrices, skin, light, head, model.getChild("head"), model.getChild("hat"), player.isPartVisible(PlayerModelPart.HAT));
        part(matrices, skin, light, chest.set(waist).translate(0, 12.5f, 0), model.getChild("body"),
                model.getChild("jacket"), player.isPartVisible(PlayerModelPart.JACKET));
        part(matrices, skin, light, rightArm, model.getChild("right_arm"), model.getChild("right_sleeve"), player.isPartVisible(PlayerModelPart.RIGHT_SLEEVE));
        part(matrices, skin, light, leftArm, model.getChild("left_arm"), model.getChild("left_sleeve"), player.isPartVisible(PlayerModelPart.LEFT_SLEEVE));
        part(matrices, skin, light, rightLeg, model.getChild("right_leg"), model.getChild("right_pants"), player.isPartVisible(PlayerModelPart.RIGHT_PANTS_LEG));
        part(matrices, skin, light, leftLeg, model.getChild("left_leg"), model.getChild("left_pants"), player.isPartVisible(PlayerModelPart.LEFT_PANTS_LEG));
        vines.render(matrices.peek(), buffers, light, seconds, waist, rightArm, leftArm, rightLeg, leftLeg);
        matrices.pop();
        return true;
    }

    private void part(MatrixStack matrices, VertexConsumer skin, int light, Matrix4f bone,
                             ModelPart body, ModelPart clothing, boolean visible) {
        matrices.push();
        matrices.peek().getPositionMatrix().mul(bone);
        matrices.peek().getNormalMatrix().mul(partNormal.set(bone));
        matrices.scale(-16, -16, 16);
        body.render(matrices, skin, light, OverlayTexture.DEFAULT_UV);
        if (visible) clothing.render(matrices, skin, light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }
}
