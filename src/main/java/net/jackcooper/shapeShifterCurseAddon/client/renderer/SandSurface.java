package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.SandSkills;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** Sand-textured surface and broken, orbiting banks. Height lookups run on movement, not in the draw loop. */
public final class SandSurface {
    static final RenderLayer SAND = RenderLayer.getEntityCutoutNoCull(new Identifier("minecraft","textures/block/sand.png"));
    private static final int SPOKES=28, RINGS=7, SEGMENTS=88;
    private final float[] offsetX,offsetZ;
    private final boolean stride;
    private final double[] ground;
    private final float[] heights;
    private Vec3d sampled;
    private float angle;

    SandSurface(boolean stride) {
        this.stride=stride;
        ground=new double[stride?(RINGS+1)*SPOKES:SEGMENTS];
        heights=new float[stride?ground.length:0];
        offsetX=new float[heights.length];
        offsetZ=new float[heights.length];
        for(int i=0;i<heights.length;i++) {
            float a=i*MathHelper.TAU/SPOKES;
            float r=(i/SPOKES)/(float)RINGS;
            float edge=1+.052f*MathHelper.sin(5*a)+.04f*MathHelper.sin(9*a);
            offsetX[i]=MathHelper.sin(a)*.79f*r*edge;
            offsetZ[i]=MathHelper.cos(a)*1.29f*r*edge-.10f*r*r;
        }
    }

    void sample(ClientWorld world,Vec3d center,float yaw) {
        if (sampled!=null && sampled.squaredDistanceTo(center)<.001 && world.getTime()%10!=0
                && (!stride || Math.abs(yaw-angle)<1)) return;
        sampled=center;
        angle=yaw;
        if (stride) {
            double a=Math.toRadians(angle),c=Math.cos(a),s=Math.sin(a);
            for(int i=0;i<ground.length;i++){
                double x=offsetX[i], z=offsetZ[i];
                ground[i]=top(world,center,x*c-z*s,x*s+z*c);
            }
        } else {
            for(int i=0;i<SEGMENTS;i++){
                double a=i*2*Math.PI/SEGMENTS;
                ground[i]=top(world,center,Math.cos(a)*SandSkills.RADIUS,Math.sin(a)*SandSkills.RADIUS);
            }
        }
    }

    private double top(ClientWorld world,Vec3d p,double x,double z) {
        var block=BlockPos.ofFloored(p.x+x,p.y+.999,p.z+z);
        for(int k=0;k<(stride?3:4);k++,block=block.down()) {
            var state=world.getBlockState(block);
            if (!state.getFluidState().isEmpty()) return Double.NaN;
            var shape=state.getCollisionShape(world,block);
            if (shape.isEmpty()) continue;
            double y=block.getY()+shape.getMax(Direction.Axis.Y);
            // The top of a buried block is not an exposed step. Never stretch the wave up a wall.
            if (y>p.y+.05 && !world.getBlockState(block.up()).getCollisionShape(world,block.up()).isEmpty())
                return Double.NaN;
            return y-p.y>1.01 || p.y-y>(stride?1.01:1.500001) ? Double.NaN : y;
        }
        return Double.NaN;
    }

    double edgeHeight(double radians) {
        return ground[Math.floorMod((int)Math.round(radians * SEGMENTS / (2*Math.PI)),SEGMENTS)];
    }

    static void render(WorldRenderContext context) {
        if (SandClient.STRIDES.isEmpty() && SandClient.FIELDS.isEmpty() || context.consumers()==null || context.matrixStack()==null) return;
        var buf=context.consumers().getBuffer(SAND);
        for (var effect : SandClient.FIELDS.values()) effect.surface.draw(context,buf,effect);
        for (var effect : SandClient.STRIDES.values()) effect.surface.draw(context,buf,effect);
    }

