package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.client.model.StoneGolemModel;
import net.jackcooper.shapeShifterCurseAddon.entity.StoneGolemEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public final class StoneGolemClient extends MobEntityRenderer<StoneGolemEntity, StoneGolemModel> {
    private static final Identifier TEXTURE = new Identifier("ssc_addon", "textures/entity/stone_golem.png");

    public StoneGolemClient(EntityRendererFactory.Context context) {
        super(context, new StoneGolemModel(context.getPart(EntityModelLayers.IRON_GOLEM)), 0.68f);
    }

    @Override
    protected void scale(StoneGolemEntity golem, MatrixStack matrices, float tickDelta) {
        // 原版模型从脚底到头顶 43 像素，召唤物的碰撞箱高 2.5 格。
        matrices.scale(1, StoneGolemEntity.TYPE.getHeight() * 16f / 43f, 1);
    }

    @Override
    public Identifier getTexture(StoneGolemEntity golem) {
        return TEXTURE;
    }
}
