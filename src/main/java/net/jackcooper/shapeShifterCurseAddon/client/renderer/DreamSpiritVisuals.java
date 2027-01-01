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
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import org.joml.Quaternionf;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

public final class DreamSpiritVisuals {
    private static final Map<PlayerEntity, Swarm> SWARMS = new IdentityHashMap<>();
    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static final GeoBoneCubes CUBES = new GeoBoneCubes();
    private static final MothPose BODY = new MothPose();
    private static final Quaternionf FACING = new Quaternionf();
    private static final Quaternionf WING = new Quaternionf();
    // Includes both wingtips at the largest (gold) scale and the model's vertical offset.
    private static final double EXTENT = .5;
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

    // Render-thread scratch. Vanilla MatrixStack.push copies two matrices for every bone.
    // Siblings can share one rotated pose, including on models with nested wing bones.
    private static final class MothPose {
        final MatrixStack stack = new MatrixStack();
        private MothPose child;

        void set(MatrixStack parent) {
            var from = parent.peek();
            var to = stack.peek();
            to.getPositionMatrix().set(from.getPositionMatrix());
            to.getNormalMatrix().set(from.getNormalMatrix());
        }

        MothPose wing(GeoBone bone, float yaw) {
            if (child == null) child = new MothPose();
            child.set(stack);
            RenderUtils.translateToPivotPoint(child.stack, bone);
            child.stack.multiply(WING.rotationY(yaw));
            RenderUtils.translateAwayFromPivotPoint(child.stack, bone);
            return child;
        }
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
        var model = GeckoLibCache.getBakedModels().get(MOTH);
        if (model == null) return;
        var roots = model.topLevelBones();
        try {
            renderMoths(ctx, roots);
        } finally {
            CUBES.endBatch();
        }
    }

    private static void renderMoths(WorldRenderContext ctx, List<GeoBone> roots) {
        VertexConsumer buffer = null;
        FACING.rotationY(-ctx.camera().getYaw() * MathHelper.RADIANS_PER_DEGREE);
        double now = ctx.world().getTime() + (double) ctx.tickDelta();
        float flap = .69f * MathHelper.sin((float) (now % 8) * MathHelper.PI / 4);
        for (var entry : SWARMS.entrySet()) {
            if (entry.getKey().getWorld() != ctx.world()) continue;
            for (var group : entry.getValue().targets.entrySet()) {
                Entity target = ctx.world().getEntityById(group.getKey());
                Mark mark = group.getValue();
                if (target == null || !mark.uuid.equals(target.getUuid()) || !target.isAlive()) continue;
                float remaining = (float) (mark.expiresAt - now);
                if (remaining <= 0) continue;
                Vec3d center = target.getLerpedPos(ctx.tickDelta());
                double radius = MathHelper.clamp(target.getWidth() * .6, .29, .8);
                double phase = now * .083 + target.getId();
                double x = center.x + radius * Math.cos(phase);
                double y = center.y + (target.getHeight() + .25) + .105 * Math.sin(phase * 2);
                double z = center.z + radius * Math.sin(phase);
                float scale = visibleScale(ctx, x, y, z);
                if (scale == 0) continue;
                if (buffer == null) buffer = mothBuffer(ctx);
                float alpha = remaining < 20 ? .62f + .35f * MathHelper.cos(remaining * 1.6f) : 1;
                drawMoth(ctx, roots, buffer, x, y, z, 2.12f * scale, flap, alpha, false);
            }
        }
        for (int i = 0; i < FLIGHTS.size(); i++) {
            Flight f = FLIGHTS.get(i);
            float t = MathHelper.clamp((float) (now - f.start) / DreamSpirit.FLIGHT_TICKS, 0, 1);
            Entity target = ctx.world().getEntityById(f.id);
            Vec3d to = target != null && f.uuid.equals(target.getUuid())
                    ? target.getLerpedPos(ctx.tickDelta()).add(0, target.getHeight() * .55, 0) : f.to;
            double x = MathHelper.lerp(t, f.from.x, to.x);
            double y = MathHelper.lerp(t, f.from.y, to.y) + .5 * Math.sin(t * Math.PI);
            double z = MathHelper.lerp(t, f.from.z, to.z);
            float scale = visibleScale(ctx, x, y, z);
            if (scale == 0) continue;
            if (buffer == null) buffer = mothBuffer(ctx);
            float wings = .69f * MathHelper.sin(t * 14 * MathHelper.PI / 4);
            drawMoth(ctx, roots, buffer, x, y, z, (f.gold ? 2.75f : 2.12f) * scale, wings, 1 - t*t*t, f.gold);
        }
    }

    private static VertexConsumer mothBuffer(WorldRenderContext ctx) {
        VertexConsumer vertices = ctx.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissive(TEXTURE));
        CUBES.beginBatch(vertices);
        return vertices;
    }

    private static float visibleScale(WorldRenderContext ctx, double x, double y, double z) {
        double distanceSquared = ctx.camera().getPos().squaredDistanceTo(x, y, z);
        if (distanceSquared > 64 * 64 || distanceSquared < .16) return 0;
        // Test the interpolated moth itself. A wing can still be visible beyond the target's hitbox.
        if (ctx.frustum() != null && !ctx.frustum().isVisible(new Box(
                x - EXTENT, y - EXTENT, z - EXTENT, x + EXTENT, y + EXTENT, z + EXTENT))) return 0;
        return distanceSquared >= 1.8 * 1.8 ? 1 : (float) (Math.sqrt(distanceSquared) / 1.8);
    }

    private static void drawMoth(WorldRenderContext ctx, List<GeoBone> roots, VertexConsumer buffer,
                                 double x, double y, double z, float scale, float flap, float alpha, boolean gold) {
        Vec3d camera = ctx.camera().getPos();
        BODY.set(ctx.matrixStack());
        BODY.stack.translate(x - camera.x, y - camera.y, z - camera.z);
        BODY.stack.multiply(FACING);
        BODY.stack.scale(scale, scale, scale);
        BODY.stack.translate(0, -.09, 0);
        for (int i = 0; i < roots.size(); i++) draw(BODY, roots.get(i), buffer, flap, gold, alpha);
    }

    private static void draw(MothPose pose, GeoBone bone, VertexConsumer buffer, float flap,
                             boolean gold, float alpha) {
        float yaw = switch (bone.getName()) {
            case "wing_l" -> flap;
            case "wing_r" -> -flap;
            default -> 0;
        };
        if (yaw != 0) pose = pose.wing(bone, yaw);
        CUBES.draw(pose.stack, bone, buffer, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV, gold ? 1 : .86f, gold ? 1 : .85f, gold ? .24f : 1, alpha);
        var children = bone.getChildBones();
        for (int i = 0; i < children.size(); i++) draw(pose, children.get(i), buffer, flap, gold, alpha);
    }
}