    private void draw(WorldRenderContext ctx, VertexConsumer buf, SandClient.Trace effect) {
        if (sampled==null) return;
        var entity=ctx.world().getEntityById(effect.entityId);
        if (entity==null || !entity.getUuid().equals(effect.uuid)) return;
        var crossing=SandClient.crossingFeet(entity,ctx.tickDelta());
        var pos=crossing!=null ? crossing : entity.getLerpedPos(ctx.tickDelta());
        var eye=ctx.camera().getPos();
        if (eye.squaredDistanceTo(pos)>48*48) return;
        float t=ctx.world().getTime()-effect.start+ctx.tickDelta();
        var ms=ctx.matrixStack();
        ms.push();
        ms.translate(pos.x-eye.x,-eye.y,pos.z-eye.z);
        if (effect.spikes != null) {
            var base=effect.spikes;
            ms.push();
            ms.translate(base.x-pos.x,base.y,base.z-pos.z);
            pierce(ms.peek(),buf,ctx.world().getTime()-effect.end+ctx.tickDelta());
            ms.pop();
        }
        if (stride) {
            float strength=MathHelper.clamp((effect.phase(ctx.tickDelta())-.28f)*1.6f,0,1);
            if (strength>0) {
                ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-angle));
                wave(ms.peek(),buf,t,strength,effect.speed);
            }
        } else {
            banks(ms.peek(),buf,t);
        }
        ms.pop();
    }

    // The points stay at the exit even if the player immediately moves away.
    private static void pierce(MatrixStack.Entry pose, VertexConsumer buf, float age) {
        for (int i=0;i<7;i++) {
            float a=i*MathHelper.TAU/6f;
            float r=i==0 ? 0 : .62f;
            float x=MathHelper.cos(a)*r, z=MathHelper.sin(a)*r;
            float width=i==0 ? .32f : .21f;
            float growth=MathHelper.clamp((age-i%3*.28f)/2.1f,0,1);
            float height=(i==0 ? 2 : i%2==0 ? 1.66f : 1.35f)*growth*MathHelper.clamp((9-age)/5,0,1);
            for (int side=0;side<5;side++) {
                float b=a+side*MathHelper.TAU/5, c=b+MathHelper.TAU/5;
                float shade=.85f+.17f*MathHelper.cos(b);
                vertex(pose,buf,x+width*MathHelper.cos(b),.01f,z+width*MathHelper.sin(b),0,1,shade);
                vertex(pose,buf,x+width*MathHelper.cos(c),.01f,z+width*MathHelper.sin(c),.48f,1,shade);
                vertex(pose,buf,x*1.29f,height,z*1.29f,.24f,0,1.22f);
                vertex(pose,buf,x*1.29f,height,z*1.29f,.24f,0,1.22f);
            }
        }
    }

    private void wave(MatrixStack.Entry pose,VertexConsumer buf,float t,float strength,float speed) {
        float phase=t*.4f;
        for (int i=0; i<ground.length; i++) {
            float radius=(i/SPOKES)/(float)RINGS;
            float x=offsetX[i], z=offsetZ[i];
            float swell=MathHelper.sin(z*7.8f+x*x*3.9f+phase);
            float crest=MathHelper.sin(16*radius-phase);
            float height=.22f+.24f*speed+.1f*z+(.08f+.08f*speed)*swell+crest*.036f;
            heights[i]=(float)ground[i]+.014f+strength*height*(1-radius*radius);
        }
        for (int ring=0; ring<RINGS; ring++) for (int i=0;i<SPOKES;i++) {
            int a=ring*SPOKES+i,b=ring*SPOKES+(i+1)%SPOKES;
            int c=b+SPOKES,d=a+SPOKES;
            if (!Float.isFinite(heights[a]+heights[b]+heights[c]+heights[d])) continue;
            float dx=offsetX[b]-offsetX[a], dz=offsetZ[b]-offsetZ[a];
            float slope=(heights[a]-heights[d])*MathHelper.cos(i*MathHelper.TAU/SPOKES)
                    +(heights[b]-heights[a])*(dz-dx);
            float shade=MathHelper.clamp(.92f+slope*1.75f+(heights[a]-heights[d])*.34f,.52f,1.15f);
            surfaceVertex(pose,buf,a,shade);
            surfaceVertex(pose,buf,b,shade);
            surfaceVertex(pose,buf,c,shade);
            surfaceVertex(pose,buf,d,shade);
        }
        // Grains are thrown outwards by the crest, then fall on either side of the wake.
        for(int i=0;i<36;i++) {
            float f=(t*.073f+i*.38197f)%1;
            float x=(.23f+f*(.51f+speed*.26f))*(i%2==0?-1:1);
            float z=MathHelper.sin(i*17.32f)*.48f+.36f-f*(.9f+speed*.73f);
            float y=(float)sampled.y+.035f+strength*(.14f+.21f*speed+.11f*MathHelper.sin(i*4.62f))*4*f*(1-f);
            SandBody.grain(pose,buf,x,y,z,(.011f+.007f*(i%3))*MathHelper.sin(MathHelper.PI*f)*strength);
        }
    }

    private void surfaceVertex(MatrixStack.Entry pose,VertexConsumer buf,int index,float shade) {
        float x=offsetX[index], z=offsetZ[index];
        vertex(pose,buf,x,heights[index],z,.5f+x*.5f,.56f+z*.32f,shade);
    }

    public static void binding(LivingEntity target, float delta, MatrixStack ms, VertexConsumerProvider buffers) {
        if (!target.hasStatusEffect(RegAddonEffects.SAND_BOUND) || target.isInvisible()) return;
        var effect = target.getStatusEffect(RegAddonEffects.SAND_BOUND);
        float growth = MathHelper.clamp((effect.getDuration()-delta)/4f,0,1);
        float r=target.getWidth()*.62f, h=Math.min(.76f,target.getHeight()*.42f)*growth;
        var out=buffers.getBuffer(SAND);
        var pose=ms.peek();
        for(int i=0;i<18;i++){
            float a=i*MathHelper.TAU/18f, b=(i+1)*MathHelper.TAU/18f;
            float y=h*(.82f+.17f*MathHelper.sin(a*4-target.age*.19f));
            float shade=.81f+.14f*MathHelper.sin(a+1);
            vertex(pose,out,MathHelper.cos(a)*r*1.32f,.02f,MathHelper.sin(a)*r*1.32f,0,0,shade);
            vertex(pose,out,MathHelper.cos(b)*r*1.32f,.02f,MathHelper.sin(b)*r*1.32f,.34f,0,shade);
            vertex(pose,out,MathHelper.cos(b)*r*.83f,y,MathHelper.sin(b)*r*.83f,.34f,.78f,shade);
            vertex(pose,out,MathHelper.cos(a)*r*.83f,y,MathHelper.sin(a)*r*.83f,0,.78f,shade);
        }
    }

    private void banks(MatrixStack.Entry pose,VertexConsumer buf,float t) {
        for(int i=0;i<SEGMENTS;i++){
            if(!Double.isFinite(ground[i]+ground[(i+1)%SEGMENTS]))continue;
            float a=i*MathHelper.TAU/SEGMENTS,b=(i+1)*MathHelper.TAU/SEGMENTS;
            float c=MathHelper.sin(a*6-t*.22f);
            float h=(float)ground[i]+.04f,y=(float)ground[(i+1)%SEGMENTS]+.04f;
            float width=.23f+.1f*c, r=SandSkills.RADIUS;
            for(int k=0;k<2;k++){
                float l=k==0?r-width:r,rr=k==0?r:r+.063f;
                float crest=.085f+.068f*c;
                float left=k==0?0:crest,right=k==0?crest:0;
                float shade=k==0?.93f+.13f*c:.63f;
                vertex(pose,buf,MathHelper.cos(a)*l,h+left,MathHelper.sin(a)*l,0,0,shade);
                vertex(pose,buf,MathHelper.cos(b)*l,y+left,MathHelper.sin(b)*l,0,.65f,shade);
                vertex(pose,buf,MathHelper.cos(b)*rr,y+right,MathHelper.sin(b)*rr,.5f,.65f,shade);
                vertex(pose,buf,MathHelper.cos(a)*rr,h+right,MathHelper.sin(a)*rr,.5f,0,shade);
            }
        }
    }

    static void vertex(MatrixStack.Entry e, VertexConsumer buf,float x,float y,float z,float u,float v,float shade) {
        buf.vertex(e.getPositionMatrix(),x,y,z).color(Math.min(1,shade*1.12f),shade*.82f,shade*.43f,1f)
                .texture(u,v).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(e.getNormalMatrix(),0,1,0).next();
    }
}
