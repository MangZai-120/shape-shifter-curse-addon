package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.TideShield;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class TideClient {
    private static final Map<Long, TideClient> ACTIVE = new HashMap<>();
    private static final RenderLayer WATER = RenderLayer.getEntityTranslucentEmissive(
            new Identifier("ssc_addon", "textures/particle/abyssal_tide.png"));
    private final ClientWorld world;
    private final int holder, duration;
    private final Vec3d origin;
    private final float radius;
    private static final int WAVE_SLICES = 80;
    private final float[] waveLimits;
    private int age;
    private int closing = -1;

    private TideClient(ClientWorld world, int holder, int duration, Vec3d origin, float radius) {
        this.world = world;
        this.holder = holder;
        this.duration = duration;
        this.origin = origin;
        this.radius = radius;
        this.waveLimits = holder < 0 ? waveLimits(world, origin, radius) : null;
    }

    // Sample the stationary wave once. Match the server's collision layer and ignore fluids.
    private static float[] waveLimits(ClientWorld world, Vec3d origin, float radius) {
        var limits = new float[WAVE_SLICES + 1];
        Vec3d start = origin.add(0, .65, 0);
        for (int i = 0; i < WAVE_SLICES; i++) {
            float angle = MathHelper.TAU * i / WAVE_SLICES;
            float reach = radius + .2f;
            Vec3d end = start.add(MathHelper.cos(angle) * reach, 0, MathHelper.sin(angle) * reach);
            var hit = world.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, MinecraftClient.getInstance().player));
            limits[i] = hit.getType() == HitResult.Type.MISS ? Float.POSITIVE_INFINITY
                    : (float)start.distanceTo(hit.getPos());
        }
        limits[WAVE_SLICES] = limits[0];
        return limits;
    }

    public static boolean holdingShield() {
        return SkillCooldownClient.barTime(TideSkills.SHIELD, SkillCooldownClient.now()) != null;
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(TideSkills.VISUAL, (client, handler, buf, sender) -> {
            var dim = buf.readIdentifier();
            long cast = buf.readLong();
            int holder = buf.readInt(), duration = buf.readVarInt(), left = buf.readVarInt();
            Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            float radius = buf.readFloat();
            if (duration <= 0 || left < 0 || left > duration || !Float.isFinite(radius) || radius < 0 || radius > 24) return;
            AbilityVisualLifecycle.receive(client, handler, dim, () -> {
                if (left == 0) {
                    var old = ACTIVE.get(cast);
                    if (old != null) old.closing = 0;
                    return;
                }
                var fx = ACTIVE.computeIfAbsent(cast, k -> new TideClient(client.world, holder, duration, pos, radius));
                fx.age = duration - left;
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ACTIVE.clear());
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            if (!ACTIVE.isEmpty()) ACTIVE.values().removeIf(fx -> fx.world != world || fx.tick());
        });
        WorldRenderEvents.AFTER_ENTITIES.register(TideClient::render);
    }

    private boolean tick() {
        if (++age >= duration && closing < 0) closing = 0;
        if (closing >= 0 && ++closing > 5) return true;
        if (holder >= 0) {
            Entity player = world.getEntityById(holder);
            if (player == null) return age > 4;
            TideShield shield = surface(player, 1);
            int count = closing == 1 ? 24 : 2;
            for (int i = 0; i < count; i++) {
                Vec3d p = shield.point((world.random.nextDouble()-.5)*3, closing < 0 ? .95 : world.random.nextDouble()*2-1);
                world.addParticle(ParticleTypes.SPLASH, p.x, p.y, p.z, 0, .06, 0);
            }
        } else if (closing < 0) {
            float t = age/(float)duration;
            for (int i = 0; i < 32; i++) {
                float a = (i + world.random.nextFloat()) * MathHelper.TAU/32;
                int slice = Math.min(WAVE_SLICES - 1, (int)(a * WAVE_SLICES / MathHelper.TAU));
                if (radius * t >= Math.min(waveLimits[slice], waveLimits[slice + 1])) continue;
                float c = MathHelper.cos(a), s = MathHelper.sin(a);
                double h = crest(a, age, t);
                world.addParticle(i%3 == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH,
                        origin.x + c*radius*t, origin.y + h, origin.z + s*radius*t, c*.12, .08, s*.12);
            }
        }
        return false;
    }

    private static TideShield surface(Entity e, float delta) {
        Vec3d center = e.getLerpedPos(delta).add(0, e.getHeight()*.62, 0);
        return TideShield.at(center, e.getYaw(delta), e.getPitch(delta));
    }

    private static void render(WorldRenderContext ctx) {
        if (ACTIVE.isEmpty() || ctx.consumers() == null || ctx.matrixStack() == null) return;
        Vec3d eye = ctx.camera().getPos();
        var buf = ctx.consumers().getBuffer(WATER);
        var view = ctx.matrixStack().peek();
        float delta = ctx.tickDelta();
        for (var fx : ACTIVE.values()) {
            if (fx.world != ctx.world()) continue;
            float time = fx.age + delta;
            float fade = fx.closing < 0 ? 0 : Math.min(1, (fx.closing+delta)/5f);
            if (fx.holder < 0) {
                if (fx.origin.squaredDistanceTo(eye) <= 64*64) fx.wave(view, buf, eye, time, fade);
            } else {
                var e = fx.world.getEntityById(fx.holder);
                if (e != null && e.squaredDistanceTo(eye) <= 64*64) {
                    drawShield(view, buf, eye, surface(e, delta), time, fade, ctx.camera().getFocusedEntity() == e && !ctx.camera().isThirdPerson());
                }
            }
        }
    }

    private static void drawShield(MatrixStack.Entry view, VertexConsumer buf, Vec3d eye, TideShield plane,
                                   float time, float fade, boolean first) {
        float reveal = Math.min(1, (time + 1)/4f);
        float opacity = reveal * (1-fade);
        double fall = fade*fade*1.4;
        for (int i = 0; i < 24; i++) {
            float u0 = i/24f, u1 = (i+1)/24f;
            for (int j = 0; j < 6; j++) {
                shieldVertex(view,buf,eye,plane,u0,j, time,reveal,fall,opacity,first);
                shieldVertex(view,buf,eye,plane,u1,j, time,reveal,fall,opacity,first);
                shieldVertex(view,buf,eye,plane,u1,j+1,time,reveal,fall,opacity,first);
                shieldVertex(view,buf,eye,plane,u0,j+1,time,reveal,fall,opacity,first);
            }
        }
    }

    private static final float[] LEVEL = {0,.025f,.12f,.5f,.88f,.975f,1};
    private static void shieldVertex(MatrixStack.Entry view, VertexConsumer buf, Vec3d eye, TideShield shield,
                                     float u, int j, float time, float reveal, double fall, float opacity, boolean first) {
        float v = LEVEL[j];
        float wave = MathHelper.sin(13*u-time*.24f)*.031f + MathHelper.sin(32*u+time*.31f)*.018f;
        double x = (u*2-1)*TideShield.HALF_WIDTH;
        double y = ((v*2-1)*TideShield.HALF_HEIGHT+wave)*reveal;
        Vec3d p = shield.point(x,y).subtract(eye);
        float edge = Math.max(Math.abs(2*u-1), Math.abs(2*v-1));
        float strength = (float)Math.pow(edge, 7);
        float a = (first ? .09f : .35f) + strength*.53f;
        int color = j==5 || j==1 || u==0 || u==1 ? 0xb8ffff : j==3 ? 0x39dabf : 0x279de6;
        vertex(view,buf,p.x,p.y-fall,p.z, u+.024f*MathHelper.sin(v*8+time*.18f), v-time*.024f, color, a*opacity);
    }

    private static float crest(float a, float time, float t) {
        return Math.min(1,t*4) * (1.93f + .31f*MathHelper.sin(7*a-time*.55f)
                + .18f*MathHelper.sin(15*a+time*.62f) + .12f*MathHelper.cos(29*a-time*.3f));
    }

    // 从内侧水尾到翻卷的浪尖，再落回外侧水面。
    private static final float[] RADIAL = {-1.7f,-.94f,-.52f,-.28f,-.02f,.13f,.19f,.03f,0};
    private static final float[] HEIGHT = {.015f,.17f,.46f,.84f,1,.95f,.79f,.26f,0};
    private static final int[] COLORS = {0x40d9da,0x1481cc,0x0c79db,0x38d4e0,0xd9ffff,0xffffff,0x77ecff,0x1680cb,0x4af1eb};
    private static final float[] ALPHA = {0,.42f,.57f,.64f,.95f,.99f,.69f,.49f,.06f};

    private void wave(MatrixStack.Entry view, VertexConsumer buf, Vec3d eye, float time, float fade) {
        float t = Math.min(1,time/duration);
        Vec3d center = origin.subtract(eye);
        float c0 = 1, s0 = 0, h0 = crest(0,time,t);
        for (int i=0; i<WAVE_SLICES; i++) {
            float angle = MathHelper.TAU*(i+1)/WAVE_SLICES;
            float c1 = MathHelper.cos(angle), s1 = MathHelper.sin(angle), h1 = crest(angle,time,t);
            if (radius*t >= Math.max(waveLimits[i], waveLimits[i+1]) + .35f) {
                c0=c1; s0=s1; h0=h1;
                continue;
            }
            for (int j=0;j<HEIGHT.length-1;j++) {
                wavePoint(view,buf,center,i,c0,s0,h0,j,t,fade);
                wavePoint(view,buf,center,i+1,c1,s1,h1,j,t,fade);
                wavePoint(view,buf,center,i+1,c1,s1,h1,j+1,t,fade);
                wavePoint(view,buf,center,i,c0,s0,h0,j+1,t,fade);
            }
            c0=c1; s0=s1; h0=h1;
        }
    }

    private void wavePoint(MatrixStack.Entry view, VertexConsumer buf, Vec3d center, int i, float c, float s, float h,
                           int j, float t, float fade) {
        double r = Math.min(waveLimits[i], Math.max(0,radius*t+RADIAL[j]*Math.min(1,t*3)));
        fade = Math.max(fade, MathHelper.clamp((radius*t-waveLimits[i])/.35f, 0f, 1f));
        vertex(view,buf,center.x+c*r,center.y+.04+h*HEIGHT[j]*(1-fade),center.z+s*r,
                i*.125f, j*.135f-t*1.45f, COLORS[j], ALPHA[j]*(1-fade)*Math.min(1,t*6));
    }

    private static void vertex(MatrixStack.Entry entry, VertexConsumer buf, double x, double y, double z,
                               float u, float v, int rgb, float alpha) {
        buf.vertex(entry.getPositionMatrix(), (float)x, (float)y, (float)z)
                .color(rgb>>16 & 255, rgb>>8 & 255, rgb & 255, MathHelper.clamp((int)(alpha*255),0,255))
                .texture(u,v).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(entry.getNormalMatrix(),0,1,0).next();
    }
}
