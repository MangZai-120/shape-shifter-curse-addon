package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.client.model.SoulLanternModel;
import net.jackcooper.shapeShifterCurseAddon.entity.SoulLanternEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class SoulLanternRenderer extends GeoEntityRenderer<SoulLanternEntity> {
    public SoulLanternRenderer(EntityRendererFactory.Context context) {
        super(context, new SoulLanternModel());
        shadowRadius = 0.2F;
    }
}
