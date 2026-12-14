package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.entity.BloodOrbEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public final class BloodOrbRenderer extends EntityRenderer<BloodOrbEntity> {
    private static final Identifier TEXTURE = new Identifier("minecraft","textures/block/white_concrete.png");
    static final RenderLayer LAYER = RenderLayer.getEntityCutoutNoCull(TEXTURE);
    private static final int[] LIQUID = {0x39051c,0x620623,0x8e0824,0xb90a2d,0xeb1337,0xff3750,0xff95a1,0xffeeee};

    public BloodOrbRenderer(EntityRendererFactory.Context context) { super(context); }
    @Override public Identifier getTexture(BloodOrbEntity orb) { return TEXTURE; }

    @Override public void render(BloodOrbEntity orb, float yaw, float delta, MatrixStack ms,
                                 VertexConsumerProvider consumers, int light) {
        draw(ms, consumers.getBuffer(LAYER),orb.age + delta,.75f);
    }

    static void draw(MatrixStack ms, VertexConsumer buf, float t, float radius) {
        ms.push();
        ms.scale(radius,radius,radius);
        ms.multiply(RotationAxis.POSITIVE_Y.rotation(t*.082f));
        sphere(ms.peek(),buf, t, radius < .1f ? 3 : 10);
        for(int i=0;radius >= .1f && i<6;i++){
            float a=t*.18f+i*2.4f;
            ms.push();
            ms.translate(MathHelper.cos(a)*1.067,MathHelper.sin(a*1.4f)*.51,MathHelper.sin(a)*1.067);
            float size=.052f+.025f*(i%3);
            ms.scale(size,size,size);
            sphere(ms.peek(),buf,t,3);
            ms.pop();
        }
        ms.pop();
    }

    private static void sphere(MatrixStack.Entry ms,VertexConsumer buf,float t,int n) {
        for(int y=0;y<n;y++) for(int a=0;a<2*n;a++) {
            float phi=(y+.5f)*MathHelper.PI/n, theta=(a+.5f)*MathHelper.PI/n;
            float up=MathHelper.cos(phi), side=MathHelper.sin(phi);
            float s = side*MathHelper.cos(theta+.082f*t);
            float highlight=up*.65f+s*.50f-side*MathHelper.sin(theta+.082f*t)*.57f;
            float swirl=MathHelper.sin(4*theta+6*phi-t*.28f);
            int tone=MathHelper.clamp((int)(2.8f+up*1.55f+swirl*.92f+Math.abs(s)*1.2f),0,5);
            if(highlight>.91f) tone=highlight>.973f ? 7 : 6;
            int rgb=LIQUID[tone];
            for(int k=0;k<4;k++){
                float v=(y+(k==1||k==2?1:0))*MathHelper.PI/n;
                float u=(a+(k>1?1:0))*MathHelper.PI/n;
                float ring=MathHelper.sin(v);
                float r=1+ring*.048f*MathHelper.sin(4*u+3*v-t*.42f);
                vertex(ms,buf,ring*r*MathHelper.cos(u),MathHelper.cos(v)*r,ring*r*MathHelper.sin(u),rgb);
            }
        }
    }

    static void vertex(MatrixStack.Entry ms,VertexConsumer buf,float x,float y,float z,int rgb) {
        buf.vertex(ms.getPositionMatrix(),x,y,z).color((rgb>>16)&255,(rgb>>8)&255,rgb&255,255)
                .texture(.5f,.5f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(ms.getNormalMatrix(),0,1,0).next();
    }
}
