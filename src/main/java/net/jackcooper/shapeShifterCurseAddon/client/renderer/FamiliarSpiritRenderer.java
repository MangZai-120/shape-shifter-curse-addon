package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.entity.FamiliarSoulEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class FamiliarSpiritRenderer extends GeoEntityRenderer<FamiliarSoulEntity> {
    private final FlyingItemEntityRenderer<FamiliarSoulEntity> returningOrb;

    public FamiliarSpiritRenderer(EntityRendererFactory.Context context) {
        super(context, new DefaultedEntityGeoModel<>(new Identifier("ssc_addon", "familiar_spirit")));
        returningOrb = new FlyingItemEntityRenderer<>(context, 1.1F, true);
        shadowRadius = 0;
    }

    @Override
    public void render(FamiliarSoulEntity spirit, float yaw, float delta, MatrixStack matrices,
                       VertexConsumerProvider buffers, int light) {
        if (spirit.isReturning()) returningOrb.render(spirit, yaw, delta, matrices, buffers, light);
        else super.render(spirit, yaw, delta, matrices, buffers, light);
    }

    @Override
    public RenderLayer getRenderType(FamiliarSoulEntity spirit, Identifier texture, VertexConsumerProvider buffers, float delta) {
        // The opaque core has its own painted facets. This vanilla pass preserves their light and writes depth.
        return RenderLayer.getEntityAlpha(texture);
    }

    @Override
    public void renderRecursively(MatrixStack matrices, FamiliarSoulEntity spirit, GeoBone bone, RenderLayer layer,
                                  VertexConsumerProvider buffers, VertexConsumer vertices, boolean secondPass,
                                  float delta, int light, int overlay, float red, float green, float blue, float alpha) {
        // Draw the opaque core into depth before blending the enclosing glass, from any viewing angle.
        if (secondPass != bone.getName().equals("shell")) return;
        super.renderRecursively(matrices, spirit, bone, layer, buffers, vertices, secondPass, delta,
                secondPass ? light : LightmapTextureManager.MAX_LIGHT_COORDINATE, overlay, red, green, blue, alpha);
    }

    @Override
    public void applyRenderLayers(MatrixStack matrices, FamiliarSoulEntity spirit, BakedGeoModel model, RenderLayer base,
                                  VertexConsumerProvider buffers, VertexConsumer vertices, float delta, int light, int overlay) {
        super.applyRenderLayers(matrices, spirit, model, base, buffers, vertices, delta, light, overlay);
        RenderLayer glass = RenderLayer.getEntityTranslucentEmissive(getTexture(spirit));
        int ambient = Math.max(LightmapTextureManager.getBlockLightCoordinates(light),
                LightmapTextureManager.getSkyLightCoordinates(light) - spirit.getWorld().getAmbientDarkness());
        // Vary the glass brightness without turning its cyan edges yellow in block light.
        float shade = 0.68F + 0.32F * ambient / 15F;
        reRender(model, matrices, buffers, spirit, glass, buffers.getBuffer(glass), delta, light, overlay, shade, shade, shade, 1);
    }
}
