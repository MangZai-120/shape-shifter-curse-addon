package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.GeoRenderer;

/** Sample the actual posed SSC cubes. The transform is relative to the feet, never the camera. */
public final class SandBody {
    private static SandBody active;
    private final PlayerEntity player;
    private final Matrix4f inverse;
    private final Map<GeoCube,Boolean> replaced = new IdentityHashMap<>();
    private final List<Piece> pieces = new ArrayList<>(52);
    private final float phase;
    private String root;

    private record Piece(GeoCube cube, Matrix4f pose, String root, int order) {}

    private SandBody(PlayerEntity player, MatrixStack matrices, float phase) {
        this.player=player;
        this.phase=phase;
        inverse=new Matrix4f(matrices.peek().getPositionMatrix()).invert();
    }

    public static boolean hidden(PlayerEntity player,float delta) {
        if (SandClient.STRIDES.isEmpty()) return false;
        var state=SandClient.STRIDES.get(player.getUuid());
        return state!=null && state.entityId==player.getId() && (state.phase(delta)>=1
                || player==MinecraftClient.getInstance().player && MinecraftClient.getInstance().options.getPerspective().isFirstPerson());
    }

    public static boolean transitioning(PlayerEntity player) {
        return !SandClient.STRIDES.isEmpty() && SandClient.STRIDES.containsKey(player.getUuid());
    }

    public static void render(PlayerEntity player,float delta,MatrixStack matrices,VertexConsumerProvider consumers,Runnable render) {
        var state=SandClient.STRIDES.get(player.getUuid());
        float phase=state==null?0:state.phase(delta);
        if (phase<=0 || state.entityId!=player.getId()) {
            render.run();
            return;
        }
        SandBody before=active;
        SandBody frame=new SandBody(player,matrices,phase);
        active=frame;
        try { render.run(); }
        finally { active=before; }
        if (!frame.pieces.isEmpty()) frame.draw(matrices.peek(),consumers.getBuffer(SandSurface.SAND));
    }

    public static void selectBone(GeoRenderer<?> renderer, GeoBone bone) {
        if (active != null) active.root = renderer instanceof FormRenderer form
                && form.realAnimatable.e == active.player ? bone.getName() : null;
    }

    /** The same cube can be submitted by the base, emissive and outline passes. Replace it only once. */
    public static boolean capture(GeoCube cube, Matrix4f pose) {
        SandBody frame=active;
        if (frame==null || frame.root==null) return false;
        Boolean known=frame.replaced.get(cube);
        if (known!=null) return known;
        int order=frame.replaced.size();
        float onset=switch(frame.root) {
            case "bipedLeftArm","bipedRightArm" -> .01f;
            case "bipedLeftLeg","bipedRightLeg" -> .055f;
            case "bipedBody" -> .11f;
            default -> .17f;
        };
        boolean replace=frame.phase>=onset+(order*7%13)*.011f;
        frame.replaced.put(cube,replace);
        if (replace) frame.pieces.add(new Piece(cube,new Matrix4f(frame.inverse).mul(pose),frame.root,order));
        return replace;
    }

    private static float ease(float f) {
        f=MathHelper.clamp(f,0,1);
        return f*f*(3-2*f);
    }

