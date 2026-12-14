package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
import org.jetbrains.annotations.Nullable;
import net.jackcooper.shapeShifterCurseAddon.entity.BloodOrbEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.BatSkills;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

public final class BatVisuals {
    private static final Map<UUID, Cast> CASTS = new HashMap<>();
    private static final DustParticleEffect RED = new DustParticleEffect(new Vector3f(.83f,.02f,.1f),.9f);
    private static ClientWorld current;
    private BatVisuals() {}

    private record Cast(int entityId, int prey, boolean orb, long start, long end) {}

    private static void world(ClientWorld next) {
        if (current == next) return;
        current=next;
        CASTS.clear();
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(BatSkills.VISUAL,(mc,handler,buf,response) -> {
            var dimension=buf.readIdentifier();
            var uuid=buf.readUuid();
            int id=buf.readVarInt(),prey=buf.readVarInt();
            boolean orb=buf.readBoolean();
            int age=buf.readVarInt();
            if (age<0 || age>BatSkills.BITE+1 || buf.isReadable()) return;
            AbilityVisualLifecycle.receive(mc,handler,dimension,() -> {
                world(mc.world);
                if (prey<0) {
                    var old=CASTS.remove(uuid);
                    if(old!=null && old.prey>0) scatter(current.getEntityById(id));
                    return;
                }
                long start=current.getTime()-age;
                CASTS.put(uuid,new Cast(id,prey,orb,start,start+(orb?BatSkills.CHARGE:prey>0?BatSkills.BITE:BatSkills.FLIGHT)));
                if (prey>0 && age==0) scatter(current.getEntityById(id));
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->world(null));
        ClientTickEvents.END_WORLD_TICK.register(w -> {
            world(w);
            if (CASTS.isEmpty()) return;
            CASTS.entrySet().removeIf(item -> {
                Cast cast=item.getValue();
                var e=w.getEntityById(cast.entityId);
                if (e==null) return w.getTime()>cast.start+5;
                if (!item.getKey().equals(e.getUuid()) || !e.isAlive() || w.getTime()>cast.end+2) return true;
                if (!cast.orb && cast.prey==0) w.addParticle(RED,e.getX(),e.getBodyY(.5),e.getZ(),0,0,0);
                return false;
            });
        });
        WorldRenderEvents.AFTER_ENTITIES.register(BatVisuals::render);
    }

    private static void scatter(Entity e) {
        if (e==null) return;
        var rnd=current.random;
        for(int i=0;i<26;i++) current.addParticle(RED,e.getX()+rnd.nextGaussian()*.3,
                e.getBodyY(.5)+rnd.nextGaussian()*.24,e.getZ()+rnd.nextGaussian()*.3,0,.05,0);
    }

    private static Cast cast(PlayerEntity p) {
        if (CASTS.isEmpty() || p==null || p.getWorld()!=current) return null;
        Cast c=CASTS.get(p.getUuid());
        return c!=null && c.entityId==p.getId() ? c : null;
    }

    public static boolean active(PlayerEntity p) { return cast(p)!=null; }
    public static boolean attached(PlayerEntity p) {
        var state=cast(p);
        return state!=null && state.prey>0;
    }

    public static @Nullable Vec3d attachedEye(PlayerEntity player, float delta) {
        var state=cast(player);
        if (state==null || state.prey<=0) return null;
        var prey=current.getEntityById(state.prey);
        if (prey==null || !prey.isAlive()) return null;
        // Follow the rendered prey rather than the separately corrected position of the hidden player.
        Vec3d base=prey.getLerpedPos(delta);
        Vec3d eye=base.add(0,prey.getHeight()+.02+player.getStandingEyeHeight(),0);
        var hit=current.raycast(new RaycastContext(base.add(0,prey.getHeight()*.5,0),eye,
                RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,player));
        return hit.getType()==HitResult.Type.BLOCK ? hit.getPos().add(0,-.12,0) : eye;
    }

    public static boolean lockMovement(Input input) {
        var player=MinecraftClient.getInstance().player;
        if (!active(player)) return false;
        input.movementForward=input.movementSideways=0;
        input.jumping=input.sneaking=false;
        player.setVelocity(Vec3d.ZERO);
        return true;
    }

    private static void render(WorldRenderContext ctx) {
        if(CASTS.isEmpty() || ctx.world()!=current || ctx.consumers()==null || ctx.matrixStack()==null) return;
        var ms=ctx.matrixStack();
        var buf=ctx.consumers().getBuffer(BloodOrbRenderer.LAYER);
        Vec3d eye=ctx.camera().getPos();
        for(Cast c: CASTS.values()) {
            var e=current.getEntityById(c.entityId);
            if(e==null || e.squaredDistanceTo(eye)>80*80) continue;
            float t=current.getTime()-c.start+ctx.tickDelta();
            if (c.orb) {
                float f=MathHelper.clamp(t/BatSkills.CHARGE,0,1);
                Vec3d center=e.getLerpedPos(ctx.tickDelta()).add(0,BloodOrbEntity.heightAboveFeet(e),0);
                ms.push();
                ms.translate(center.x-eye.x,center.y-eye.y,center.z-eye.z);
                BloodOrbRenderer.draw(ms,buf,t,.08f+(BloodOrbEntity.RADIUS-.08f)*f);
                for(int i=0;i<10;i++){
                    float u=(i*.3f+t*.083f)%1;
                    float a=2.4f*i+t*.15f;
                    ms.push();
                    ms.translate((1-u)*MathHelper.cos(a)*1.24,(1-u)*(-1.3f+.4f*MathHelper.sin(a)),(1-u)*MathHelper.sin(a));
                    BloodOrbRenderer.draw(ms,buf,t,.025f+.035f*u);
                    ms.pop();
                }
                ms.pop();
            } else if(c.prey>0) {
                var target=current.getEntityById(c.prey);
                if(target==null) continue;
                Vec3d pos=target.getLerpedPos(ctx.tickDelta()).add(0,target.getHeight()*.5,0).subtract(eye);
                ms.push();
                ms.translate(pos.x,pos.y,pos.z);
                float f=(t%20)/20;
                for(int i=0;i<5;i++) {
                    float angle=t*.24f+i*1.25664f;
                    ms.push();
                    ms.translate(MathHelper.cos(angle)*1.18,.4*MathHelper.sin(angle*2),MathHelper.sin(angle)*1.18);
                    ms.multiply(RotationAxis.POSITIVE_Y.rotation(-angle));
                    bat(ms.peek(),buf,t+i);
                    ms.pop();
                }
                if(f>.55f) for(int i=0;i<3;i++) {
                    ms.push();
                    ms.multiply(RotationAxis.POSITIVE_Y.rotation(t*.34f+i*2.0944f));
                    ms.multiply(RotationAxis.POSITIVE_X.rotation(.14f*(i-1)));
                    blade(ms.peek(),buf,(f-.55f)/.45f);
                    ms.pop();
                }
                ms.pop();
            }
        }
    }

    private static void bat(MatrixStack.Entry ms,VertexConsumer buf,float age) {
        for(int side=-1;side<=1;side+=2) {
            float high=.14f*MathHelper.sin(age*1.55f);
            for(int i=0;i<3;i++) {
                float f=i/3f, u=(i+1)/3f;
                int rgb=i==0?0x37091d:0x820729;
                BloodOrbRenderer.vertex(ms,buf,0,.035f,.09f,0x260921);
                BloodOrbRenderer.vertex(ms,buf,side*(.24f-.14f*f),high*(1-f),.13f-.23f*f,rgb);
                BloodOrbRenderer.vertex(ms,buf,side*(.24f-.14f*u),high*(1-u)-.04f,.13f-.23f*u,0xb70b30);
                BloodOrbRenderer.vertex(ms,buf,0,-.035f,-.12f,0x23091c);
            }
        }
    }

    private static void blade(MatrixStack.Entry ms,VertexConsumer buf,float f) {
        for(int i=0;i<22;i++) for(int j=0;j<4;j++) {
            float u=(i+(j>=2?1:0))/22f;
            float theta=1.93f*u;
            float edge=j==0||j==3?0:1;
            float w=MathHelper.sin(u*MathHelper.PI);
            float r=.55f+2.45f*f-.36f*w*edge;
            BloodOrbRenderer.vertex(ms,buf,MathHelper.cos(theta)*r,.24f*(u-.5f)+.075f*w*edge,
                    MathHelper.sin(theta)*r,edge==0?0xffc8bc:0xcd032d);
        }
    }
}
