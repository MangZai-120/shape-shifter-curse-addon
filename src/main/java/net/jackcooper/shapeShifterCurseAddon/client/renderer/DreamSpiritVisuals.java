package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.DreamSpirit;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.jackcooper.shapeShifterCurseAddon.network.DreamSync;
import net.jackcooper.shapeShifterCurseAddon.network.DreamSync.Echo;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

public final class DreamSpiritVisuals {
    private static final Map<PlayerEntity, Swarm> SWARMS = new IdentityHashMap<>();
    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static final GeoBoneCubes CUBES = new GeoBoneCubes();
    private static final String BASE = "form_allay_dream_spirit";
    private static final Identifier MOTH = id("geo/effect/dream_butterfly.geo.json");
    private static final Identifier MOTH_TEXTURE = id("textures/effect/dream_butterfly.png");
    private static final Identifier BODY = id("geo/" + BASE + ".geo.json");
    private static final Identifier BODY_TEXTURE = id("textures/" + BASE + "/" + BASE + ".png");
    private static final Identifier OVERLAY = id("geo/effect/dream_overlay.geo.json");
    private static final Identifier OVERLAY_TEXTURE = id("textures/" + BASE + "/" + BASE + "_overlay.png");
    private static final Identifier MARKER = id("textures/gui/skill_icons/dream_moth.png");
    private static final DustParticleEffect TRAIL = new DustParticleEffect(new Vector3f(.64f, .52f, 1), .68f);

    private record Butterfly(Vec3d pos, long born, float lift) {}
    private record Flight(Vec3d from, Vec3d to, boolean gold, long start) {}
    private record Swarm(List<Butterfly> moths, int aimed, long starUntil, @Nullable Echo echo) {}
    private DreamSpiritVisuals() {}

    private static Identifier id(String path) { return new Identifier("ssc_addon", path); }

