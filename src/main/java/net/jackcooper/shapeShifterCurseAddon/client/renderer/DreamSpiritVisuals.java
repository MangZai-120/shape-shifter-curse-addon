package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.DreamSpirit;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.jackcooper.shapeShifterCurseAddon.network.DreamSync;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

public final class DreamSpiritVisuals {
    private static final Map<PlayerEntity, Swarm> SWARMS = new IdentityHashMap<>();
    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static final GeoBoneCubes CUBES = new GeoBoneCubes();
    private static final Identifier MOTH = new Identifier("ssc_addon", "geo/effect/dream_butterfly.geo.json");
    private static final Identifier TEXTURE = new Identifier("ssc_addon", "textures/effect/dream_butterfly.png");

    private record Mark(UUID uuid, long expiresAt) {}
    private record Flight(PlayerEntity owner, int id, UUID uuid, Vec3d from, Vec3d to, long start,
                          boolean gold) {}
    private static final class Swarm {
        final Map<Integer, Mark> targets = new HashMap<>();
        long starUntil;
        long[] bar = new long[DreamSpirit.RECALL_LIMIT];
        int available;
    }

    private DreamSpiritVisuals() {}

    public static void register() {
        FormRenderUtils.register_MAS(FormIdentifiers.DREAM_SPIRIT, DreamSpiritAnimation::new);
        ClientPlayNetworking.registerGlobalReceiver(DreamSync.ID, (client, handler, buf, response) -> {
            Identifier dimension = buf.readIdentifier();
            int ownerId = buf.readVarInt();
            UUID uuid = buf.readUuid();
            int type = buf.readUnsignedByte();
            if (type == DreamSync.STATUS) {
                int star = buf.readVarInt(), available = buf.readUnsignedByte();
                if (star < 0 || star > 300 || available > DreamSpirit.RECALL_LIMIT
                        || buf.readableBytes() != DreamSpirit.RECALL_LIMIT * Long.BYTES) return;
                long[] bar = new long[DreamSpirit.RECALL_LIMIT];
                for (int i = 0; i < bar.length; i++) bar[i] = buf.readLong();
                AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
                    if (!(client.world.getEntityById(ownerId) instanceof PlayerEntity p) || !uuid.equals(p.getUuid())) return;
                    Swarm swarm = SWARMS.computeIfAbsent(p, ignored -> new Swarm());
                    swarm.starUntil = client.world.getTime() + star;
                    swarm.bar = bar;
                    swarm.available = available;
                });
            } else if (type == DreamSync.CLEAR) {
                if (buf.isReadable()) return;
                AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
                    if (client.world.getEntityById(ownerId) instanceof PlayerEntity p && uuid.equals(p.getUuid()))
                        remove(p);
                });
            } else if (type == DreamSync.MARK) {
                int target = buf.readVarInt();
                UUID targetUuid = buf.readUuid();
                if (buf.readableBytes() != Long.BYTES) return;
                long expires = buf.readLong();
                AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
                    if (!(client.world.getEntityById(ownerId) instanceof PlayerEntity p) || !uuid.equals(p.getUuid())) return;
                    Swarm swarm = SWARMS.computeIfAbsent(p, ignored -> new Swarm());
                    if (expires > client.world.getTime()) swarm.targets.put(target, new Mark(targetUuid, expires));
                    else swarm.targets.remove(target);
                });
            } else if (type == DreamSync.GOLD || type == DreamSync.VIOLET) {
                int target = buf.readVarInt();
                UUID targetUuid = buf.readUuid();
                if (buf.readableBytes() != 6 * Double.BYTES) return;
                Vec3d from = vector(buf), to = vector(buf);
                if (!finite(from) || !finite(to)) return;
                AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
                    if (!(client.world.getEntityById(ownerId) instanceof PlayerEntity p) || !uuid.equals(p.getUuid())) return;
                    if (FLIGHTS.size() < 128) FLIGHTS.add(new Flight(p, target, targetUuid, from, to,
                            client.world.getTime(), type == DreamSync.GOLD));
                });
            }
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof PlayerEntity player) remove(player);
        });
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            long now = world.getTime();
            if (!FLIGHTS.isEmpty()) FLIGHTS.removeIf(f -> now < f.start || now - f.start >= DreamSpirit.FLIGHT_TICKS);
            if (SWARMS.isEmpty()) return;
            SWARMS.entrySet().removeIf(entry -> {
                PlayerEntity player = entry.getKey();
                if (player.getWorld() != world || player.isRemoved() || !player.isAlive()) return true;
                Swarm swarm = entry.getValue();
                swarm.targets.values().removeIf(m -> now >= m.expiresAt);
                return swarm.starUntil <= now && swarm.targets.isEmpty();
            });
        });
        WorldRenderEvents.AFTER_ENTITIES.register(DreamSpiritVisuals::render);
    }

    private static void remove(PlayerEntity owner) {
        SWARMS.remove(owner);
        FLIGHTS.removeIf(f -> f.owner == owner);
    }

    public static void clear() {
        SWARMS.clear();
        FLIGHTS.clear();
    }

    private static Vec3d vector(PacketByteBuf buf) {
        return new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    private static boolean finite(Vec3d p) {
        return Double.isFinite(p.x) && Double.isFinite(p.y) && Double.isFinite(p.z);
    }

    static boolean starCooling(PlayerEntity player) {
        Swarm swarm = SWARMS.get(player);
        return swarm != null && swarm.starUntil > player.getWorld().getTime();
    }

    public static double mothLifetime(PlayerEntity player, int slot) {
        Swarm swarm = SWARMS.get(player);
        if (swarm == null) return 0;
        long remaining = swarm.bar[slot] - player.getWorld().getTime();
        return MathHelper.clamp(remaining / (double) DreamSpirit.LIFETIME, 0, 1);
    }

    public static boolean canRecall(PlayerEntity player, int slot) {
        Swarm swarm = SWARMS.get(player);
        return swarm != null && slot < swarm.available;
    }

    private static void render(WorldRenderContext ctx) {
        if (SWARMS.isEmpty() && FLIGHTS.isEmpty() || ctx.consumers() == null) return;
        double now = ctx.world().getTime() + (double) ctx.tickDelta();
        for (var entry : SWARMS.entrySet()) {
            if (entry.getKey().getWorld() != ctx.world()) continue;
            for (var group : entry.getValue().targets.entrySet()) {
                Entity target = ctx.world().getEntityById(group.getKey());
                Mark mark = group.getValue();
                if (target == null || !mark.uuid.equals(target.getUuid()) || !target.isAlive()) continue;
                float remaining = (float) (mark.expiresAt - now);
                if (remaining <= 0) continue;
                Vec3d center = target.getLerpedPos(ctx.tickDelta()).add(0, target.getHeight() + .25, 0);
                double radius = MathHelper.clamp(target.getWidth() * .6, .29, .8);
                double phase = now * .083 + target.getId();
                Vec3d point = center.add(radius * Math.cos(phase), .105 * Math.sin(phase * 2),
                        radius * Math.sin(phase));
                float alpha = remaining < 20 ? .62f + .35f * MathHelper.cos(remaining * 1.6f) : 1;
                butterfly(ctx, point, (float) (now % 8), alpha, false);
            }
        }
        for (Flight f : FLIGHTS) {
            float t = MathHelper.clamp((float) (now - f.start) / DreamSpirit.FLIGHT_TICKS, 0, 1);
            Entity target = ctx.world().getEntityById(f.id);
            Vec3d to = target != null && f.uuid.equals(target.getUuid())
                    ? target.getLerpedPos(ctx.tickDelta()).add(0, target.getHeight() * .55, 0) : f.to;
            double arc = Math.sin(t * Math.PI);
            Vec3d point = f.from.lerp(to, t).add(0, .5 * arc, 0);
            butterfly(ctx, point, t * 14, 1 - t*t*t, f.gold);
        }
    }

    private static void butterfly(WorldRenderContext ctx, Vec3d pos, float age, float alpha, boolean gold) {
        Vec3d relative = pos.subtract(ctx.camera().getPos());
        if (relative.lengthSquared() > 64*64 || relative.lengthSquared() < .16) return;
        var stack = ctx.matrixStack();
        stack.push();
        stack.translate(relative.x, relative.y, relative.z);
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-ctx.camera().getYaw()));
        float nearScale = (float) Math.min(1, relative.length() / 1.8);
        drawMoth(stack, ctx.consumers(), age, (gold ? 2.75f : 2.12f) * nearScale, gold, alpha);
        stack.pop();
    }

    private static void drawMoth(MatrixStack stack, VertexConsumerProvider consumers, float age, float scale,
                                 boolean gold, float alpha) {
        var model = GeckoLibCache.getBakedModels().get(MOTH);
        if (model == null) return;
        var buffer = consumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(TEXTURE));
        stack.push();
        stack.scale(scale, scale, scale);
        stack.translate(0, -.09, 0);
        float flap = .69f * MathHelper.sin(age * MathHelper.PI / 4);
        for (var bone : model.topLevelBones()) draw(stack, bone, buffer, flap, gold, alpha);
        stack.pop();
    }

    private static void draw(MatrixStack stack, GeoBone bone, VertexConsumer buffer, float flap,
                             boolean gold, float alpha) {
        stack.push();
        float yaw = switch (bone.getName()) {
            case "wing_l" -> flap;
            case "wing_r" -> -flap;
            default -> 0;
        };
        if (yaw != 0) {
            RenderUtils.translateToPivotPoint(stack, bone);
            stack.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
            RenderUtils.translateAwayFromPivotPoint(stack, bone);
        }
        CUBES.draw(stack, bone, buffer, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV, gold ? 1 : .86f, gold ? 1 : .85f, gold ? .24f : 1, alpha);
        for (var kid : bone.getChildBones()) draw(stack, kid, buffer, flap, gold, alpha);
        stack.pop();
    }
}
