package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** The opening animation uses the same model origin for both halves of the box. */
public final class FigurineBoxModels {
    private static final Identifier HELD = new Identifier("ssc_addon", "item/figurine_blind_box/held");
    private static final Identifier BODY = new Identifier("ssc_addon", "item/figurine_blind_box/body");
    private static final Identifier LID = new Identifier("ssc_addon", "item/figurine_blind_box/lid");
    private static FigurineReveal.HandPose lastPose;
    private static long poseTime;
    private static int ownerId;

    private FigurineBoxModels() {}

    public static void register() {
        ModelLoadingPlugin.register(context -> context.addModels(HELD, BODY, LID));
    }

    public static BakedModel held() { return model(HELD); }
    public static BakedModel body() { return model(BODY); }
    public static BakedModel lid() { return model(LID); }

    public static BakedModel inHand(ModelTransformationMode mode, boolean left, MatrixStack matrices) {
        BakedModel box = held();
        var mc = MinecraftClient.getInstance();
        var player = mc.player;
        if (player == null || !player.getActiveItem().isOf(RegAddonItems.FIGURINE_BLIND_BOX)
                || (player.getActiveHand() == Hand.MAIN_HAND) != (player.getMainArm() == (left ? Arm.LEFT : Arm.RIGHT))) {
            return box;
        }

        // Sample the actual charged hand, including view bob and the model's first-person display transform.
        matrices.push();
        try {
            box.getTransformation().getTransformation(mode).apply(left, matrices);
            var view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(matrices.peek().getPositionMatrix());
            var projection = RenderSystem.getProjectionMatrix();
            var center = projection.transform(view.transform(new Vector4f(0, 0, 0, 1)));
            if (center.w <= 0 || !center.isFinite()) return box;
            var window = mc.getWindow();
            float width = window.getScaledWidth(), height = window.getScaledHeight();
            float unit = FigurineReveal.stageScale(width, height);
            float x = center.x / center.w * width * .5f / unit;
            float y = (.085f - center.y / center.w * .5f) * height / unit;
            float size = projection.m11() * view.getScale(new Vector3f()).y / center.w * height * .5f / unit;
            var rotation = view.getUnnormalizedRotation(new Quaternionf()).normalize();
            if (Math.abs(x) < width / unit * .55f && Math.abs(y) < 200 && size > 8 && size < 240 && rotation.isFinite()) {
                lastPose = new FigurineReveal.HandPose(left ? -1 : 1, x, y, size, rotation);
                ownerId = player.getId();
                poseTime = Util.getMeasuringTimeMs();
            }
        } finally {
            matrices.pop();
        }
        return box;
    }

    static FigurineReveal.HandPose release(int playerId, float side) {
        var pose = lastPose;
        lastPose = null;
        if (pose != null && ownerId == playerId && pose.side() == side && Util.getMeasuringTimeMs() - poseTime < 500
                && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) return pose;
        return FigurineReveal.HandPose.fallback(side);
    }

    private static BakedModel model(Identifier id) {
        var manager = MinecraftClient.getInstance().getBakedModelManager();
        BakedModel model = ((FabricBakedModelManager) manager).getModel(id);
        return model != null ? model : manager.getMissingModel();
    }
}
