package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.jackcooper.shapeShifterCurseAddon.block.OrcafisHeadBlockEntity;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlockEntities;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.client.model.OrcafisModel;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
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
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

public final class OrcafisHeadRenderer implements BlockEntityRenderer<OrcafisHeadBlockEntity> {
    private static final float OPEN = 37.5f * MathHelper.RADIANS_PER_DEGREE;
    private static final double CHIN = 11, HEEL = 5.01, DEPTH = 2.01;
    private final GeoBoneCubes geometry = new GeoBoneCubes();
    private BakedGeoModel baked;
    private GeoBone skull, jaw, tongue, fin;

    public static void register() {
        var renderer = new OrcafisHeadRenderer();
        BlockEntityRendererFactories.register(RegAddonBlockEntities.ORCAFIS_HEAD, context -> renderer);
        BuiltinItemRendererRegistry.DynamicItemRenderer itemRenderer = (stack, mode, matrices, vertices, light, overlay) -> {
            boolean father = stack.isOf(RegAddonItems.ORCAFIS_FATHER_HEAD);
            matrices.push();
            matrices.translate(0.5, 0.5, 0.5);
            if (father) scaleFather(matrices);
            matrices.translate(0, -101.72 / 16, -12.88 / 16);
            renderer.draw(matrices, vertices, light, overlay, OPEN, OPEN, father);
            matrices.pop();
        };
        BuiltinItemRendererRegistry.INSTANCE.register(RegAddonItems.ORCAFIS_HEAD, itemRenderer);
        BuiltinItemRendererRegistry.INSTANCE.register(RegAddonItems.ORCAFIS_FATHER_HEAD, itemRenderer);
    }

    private static void scaleFather(MatrixStack matrices) {
        float scale = OrcafisEntity.FATHER_SCALE;
        matrices.scale(scale, scale, scale);
    }

    @Override public void render(OrcafisHeadBlockEntity head, float tickDelta, MatrixStack matrices,
                                 VertexConsumerProvider vertices, int light, int overlay) {
        BlockState state = head.getCachedState();
        boolean wall = state.contains(WallSkullBlock.FACING);
        boolean father = state.isOf(RegAddonBlocks.ORCAFIS_FATHER_HEAD) || state.isOf(RegAddonBlocks.ORCAFIS_FATHER_WALL_HEAD);
        int rotation = wall ? RotationPropertyHelper.fromDirection(state.get(WallSkullBlock.FACING).getOpposite())
                : state.get(SkullBlock.ROTATION);
        float opening = (1 - MathHelper.cos(head.poweredTicks(tickDelta) * MathHelper.TAU / 10)) * (OPEN / 2);
        float tilt = wall ? opening : floorTilt(opening);
        double height = wall ? 8.32 : DEPTH * Math.cos(tilt) + CHIN * Math.sin(tilt);
        matrices.push();
        matrices.translate(0.5, 0, 0.5);
        matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(RotationPropertyHelper.toDegrees(rotation)));
        if (father) {
            // Keep the back of the skull on its support when the snout projects farther out.
            if (wall) matrices.translate(0, 0, (1 - OrcafisEntity.FATHER_SCALE) * .5);
            scaleFather(matrices);
        }
        matrices.translate(0, (height - 100.79703) / 16, -11.28202 / 16);
        draw(matrices, vertices, light, overlay, opening, tilt, father);
        matrices.pop();
    }

    // Rotate the whole head until the chin tip and the rear of the skull rest on the same plane.
    private static float floorTilt(float opening) {
        if (opening == 0) return 0;
        double sin = Math.sin(opening), cos = Math.cos(opening);
        return (float)Math.atan2(HEEL * sin + DEPTH * (cos - 1), CHIN + HEEL * cos - DEPTH * sin);
    }

    private void draw(MatrixStack matrices, VertexConsumerProvider vertices, int light, int overlay,
                      float opening, float tilt, boolean father) {
        // A resource reload replaces the baked model. Ignore the living boss's current animation.
        BakedGeoModel current = GeckoLibCache.getBakedModels().get(OrcafisModel.GEO);
        if (current == null) throw new IllegalStateException("Missing " + OrcafisModel.GEO);
        if (current != baked) {
            skull = bone(current, "Head");
            jaw = bone(current, "mouth");
            tongue = bone(current, "tongue");
            fin = bone(current, "dorsal_fin");
            baked = current;
        }
        // Kin markings belong to the living mother only. Old and wild heads retain the ordinary skin.
        VertexConsumer buffer = vertices.getBuffer(RenderLayer.getEntityCutout(
                father ? OrcafisModel.FATHER_LAND : OrcafisModel.LAND_SKIN));
        hinge(matrices, -tilt);
        geometry.draw(matrices, jaw, buffer, light, overlay, 1, 1, 1, 1);
        geometry.draw(matrices, tongue, buffer, light, overlay, 1, 1, 1, 1);
        hinge(matrices, opening);
        geometry.draw(matrices, skull, buffer, light, overlay, 1, 1, 1, 1);
        geometry.draw(matrices, fin, buffer, light, overlay, 1, 1, 1, 1);
    }

    private void hinge(MatrixStack matrices, float angle) {
        if (angle == 0) return;
        RenderUtils.translateToPivotPoint(matrices, jaw);
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(angle));
        RenderUtils.translateAwayFromPivotPoint(matrices, jaw);
    }

    private static GeoBone bone(BakedGeoModel model, String name) {
        return model.getBone(name).orElseThrow(() -> new IllegalStateException(OrcafisModel.GEO + " missing bone " + name));
    }
}
