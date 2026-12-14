package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.PlantKind;
import net.jackcooper.shapeShifterCurseAddon.entity.FruitShot;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import software.bernie.geckolib.cache.GeckoLibCache;

/** Reuse the actual fruit cubes. Never change the scale of the plant's shared, animated bones. */
public final class FruitShotRenderer extends EntityRenderer<FruitShot> {
    private final FlyingItemEntityRenderer<FruitShot> seed;
    private final GeoBoneCubes geometry=new GeoBoneCubes();
    public FruitShotRenderer(EntityRendererFactory.Context context) {
        super(context);
        seed=new FlyingItemEntityRenderer<>(context);
    }
    @Override public Identifier getTexture(FruitShot shot) {
        return shot.kind()==null ? seed.getTexture(shot) : FruitTurretRenderer.texture(shot.kind());
    }
    @Override public void render(FruitShot e,float yaw,float delta,MatrixStack ms,VertexConsumerProvider v,int light) {
        var k=e.kind();
        if(k==null) {seed.render(e,yaw,delta,ms,v,light);return;}
        var template=k==PlantKind.POD?PlantKind.HONEY:k;
        var geo=GeckoLibCache.getBakedModels().get(FruitTurretRenderer.model(template));
        if(geo==null)return;
        var buf=v.getBuffer(RenderLayer.getEntityCutoutNoCull(getTexture(e)));
        String name=k==PlantKind.NUT?"acorn":k==PlantKind.BERRY?"charged_berry":"golden_drop";
        var fruit=geo.getBone(name).orElseThrow();
        ms.push();
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
        ms.multiply(RotationAxis.POSITIVE_X.rotation((e.age+delta)*.36f));
        float size=k==PlantKind.NUT?.97f:k==PlantKind.BERRY?.83f:1.48f;
        ms.scale(size,size,size);
        if(k==PlantKind.NUT)ms.translate(0,-19.83/16,0);
        else if(k==PlantKind.BERRY)ms.translate(0,-17.58/16,0);
        else ms.translate(0,-7.32/16,6.32/16);
        geometry.draw(ms,fruit,buf,light,OverlayTexture.DEFAULT_UV,1,1,1,1);
        if(k==PlantKind.BERRY)geometry.draw(ms,geo.getBone("heart").orElseThrow(),buf,light,OverlayTexture.DEFAULT_UV,1,1,1,1);
        ms.pop();
    }
}
