package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.block.OrcafisHeadBlockEntity;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlockEntities;
import net.jackcooper.shapeShifterCurseAddon.client.model.OrcafisModel;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.SkullBlock;
import net.minecraft.block.WallSkullBlock;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.RotationPropertyHelper;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.RenderUtils;

public final class OrcafisHeadRenderer implements BlockEntityRenderer<OrcafisHeadBlockEntity> {
    private final OrcafisModel model = new OrcafisModel();
    private final GeoObjectRenderer<OrcafisEntity> geometry = new GeoObjectRenderer<>(model);

    public static void register() {
        BlockEntityRendererFactories.register(RegAddonBlockEntities.ORCAFIS_HEAD, context -> new OrcafisHeadRenderer());
    }

    @Override public void render(OrcafisHeadBlockEntity head, float tickDelta, MatrixStack matrices,
                                 VertexConsumerProvider vertices, int light, int overlay) {
        BlockState state = head.getCachedState();
        boolean wall = state.contains(WallSkullBlock.FACING);
        int rotation = wall ? RotationPropertyHelper.fromDirection(state.get(WallSkullBlock.FACING).getOpposite())
                : state.get(SkullBlock.ROTATION);

        // Use only the baked cubes. The living Orcafis animates these same bones.
        model.getBakedModel(OrcafisModel.GEO);
        GeoBone jaw = bone("shore_jaw");
        VertexConsumer buffer = vertices.getBuffer(RenderLayer.getEntityCutout(OrcafisModel.LAND_SKIN));
        matrices.push();
        matrices.translate(0.5, wall ? 0.25 : 0, 0.5);
        matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(RotationPropertyHelper.toDegrees(rotation)));
        // Bottom center of the 8 x 8 x 16 head in orcafis.geo.json. Its back is flush with the wall.
        matrices.translate(0, -98.79703 / 16, -11.28202 / 16);
        geometry.renderCubesOfBone(matrices, jaw, buffer, light, overlay, 1, 1, 1, 1);

        // Lift the upper jaw around the hinge so the lower jaw stays on the ground.
        float opening = (1 - MathHelper.cos(head.poweredTicks(tickDelta) * MathHelper.TAU / 10)) * 0.2F;
        RenderUtils.translateToPivotPoint(matrices, jaw);
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(opening));
        RenderUtils.translateAwayFromPivotPoint(matrices, jaw);
        geometry.renderCubesOfBone(matrices, bone("Head"), buffer, light, overlay, 1, 1, 1, 1);
        geometry.renderCubesOfBone(matrices, bone("dorsal_fin"), buffer, light, overlay, 1, 1, 1, 1);
        matrices.pop();
    }

    private GeoBone bone(String name) {
        return model.getBone(name).orElseThrow(() -> new IllegalStateException(OrcafisModel.GEO + " missing bone " + name));
    }
}
