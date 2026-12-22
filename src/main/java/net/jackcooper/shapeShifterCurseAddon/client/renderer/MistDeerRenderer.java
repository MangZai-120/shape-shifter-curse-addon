package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.entity.MistDeerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class MistDeerRenderer extends GeoEntityRenderer<MistDeerEntity> {
    private static final Identifier MODEL = new Identifier("shape-shifter-curse", "geo/entity/sika_deer_spirit.geo.json");
    private static final Identifier FUR = new Identifier("ssc_addon", "textures/entity/mist_deer.png");
    private static final Identifier MOTION = new Identifier("shape-shifter-curse", "animations/sika_deer_spirit.animation.json");

    public MistDeerRenderer(EntityRendererFactory.Context context) {
        super(context, new GeoModel<>() {
            @Override public Identifier getModelResource(MistDeerEntity entity) { return MODEL; }
            @Override public Identifier getTextureResource(MistDeerEntity entity) { return FUR; }
            @Override public Identifier getAnimationResource(MistDeerEntity entity) { return MOTION; }
        });
        shadowRadius = 0;
    }

    @Override
    public RenderLayer getRenderType(MistDeerEntity entity, Identifier texture, VertexConsumerProvider buffers, float tickDelta) {
        return RenderLayer.getEntityTranslucent(texture);
    }
}