    public static void register() {
        FormRenderUtils.register_MAS(FormIdentifiers.DREAM_SPIRIT, DreamSpiritAnimation::new);
        ClientPlayNetworking.registerGlobalReceiver(DreamSync.ID, (client, handler, buf, response) -> {
            var dimension = buf.readIdentifier();
            int id = buf.readVarInt();
            var uuid = buf.readUuid();
            int type = buf.readUnsignedByte();
            if (type == DreamSync.STATE) {
                int star = buf.readVarInt(), aimed = buf.readUnsignedByte(), count = buf.readUnsignedByte();
                if (count > DreamSpirit.LIMIT || aimed >= (1 << count) || star < 0 || star > 300) return;
                List<Butterfly> moths = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    Vec3d pos = vector(buf);
                    if (!finite(pos)) return;
                    long born = buf.readLong();
                    float lift = buf.readFloat();
                    if (!(lift >= 0 && lift <= 1.31f)) return;
                    moths.add(new Butterfly(pos, born, lift));
                }
                Echo echo = buf.readBoolean() ? new Echo(vector(buf), vector(buf), buf.readLong()) : null;
                if (buf.isReadable() || echo != null && (!finite(echo.from()) || !finite(echo.to())
                        || echo.from().squaredDistanceTo(echo.to()) > 49.01 || echo.from().equals(echo.to()))) return;
                AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
                    if (!(client.world.getEntityById(id) instanceof PlayerEntity player)
                            || !uuid.equals(player.getUuid())) return;
                    long now = client.world.getTime();
                    if (moths.isEmpty() && star == 0 && echo == null) SWARMS.remove(player);
                    else SWARMS.put(player, new Swarm(moths, aimed, now + star, echo));
                });
            } else if (type == DreamSync.GOLD || type == DreamSync.VIOLET) {
                Vec3d from = vector(buf), to = vector(buf);
                if (buf.isReadable() || !finite(from) || !finite(to)) return;
                AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
                    if (FLIGHTS.size() < 128 && client.world.getEntityById(id) instanceof PlayerEntity player
                            && uuid.equals(player.getUuid())) {
                        FLIGHTS.add(new Flight(from, to, type == DreamSync.GOLD, client.world.getTime()));
                    }
                });
            }
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> SWARMS.remove(entity));
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            long now = world.getTime();
            if (!FLIGHTS.isEmpty()) FLIGHTS.removeIf(f -> now < f.start || now >= f.start + 7);
            if (SWARMS.isEmpty()) return;
            SWARMS.entrySet().removeIf(e -> {
                PlayerEntity player = e.getKey();
                if (player.getWorld() != world || player.isRemoved() || !player.isAlive()) return true;
                Swarm swarm = e.getValue();
                Echo echo = swarm.echo;
                if (echo != null && now <= echo.departure() && now % 3 == 0) {
                    for (int i = 0; i <= echo.ticks(); i++) {
                        Vec3d point = echo.at(i);
                        world.addParticle(TRAIL, point.x, point.y, point.z, 0, .006, 0);
                    }
                }
                if (swarm.starUntil > now || echo != null && now <= echo.departure() + echo.ticks()) return false;
                for (Butterfly b : swarm.moths) if (now < b.born + DreamSpirit.LIFETIME) return false;
                return true;
            });
        });
        WorldRenderEvents.AFTER_ENTITIES.register(DreamSpiritVisuals::render);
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
        var swarm = SWARMS.get(player);
        return swarm != null && swarm.starUntil > player.getWorld().getTime();
    }

    public static void markers(DrawContext context, PlayerEntity player, int x, int y) {
        Swarm swarm = SWARMS.get(player);
        for (int i = 0; i < DreamSpirit.LIMIT; i++) {
            boolean stored = swarm != null && i < swarm.moths.size();
            boolean ready = stored && (swarm.aimed & (1 << i)) != 0;
            int frame = ready ? 2 : stored ? 1 : 0;
            context.drawTexture(MARKER, x + 7*i, y, 6, 6, frame*8, 0, 8, 8, 24, 8);
        }
    }

    private static void render(WorldRenderContext ctx) {
        if (SWARMS.isEmpty() && FLIGHTS.isEmpty() || ctx.consumers() == null) return;
        double now = ctx.world().getTime() + (double) ctx.tickDelta();
        for (var entry : SWARMS.entrySet()) {
            if (entry.getKey().getWorld() != ctx.world()) continue;
            Swarm state = entry.getValue();
            for (int i = 0; i < state.moths.size(); i++) {
                Butterfly b = state.moths.get(i);
                float age = (float) (now - b.born);
                if (age >= DreamSpirit.LIFETIME) continue;
                float rising = 1 - MathHelper.clamp(age / DreamSpirit.SETTLE, 0, 1);
                Vec3d point = b.pos.add(.33*Math.sin(i*2.1+age*.09),
                        b.lift*(1-rising*rising) + .065*Math.sin(age*.19+i),
                        .33*Math.cos(i*2.1+age*.09));
                float alpha = age > 100 ? .6f+.38f*MathHelper.cos(age*1.6f) : 1;
                butterfly(ctx, point, age, alpha, 1, 1, 1);
            }
            Echo echo = state.echo;
            if (echo != null && now >= echo.departure() && now <= echo.departure() + echo.ticks()) {
                ghost(ctx, echo, (float)(now - echo.departure()));
            }
        }
        for (Flight f : FLIGHTS) {
            float t = MathHelper.clamp((float)(now - f.start) / 7, 0, 1);
            Vec3d point = f.from.lerp(f.to, t).add(0, .65 * Math.sin(t*Math.PI), 0);
            butterfly(ctx, point, t * 10, 1-t*t, f.gold ? 1 : .78f, f.gold ? .94f : .56f, f.gold ? .33f : 1);
        }
    }

    private static void butterfly(WorldRenderContext ctx, Vec3d pos, float age, float alpha, float r, float g, float b) {
        Vec3d relative = pos.subtract(ctx.camera().getPos());
        if (relative.lengthSquared() > 64*64 || relative.lengthSquared() < .12) return;
        var matrices = ctx.matrixStack();
        matrices.push();
        matrices.translate(relative.x, relative.y - .18, relative.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-ctx.camera().getYaw()));
        matrices.scale(2.35f, 2.35f, 2.35f);
        model(ctx, MOTH, MOTH_TEXTURE, .63f * MathHelper.sin(age * MathHelper.PI / 4), r, g, b, alpha);
        matrices.pop();
    }

    private static void ghost(WorldRenderContext ctx, Echo echo, float ticks) {
        Vec3d relative = echo.at(ticks).subtract(ctx.camera().getPos());
        if (relative.lengthSquared() < .32 || relative.lengthSquared() > 64*64) return;
        var matrices = ctx.matrixStack();
        Vec3d dir = echo.to().subtract(echo.from());
        matrices.push();
        matrices.translate(relative.x, relative.y - .62, relative.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(dir.x, dir.z)));
        matrices.scale(.52f, .52f, .52f);
        model(ctx, BODY, BODY_TEXTURE, DreamSpiritAnimation.wingYaw(ticks, 0, 0), .91f, .68f, 1, .63f);
        model(ctx, OVERLAY, OVERLAY_TEXTURE, 0, .91f, .68f, 1, .63f);
        matrices.pop();
    }

    private static void model(WorldRenderContext ctx, Identifier geometry, Identifier texture, float flap,
                              float r, float g, float b, float alpha) {
        var model = GeckoLibCache.getBakedModels().get(geometry);
        if (model == null) return;
        var buffer = ctx.consumers().getBuffer(geometry == MOTH
                ? RenderLayer.getEntityTranslucentEmissive(texture) : RenderLayer.getEntityTranslucent(texture));
        for (var bone : model.topLevelBones()) draw(ctx.matrixStack(), bone, buffer, flap, r, g, b, alpha);
    }

    // Do not change shared Gecko bones: a real player and their echo can be rendered in the same frame.
    private static void draw(MatrixStack stack, GeoBone bone, VertexConsumer buffer, float flap,
                             float r, float g, float b, float alpha) {
        stack.push();
        float yaw = switch (bone.getName()) {
            case "wing_l", "wing_l_0" -> flap;
            case "wing_r", "wing_r_0" -> -flap;
            default -> 0;
        };
        if (yaw != 0) {
            RenderUtils.translateToPivotPoint(stack, bone);
            stack.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
            RenderUtils.translateAwayFromPivotPoint(stack, bone);
        }
        CUBES.draw(stack, bone, buffer, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV, r, g, b, alpha);
        for (var kid : bone.getChildBones()) draw(stack, kid, buffer, flap, r, g, b, alpha);
        stack.pop();
    }
}
