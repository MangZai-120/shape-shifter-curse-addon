package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.FamiliarSoulEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class FamiliarSpiritRenderer extends GeoEntityRenderer<FamiliarSoulEntity> {
    private static final SpriteIdentifier SPIRIT = new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE,
            new Identifier("ssc_addon", "entity/familiar_spirit"));
    private final FlyingItemEntityRenderer<FamiliarSoulEntity> returningOrb;
    private BakedGeoModel sourceModel, coreFirstModel;

    public FamiliarSpiritRenderer(EntityRendererFactory.Context context) {
        super(context, new DefaultedEntityGeoModel<>(new Identifier("ssc_addon", "familiar_spirit")));
        returningOrb = new FlyingItemEntityRenderer<>(context, 1.1F, true);
        shadowRadius = 0;
    }

    static void prepareAnimation(MinecraftClient client) {
        // GeckoLib first loads the entity controller, Molang queries and keyframe evaluator on playback.
        // Evaluate the loop while joining, before the player can see a soul. The sample never enters the world.
        FamiliarSoulEntity sample = new FamiliarSoulEntity(SscAddon.FAMILIAR_SOUL_ENTITY, client.world);
        if (client.getEntityRenderDispatcher().getRenderer(sample) instanceof FamiliarSpiritRenderer renderer) {
            GeoModel<FamiliarSoulEntity> model = renderer.getGeoModel();
            model.getBakedModel(model.getModelResource(sample, renderer));
            for (int tick = 0; tick < 2; tick++) {
                sample.age = tick;
                model.handleAnimations(sample, renderer.getInstanceId(sample), new AnimationState<>(sample, 0, 0, 0, false));
            }
        }
    }

    @Override
    public void render(FamiliarSoulEntity spirit, float yaw, float delta, MatrixStack matrices,
                       VertexConsumerProvider buffers, int light) {
        if (spirit.isReturning()) returningOrb.render(spirit, yaw, delta, matrices, buffers, light);
        else super.render(spirit, yaw, delta, matrices, buffers, light);
    }

    @Override
    public Identifier getTexture(FamiliarSoulEntity spirit) {
        return SPIRIT.getAtlasId();
    }

    @Override
    public RenderLayer getRenderType(FamiliarSoulEntity spirit, Identifier texture, VertexConsumerProvider buffers, float delta) {
        // These atlas layers already have separate buffers in vanilla's world renderer.
        return TexturedRenderLayers.getEntitySolid();
    }

    @Override
    public void actuallyRender(MatrixStack matrices, FamiliarSoulEntity spirit, BakedGeoModel model, RenderLayer layer,
                               VertexConsumerProvider buffers, VertexConsumer vertices, boolean rerender, float delta,
                               int light, int overlay, float red, float green, float blue, float alpha) {
        if (model != sourceModel) {
            // GeckoLib bakes roots from a hash map. Keep the same animated bones and put glass last.
            List<GeoBone> roots = new ArrayList<>(model.topLevelBones());
            roots.sort(Comparator.comparing(bone -> "shell".equals(bone.getName())));
            coreFirstModel = new BakedGeoModel(List.copyOf(roots), model.properties());
            sourceModel = model;
        }
        if (layer == TexturedRenderLayers.getEntitySolid()) vertices = SPIRIT.getSprite().getTextureSpecificVertexConsumer(vertices);
        super.actuallyRender(matrices, spirit, coreFirstModel, layer, buffers, vertices, rerender, delta,
                light, overlay, red, green, blue, alpha);
    }

    @Override
    public void renderRecursively(MatrixStack matrices, FamiliarSoulEntity spirit, GeoBone bone, RenderLayer layer,
                                  VertexConsumerProvider buffers, VertexConsumer vertices, boolean rerender, float delta,
                                  int light, int overlay, float red, float green, float blue, float alpha) {
        if ("shell".equals(bone.getName()) && !rerender) {
            layer = TexturedRenderLayers.getEntityTranslucentCull();
            vertices = SPIRIT.getSprite().getTextureSpecificVertexConsumer(buffers.getBuffer(layer));
            int ambient = Math.max(LightmapTextureManager.getBlockLightCoordinates(light),
                    LightmapTextureManager.getSkyLightCoordinates(light) - spirit.getWorld().getAmbientDarkness());
            float shade = 0.68F + 0.32F * ambient / 15F;
            red *= shade;
            green *= shade;
            blue *= shade;
        }
        super.renderRecursively(matrices, spirit, bone, layer, buffers, vertices, rerender, delta,
                LightmapTextureManager.MAX_LIGHT_COORDINATE, overlay, red, green, blue, alpha);
    }
}
