package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath.Lens;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath.Segment;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismSkills;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

public final class PrismClient {
    private static final RenderLayer LIGHT = RenderLayer.getEntityTranslucentEmissive(
            new Identifier("minecraft", "textures/misc/white.png"));
    private static final float[] AQUA = {.26f, .98f, 1, .92f};
    private static final float[] VIOLET = {.87f, .57f, 1, .96f};
    private static final float[] WHITE = {1, 1, 1, 1};
    private static final float[] HALO = {.18f,.78f,1,.13f};
    private static final float[][] PEARL_COLORS = {
            {.1f,.8f,1,.8f}, {.07f,.46f,.94f,.72f}, {.03f,.28f,.78f,.7f},
            {.11f,.56f,.96f,.7f}, {.22f,.86f,1,.84f}, {.64f,1,1,.96f}
    };
    private static final int FLASH_TICKS = 7;
    private record Pearl(long cast, Lens lens, long until) {}
    private record Flash(int owner, List<Segment> rays, long start) {}
    private static final Map<Integer, Pearl> PEARLS = new HashMap<>();
    private static final List<Flash> FLASHES = new ArrayList<>();
    private static ClientWorld world;
    private static Lens placement;
    private static List<Segment> aim = List.of(), jump = List.of();

    private PrismClient() {}

