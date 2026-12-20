package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.entity.FrostWallPillarEntity;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FrostWallSpell;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class FrostWallClient {
    private static final DustParticleEffect FROST = new DustParticleEffect(new Vector3f(.43f, .91f, 1f), .8f);

    private FrostWallClient() {}

    public static EntityRenderer<FrostWallPillarEntity> createRenderer(EntityRendererFactory.Context context) {
        return new Renderer(context);
    }

    static void preview(ClientPlayerEntity player, FrostWallSpell spell, int level) {
        for (Vec3d feet : spell.preview(player, level)) {
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    player.getWorld().addParticle(FROST, feet.x + x * .42, feet.y + .08, feet.z + z * .42, 0, 0, 0);
                }
            }
        }
    }

    private static final class Renderer extends GeoEntityRenderer<FrostWallPillarEntity> {
        private Renderer(EntityRendererFactory.Context context) {
            super(context, new Model());
            shadowRadius = 0;
        }

        @Override protected void applyRotations(FrostWallPillarEntity pillar, MatrixStack matrices,
                                                float age, float yaw, float tickDelta) {
            // Blockbench 中是完整的一面冰壁。将各段的局部原点移回墙心，使相邻纹理连续。
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-pillar.getYaw()));
            matrices.translate(pillar.columnOffset(), -.01f, 0);
        }
    }

    private static final class Model extends GeoModel<FrostWallPillarEntity> {
        private static final Identifier MODEL = new Identifier("ssc_addon", "geo/frost_wall_pillar.geo.json");
        private static final Identifier ANIMATION = new Identifier("ssc_addon", "animations/frost_wall_pillar.animation.json");
        private static final Identifier ICE = new Identifier("ssc_addon", "textures/entity/frost_wall_pillar.png");
        private static final Identifier CRACKED = new Identifier("ssc_addon", "textures/entity/frost_wall_pillar_cracked.png");
        private static final String[] SECTIONS = {"left_edge", "left", "center", "right", "right_edge"};

        @Override
        public void setCustomAnimations(FrostWallPillarEntity pillar, long instanceId,
                                        AnimationState<FrostWallPillarEntity> state) {
            super.setCustomAnimations(pillar, instanceId, state);
            int visible = pillar.columnOffset() + 2;
            for (int i = 0; i < SECTIONS.length; i++) {
                getAnimationProcessor().getBone(SECTIONS[i]).setHidden(i != visible);
            }
        }

        @Override public Identifier getModelResource(FrostWallPillarEntity pillar) { return MODEL; }
        @Override public Identifier getAnimationResource(FrostWallPillarEntity pillar) { return ANIMATION; }
        @Override public Identifier getTextureResource(FrostWallPillarEntity pillar) {
            return pillar.cracked() ? CRACKED : ICE;
        }
        @Override public RenderLayer getRenderType(FrostWallPillarEntity pillar, Identifier texture) {
            return RenderLayer.getEntityCutout(texture);
        }
    }
}
