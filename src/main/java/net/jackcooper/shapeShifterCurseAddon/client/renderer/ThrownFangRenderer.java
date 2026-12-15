package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.jackcooper.shapeShifterCurseAddon.entity.ThrownFangEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** 按物品贴图透明轮廓烘焙厚度。模型只按飞行方向摆正，不随时间翻滚。 */
public final class ThrownFangRenderer extends EntityRenderer<ThrownFangEntity> {
    private static final Identifier MODEL = new Identifier("ssc_addon", "item/fang_dart");

    public static void registerModel() {
        ModelLoadingPlugin.register(context -> context.addModels(MODEL));
    }

    public ThrownFangRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override public Identifier getTexture(ThrownFangEntity entity) {
        return PlayerScreenHandler.BLOCK_ATLAS_TEXTURE;
    }

    @Override public void render(ThrownFangEntity fang, float yaw, float delta, MatrixStack matrices,
                                 VertexConsumerProvider buffers, int light) {
        Vec3d pos = fang.getLerpedPos(delta);
        double distance = Math.sqrt(dispatcher.getSquaredDistanceToCamera(pos.x, pos.y, pos.z));
        if (distance < .65) return;
        float scale = Math.min(.74f, (float) (distance - .65) * .20f);
        Vec3d motion = fang.getVelocity();
        var client = MinecraftClient.getInstance();
        var manager = client.getBakedModelManager();
        var model = ((FabricBakedModelManager) manager).getModel(MODEL);
        matrices.push();
        matrices.scale(scale, scale, scale);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(motion.x, motion.z)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation((float) -Math.atan2(motion.y, motion.horizontalLength())));
        // 贴图右上角的镖尖指向局部 +Z，固定倾角让侧面和俯视都能看见镖身。
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(32));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45));
        matrices.translate(-.5, -.5, -.5);
        client.getBlockRenderManager().getModelRenderer().render(matrices.peek(),
                buffers.getBuffer(TexturedRenderLayers.getEntityCutout()), null,
                model != null ? model : manager.getMissingModel(), 1, 1, 1, light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
        super.render(fang, yaw, delta, matrices, buffers, light);
    }
}
