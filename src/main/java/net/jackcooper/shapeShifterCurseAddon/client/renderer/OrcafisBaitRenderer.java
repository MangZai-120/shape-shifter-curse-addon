package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.block.OrcafisBaitBlockEntity;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlockEntities;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public final class OrcafisBaitRenderer implements BlockEntityRenderer<OrcafisBaitBlockEntity> {
    private final BlockRenderManager blocks;

    private OrcafisBaitRenderer(BlockRenderManager blocks) {
        this.blocks = blocks;
    }

    public static void register() {
        BlockEntityRendererFactories.register(RegAddonBlockEntities.ORCAFIS_BAIT,
                context -> new OrcafisBaitRenderer(context.getRenderManager()));
    }

    @Override public void render(OrcafisBaitBlockEntity bait, float tickDelta, MatrixStack matrices,
                                 VertexConsumerProvider vertices, int light, int overlay) {
        float phase = ((bait.getWorld().getTime() + bait.getPos().asLong()) & 31) + tickDelta;
        float wave = MathHelper.sin(phase * MathHelper.TAU / 32);
        float sink = bait.sinkDistance(tickDelta);
        matrices.push();
        matrices.translate(.5, -.16 + wave * .019 - sink, .5);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(wave * 3 - sink * 12));
        matrices.translate(-.5, 0, -.5);
        var state = bait.getCachedState();
        blocks.getModelRenderer().render(matrices.peek(), vertices.getBuffer(TexturedRenderLayers.getEntityCutout()),
                state, blocks.getModel(state), 1, 1, 1, light, overlay);
        matrices.pop();
    }

    @Override public boolean rendersOutsideBoundingBox(OrcafisBaitBlockEntity bait) {
        return bait.sinkDistance(0) > 0;
    }
}