    private void draw(MatrixStack.Entry entry,VertexConsumer out) {
        float angle=(float)Math.toRadians(player.bodyYaw);
        float sin=MathHelper.sin(angle),cos=MathHelper.cos(angle);
        Vector3f center=new Vector3f(),vertex=new Vector3f();
        for (var piece:pieces) {
            center.zero();
            int count=0;
            for (var face:piece.cube.quads()) if(face!=null) for (var v:face.vertices()) {
                center.add(v.position());
                count++;
            }
            if (count==0) continue;
            center.div(count);
            piece.pose.transformPosition(center);
            boolean fore=piece.root.endsWith("Arm"), hind=piece.root.endsWith("Leg");
            boolean head=piece.root.equals("bipedHead") || piece.root.startsWith("ear_") || piece.root.equals("eyeRoot");
            float forward=-sin*center.x+cos*center.z;
            float back=piece.root.startsWith("tail_") ? 1 : piece.root.equals("bipedBody") ? MathHelper.clamp(-forward-.12f,0,1) : 0;
            float start=fore?.31f:hind?.48f:head?.40f:.37f+.19f*back;
            float collapse=ease((phase-start)/.43f);
            float breakUp=ease((phase-start-.21f)/.25f);
            int seed=piece.order;
            float drift=seed*2.39996f;
            float reach=(.25f+.075f*(seed%7))*breakUp;
            float slide=(fore?.18f:hind?-.14f:head?.27f:0)*collapse;
            float pivotX=center.x*(1-.31f*breakUp)+MathHelper.cos(drift)*reach-sin*slide;
            float pivotZ=center.z*(1-.31f*breakUp)+MathHelper.sin(drift)*reach+cos*slide;
            float pivotY=MathHelper.lerp(collapse,center.y,.055f+.028f*(seed%3));
            float tilt=(fore?-1.13f:hind?.94f:head?.29f:.17f)*collapse+(seed%7-3)*.26f*breakUp;
            float co=MathHelper.cos(tilt),si=MathHelper.sin(tilt);
            float size=1-breakUp;
            if (size>.01f) for (var face:piece.cube.quads()) {
                if (face==null) continue;
                int i=0;
                float intensity=.92f+face.normal().y()*.15f+face.normal().x()*.09f;
                if (piece.root.equals("eyeRoot")) intensity=.36f;
                else if (piece.root.startsWith("ear_")) intensity*=.91f;
                for(var v:face.vertices()) {
                    piece.pose.transformPosition(vertex.set(v.position())).sub(center);
                    float along=-sin*vertex.x+cos*vertex.z;
                    float turn=along*(co-1)-vertex.y*si;
                    float x=pivotX+size*(vertex.x-sin*turn);
                    float z=pivotZ+size*(vertex.z+cos*turn);
                    float y=pivotY+size*(vertex.y*co+along*si);
                    SandSurface.vertex(entry,out,x,Math.max(.012f,y),z,i<2?0:.86f,(i==1||i==2)?.84f:0,intensity);
                    i++;
                }
            }
            // Seeded chunks scatter along the local trajectory and retrace it on emergence.
            if (phase<.34f) continue;
            for (int i=0;i<4;i++) {
                float k=seed*4+i;
                float f=ease((phase-start-.07f-.023f*(i%3))/.38f);
                if (f<=0 || f>=1) continue;
                float a=k*2.39996f;
                float r=(.35f+.15f*(i+seed%3))*f;
                float x=center.x*(1-.35f*f)+MathHelper.sin(a)*r;
                float z=center.z*(1-.35f*f)+MathHelper.cos(a)*r;
                float y=MathHelper.lerp(f,center.y,.025f)+.27f*MathHelper.sin(f*MathHelper.PI);
                float half=(.019f+.006f*(seed%4))*MathHelper.sin(f*MathHelper.PI);
                grain(entry,out,x,y,z,half);
            }
        }
    }

    static void grain(MatrixStack.Entry e,VertexConsumer buf,float x,float y,float z,float r) {
        for (int i=0;i<4;i++) {
            float x0=x+(i==0||i==3?-r:r), z0=z+(i<2?-r:r);
            float x1=x+(i<2?r:-r), z1=z+(i==0||i==3?-r:r);
            float shade=i%2==0?.93f:.75f;
            SandSurface.vertex(e,buf,x0,y-r,z0,0,0,shade);
            SandSurface.vertex(e,buf,x1,y-r,z1,.22f,0,shade);
            SandSurface.vertex(e,buf,x1,y+r,z1,.22f,.22f,shade);
            SandSurface.vertex(e,buf,x0,y+r,z0,0,.22f,shade);
        }
        SandSurface.vertex(e,buf,x-r,y+r,z-r,0,0,1);
        SandSurface.vertex(e,buf,x-r,y+r,z+r,0,.2f,1);
        SandSurface.vertex(e,buf,x+r,y+r,z+r,.2f,.2f,1);
        SandSurface.vertex(e,buf,x+r,y+r,z-r,.2f,0,1);
    }
}