    private static Vec3d point(PacketByteBuf buf) {
        return new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(PrismSkills.PEARL, (mc, handler, buf, reply) -> {
            var dim = buf.readIdentifier();
            int owner = buf.readInt();
            long cast = buf.readLong();
            int left = buf.readVarInt();
            Vec3d center = point(buf);
            boolean split = buf.readBoolean();
            Vec3d dir = buf.readBoolean() ? point(buf) : null;
            AbilityVisualLifecycle.receive(mc, handler, dim, () -> {
                useWorld(mc.world);
                if (left <= 0) {
                    Pearl old = PEARLS.get(owner);
                    if (old != null && old.cast == cast) PEARLS.remove(owner);
                } else {
                    PEARLS.put(owner, new Pearl(cast, new Lens(center, dir, split), world.getTime()+left));
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(PrismSkills.FLASH, (mc, handler, buf, reply) -> {
            var dim = buf.readIdentifier();
            int owner = buf.readInt();
            int size = buf.readVarInt();
            if (size < 1 || size > 7) return;
            List<Segment> rays = new ArrayList<>(size);
            for (int i=0; i<size; i++) rays.add(new Segment(point(buf), point(buf), 0, buf.readBoolean()));
            AbilityVisualLifecycle.receive(mc, handler, dim, () -> {
                useWorld(mc.world);
                FLASHES.add(new Flash(owner, rays, world.getTime()));
                for (var ray : rays) {
                    Vec3d end = ray.end();
                    for (int i=0; i<6; i++) {
                        Vec3d v = Vec3d.ZERO.addRandom(world.random, .23f);
                        world.addParticle(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, v.x,v.y,v.z);
                    }
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> useWorld(null));
        ClientTickEvents.END_WORLD_TICK.register(PrismClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(PrismClient::render);
    }

    private static void useWorld(ClientWorld next) {
        if (world == next) return;
        world = next;
        PEARLS.clear();
        FLASHES.clear();
        clearPreview();
    }

    private static void tick(ClientWorld current) {
        useWorld(current);
        long now = current.getTime();
        if (!PEARLS.isEmpty()) PEARLS.values().removeIf(pearl -> pearl.until <= now);
        if (!FLASHES.isEmpty()) FLASHES.removeIf(f -> now - f.start >= FLASH_TICKS);
        var mc = MinecraftClient.getInstance();
        var player = mc.player;
        if (player != null && now % 3 == 0) {
            for (var orb : PEARLS.values()) {
                Vec3d p = orb.lens.center();
                if (player.squaredDistanceTo(p) > 28 * 28) continue;
                double theta = (now % 3600) * .34;
                world.addParticle(ParticleTypes.END_ROD, p.x + .37*Math.cos(theta), p.y + .17*Math.sin(2*theta),
                        p.z + .37*Math.sin(theta), 0, .009, 0);
            }
        }
    }

    public static boolean hasPearl(ClientPlayerEntity player) {
        return world == player.getWorld() && PEARLS.containsKey(player.getId());
    }

    public static void clearPreview() {
        placement = null;
        aim = jump = List.of();
    }

    /** 虚影只在本地绘制，不写入已放置的珠子，也不参与折射。 */
    public static void preview(ClientPlayerEntity player, boolean placing, boolean aimingJump) {
        clearPreview();
        var pearl = PEARLS.get(player.getId());
        Lens lens = pearl == null ? null : pearl.lens;
        if (placing && lens == null) {
            Vec3d center = PrismPath.placement(player);
            if (center != null) {
                placement = new Lens(center, null, FormUtils.isForm(player, FormIdentifiers.AXOLOTL_ALING));
                aim = List.of(new Segment(player.getEyePos(), center, 0, false));
            }
        } else if (lens != null && lens.direction() == null) {
            Vec3d dir = PrismPath.aim(player).subtract(lens.center()).normalize();
            aim = PrismPath.fire(player, lens.center(), dir);
        }
        if (aimingJump) jump = PrismPath.jump(player, lens);
    }

    private static void render(WorldRenderContext ctx) {
        if (ctx.world() != world || ctx.consumers() == null || ctx.matrixStack() == null
                || PEARLS.isEmpty() && FLASHES.isEmpty() && jump.isEmpty() && aim.isEmpty()) return;
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        Vec3d eye = ctx.camera().getPos();
        MatrixStack ms = ctx.matrixStack();
        var buf = ctx.consumers().getBuffer(LIGHT);
        float delta = ctx.tickDelta();
        float clock = world.getTime() % 3600 + delta;
        for (var pearl : PEARLS.values()) {
            if (eye.squaredDistanceTo(pearl.lens.center()) > 96*96) continue;
            pearl(ctx, ms, buf, pearl.lens, clock);
        }
        if (!mc.options.hudHidden && mc.currentScreen == null) {
            if (placement != null) pearl(ctx, ms, buf, placement, clock);
            for (Segment ray : aim) drawRay(ms, buf, eye, ray, true, placement != null, 0xc29aff, .85f);
            for (Segment ray : jump) drawRay(ms, buf, eye, ray, true, ray == jump.get(0), ray.branch() ? 0xff94db : 0x45ffe8, .87f);
        }
        for (Flash f : FLASHES) {
            float alpha = 1 - (world.getTime()-f.start+delta)/FLASH_TICKS;
            if (alpha <= 0) continue;
            for (Segment ray : f.rays) {
                boolean local = f.owner == mc.player.getId() && ray == f.rays.get(0) && eye.squaredDistanceTo(ray.start()) < 1;
                drawRay(ms, buf, eye, ray, false, local, ray.branch() ? 0xfa89ff : 0x19eaff, alpha);
            }
        }
    }

    private static void pearl(WorldRenderContext ctx, MatrixStack ms, VertexConsumer buf, Lens lens, float clock) {
        Vec3d d = lens.center().subtract(ctx.camera().getPos());
        ms.push();
        ms.translate(d.x,d.y,d.z);
        ms.multiply(ctx.camera().getRotation());
        float size = .32f + .012f*MathHelper.sin(clock*.23f);
        var e = ms.peek();
        var m = e.getPositionMatrix();
        var normal = e.getNormalMatrix();
        // 分层水珠与高光，外环保持恒定大小，已定向时增加四道星芒。
        SpellArrayMesh.ring(buf,m,normal,size+.012f,.074f,32,0,HALO);
        for (int layer=0;layer<PEARL_COLORS.length;layer++) {
            float band = size / PEARL_COLORS.length;
            SpellArrayMesh.ring(buf,m,normal,size-(layer+.5f)*band,band*.5f,32,0,PEARL_COLORS[layer]);
        }
        SpellArrayMesh.ring(buf,m,normal,size,.014f,32,0,AQUA);
        SpellArrayMesh.ring(buf,m,normal,.061f,.059f,16,0,WHITE);
        SpellArrayMesh.line(buf,m,normal,-.19f,.11f,-.12f,.19f,.024f,WHITE);
        SpellArrayMesh.line(buf,m,normal,-.115f,.195f,-.048f,.22f,.017f,WHITE);
        SpellArrayMesh.line(buf,m,normal,-.19f,0,.19f,0,.011f,WHITE);
        SpellArrayMesh.line(buf,m,normal,0,-.19f,0,.19f,.011f,WHITE);
        for (int i=0;i<4;i++) {
            float angle = i*MathHelper.HALF_PI+clock*.034f;
            float x = MathHelper.cos(angle), y = MathHelper.sin(angle);
            float inner = lens.direction() != null ? .29f : .4f;
            SpellArrayMesh.line(buf,m,normal,inner*x,inner*y,.49f*x,.49f*y,.019f,lens.split()?VIOLET:AQUA);
        }
        ms.multiply(RotationAxis.POSITIVE_Z.rotation(clock*.038f));
        ms.multiply(RotationAxis.POSITIVE_X.rotation(1.18f));
        SpellArrayMesh.ring(buf,m,normal,.51f,.012f,42,0,lens.split()?VIOLET:AQUA);
        ms.pop();
    }

    private static void drawRay(MatrixStack ms, VertexConsumer buf, Vec3d eye, Segment ray, boolean dotted,
                                boolean muzzle, int color, float alpha) {
        Vec3d origin = ray.start(), end = ray.end();
        Vec3d normal = end.subtract(origin).normalize();
        boolean close = muzzle && eye.squaredDistanceTo(origin) < 1;
        if (close) {
            // 转折点不变，首段靠近相机处收细，从准星下方引出。
            double nudge = Math.min(1.2, origin.distanceTo(end)*.3);
            origin = origin.add(normal.multiply(nudge)).add(0,-nudge*.14,0);
        }
        Vec3d dir = end.subtract(origin);
        double length = dir.length();
        if (length < .001) return;
        dir = dir.multiply(1/length);
        Vec3d side = dir.crossProduct(eye.subtract(origin)).normalize();
        if (side.lengthSquared() < .01) {
            side = dir.crossProduct(Math.abs(dir.y) < .9 ? new Vec3d(0,1,0) : new Vec3d(1,0,0)).normalize();
        }
        Vec3d start = origin.subtract(eye);
        var pose = ms.peek();
        if (dotted) {
            Vec3d w = side.multiply(close ? .0038 : .022);
            for (double t=0; t<length; t+=.52) {
                strip(pose,buf,start.add(dir.multiply(t)), start.add(dir.multiply(Math.min(length,t+.27))),w,color,alpha);
            }
        } else {
            double width = close ? .28 : 1;
            Vec3d finish = end.subtract(eye);
            strip(pose,buf,start,finish,side.multiply(.18*width),color,alpha*.38f);
            strip(pose,buf,start,finish,side.multiply(.085*width),color,alpha);
            strip(pose,buf,start,finish,side.multiply(.035*width),0xffffff,alpha);
        }
        Vec3d mark = end.subtract(eye);
        if (mark.lengthSquared() < .16) return;
        Vec3d across = side.crossProduct(mark.normalize()).normalize();
        double size = dotted ? .085 : .22;
        strip(pose,buf,mark.subtract(across.multiply(size)),mark.add(across.multiply(size)),side.multiply(size*.23),color,alpha);
        strip(pose,buf,mark.subtract(side.multiply(size)),mark.add(side.multiply(size)),across.multiply(size*.23),0xffffff,alpha);
    }

    private static void strip(MatrixStack.Entry pose, VertexConsumer buf, Vec3d a, Vec3d b, Vec3d w, int rgb, float alpha) {
        vertex(pose,buf,a.subtract(w),rgb,alpha);
        vertex(pose,buf,b.subtract(w),rgb,alpha);
        vertex(pose,buf,b.add(w),rgb,alpha);
        vertex(pose,buf,a.add(w),rgb,alpha);
    }

    private static void vertex(MatrixStack.Entry pose, VertexConsumer buf, Vec3d p, int color, float alpha) {
        buf.vertex(pose.getPositionMatrix(), (float)p.x, (float)p.y, (float)p.z)
                .color(color>>16 & 255,color>>8 & 255,color & 255,(int)(alpha*255))
                .texture(.5f,.5f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(pose.getNormalMatrix(),0,1,0).next();
    }
}
