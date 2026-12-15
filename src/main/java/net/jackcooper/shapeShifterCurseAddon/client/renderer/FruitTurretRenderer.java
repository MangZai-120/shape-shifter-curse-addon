package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.PlantKind;
import net.jackcooper.shapeShifterCurseAddon.client.model.FruitTurretAnimations;
import net.jackcooper.shapeShifterCurseAddon.client.model.SharedBoneAnimations;
import net.jackcooper.shapeShifterCurseAddon.entity.FruitTurret;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.model.GeoModel;

public final class FruitTurretRenderer extends FruitRenderer<FruitTurret> {
    private static final RenderLayer FX=RenderLayer.getEntityTranslucentEmissive(new Identifier("minecraft","textures/misc/white.png"));
    private record Rig(Identifier model, Identifier texture, Identifier animation) {}
    private static final List<Rig> RIGS=PlantKind.TYPES.stream().map(k -> new Rig(
            new Identifier("ssc_addon","geo/"+k.key+".geo.json"),
            new Identifier("ssc_addon","textures/entity/"+k.key+".png"),
            new Identifier("ssc_addon","animations/"+k.key+".animation.json"))).toList();

    static Identifier model(PlantKind k) {return RIGS.get(k.ordinal()).model();}
    static Identifier texture(PlantKind k) {return RIGS.get(k.ordinal()).texture();}
    private static final class Model extends GeoModel<FruitTurret> {
        private static final Identifier[] COMMON = {new Identifier("ssc_addon","animations/fruit_plant.animation.json")};
        private final Rig rig;
        private final SharedBoneAnimations clips = new SharedBoneAnimations(FruitTurretAnimations::withFoliage);

        Model(Rig rig) { this.rig = rig; }

        @Override public Identifier getModelResource(FruitTurret p){return rig.model();}
        @Override public Identifier getTextureResource(FruitTurret p){return texture(p.kind());}
        @Override public Identifier getAnimationResource(FruitTurret p){return rig.animation();}
        @Override public Identifier[] getAnimationResourceFallbacks(FruitTurret p) { return COMMON; }

        @Override public Animation getAnimation(FruitTurret plant, String name) {
            return clips.resolve(super.getAnimation(plant, name), base -> super.getAnimation(plant, base));
        }
    }

    private final List<Model> models;

    public FruitTurretRenderer(EntityRendererFactory.Context context) {
        this(context, RIGS.stream().map(Model::new).toList());
    }

    private FruitTurretRenderer(EntityRendererFactory.Context context, List<Model> models) {
        super(context, models.get(0));
        this.models = models;
        shadowRadius=.48f;
    }

    static void prepareAnimations(MinecraftClient client) {
        var sample = new FruitTurret(SscAddon.FRUIT_TURRET, client.world);
        if (client.getEntityRenderDispatcher().getRenderer(sample) instanceof FruitTurretRenderer renderer) {
            sample.getAnimatableInstanceCache().getManagerForId(renderer.getInstanceId(sample));
            for (var model : renderer.models) prepareModel(model, sample);
        }
    }

    @Override public GeoModel<FruitTurret> getGeoModel() {
        // Each animation processor retains its own bone table when different species share a frame.
        return animatable == null ? super.getGeoModel() : models.get(animatable.kind().ordinal());
    }

    @Override protected void applyRotations(FruitTurret p,MatrixStack ms,float age,float yaw,float delta) {
        super.applyRotations(p, ms, age, p.angle(delta), delta);
    }

    @Override public void render(FruitTurret p,float yaw,float delta,MatrixStack ms,VertexConsumerProvider v,int light) {
        super.render(p,yaw,delta,ms,v,light);
        var client=MinecraftClient.getInstance();
        if (!p.isAlive() || client.player==null || !client.player.getUuid().equals(p.ownerId()) || client.options.hudHidden
                || client.player.squaredDistanceTo(p)>48*48) return;
        float t=p.elapsed()+delta;
        if(t<0 || t>=FruitTurret.GROW+FruitTurret.LIFE)return;
        float growth=Math.min(1,t/FruitTurret.GROW);
        float fill=t<FruitTurret.GROW?growth:1-(t-FruitTurret.GROW)/FruitTurret.LIFE;
        ms.push();
        ms.translate(0,.28+(p.height()-.5)*growth,0);
        ms.multiply(client.gameRenderer.getCamera().getRotation());
        ms.translate(-.29f-.48f*growth,0,0);
        meter(ms,v.getBuffer(FX),fill,t<FruitTurret.GROW?0xbefe76:0x65ffe2);
        ms.pop();
    }

    public static void meter(MatrixStack ms,VertexConsumer buf,float fill,int tint) {
        float edge=-.226f+.452f*MathHelper.clamp(fill,0,1);
        rect(ms,buf,.043f,-.249f,-.226f,0,0x0c2122);
        rect(ms,buf,.043f,edge,.249f,0,0x0c2122);
        rect(ms,buf,.043f,-.226f,edge,0,tint);
    }

    private static void rect(MatrixStack ms,VertexConsumer buf,float w,float bottom,float top,float z,int tint) {
        vertex(ms,buf,-w,bottom,z,tint,255);
        vertex(ms,buf,w,bottom,z,tint,255);
        vertex(ms,buf,w,top,z,tint,255);
        vertex(ms,buf,-w,top,z,tint,255);
    }

    private static void vertex(MatrixStack ms,VertexConsumer buf,float x,float y,float z,int c,int a) {
        var m=ms.peek();
        buf.vertex(m.getPositionMatrix(),x,y,z).color((c>>16)&255,(c>>8)&255,c&255,a).texture(.5f,.5f)
                .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(m.getNormalMatrix(),0,1,0).next();
    }
}
