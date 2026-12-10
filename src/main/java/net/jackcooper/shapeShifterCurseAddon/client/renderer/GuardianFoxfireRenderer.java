package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.entity.GuardianFoxfireEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public final class GuardianFoxfireRenderer extends EntityRenderer<GuardianFoxfireEntity> {
    private static final Identifier TEXTURE = new Identifier("ssc_addon","textures/entity/guardian_foxfire.png");
    public GuardianFoxfireRenderer(EntityRendererFactory.Context context) { super(context); }
    @Override public Identifier getTexture(GuardianFoxfireEntity entity) { return TEXTURE; }

    @Override public void render(GuardianFoxfireEntity entity, float yaw, float delta, MatrixStack matrices,
                                 VertexConsumerProvider buffers, int light) {
        matrices.push();
        matrices.multiply(dispatcher.getRotation());
        float scale = (float)(0.38 + 0.025 * Math.sin((entity.age + entity.getId() + delta) * 0.35));
        matrices.scale(scale, scale, scale);
        VertexConsumer buffer = buffers.getBuffer(RenderLayer.getEntityTranslucent(TEXTURE));
        MatrixStack.Entry pose = matrices.peek();
        vertex(buffer, pose, -0.5F, -0.5F, 0, 1);
        vertex(buffer, pose,  0.5F, -0.5F, 1, 1);
        vertex(buffer, pose,  0.5F,  0.5F, 1, 0);
        vertex(buffer, pose, -0.5F,  0.5F, 0, 0);
        matrices.pop();
        super.render(entity, yaw, delta, matrices, buffers, light);
    }
    private static void vertex(VertexConsumer buffer, MatrixStack.Entry pose, float x, float y, float u, float v) {
        buffer.vertex(pose.getPositionMatrix(),x,y,0).color(255,255,255,255).texture(u,v)
                .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(pose.getNormalMatrix(),0,0,1).next();
    }
}
