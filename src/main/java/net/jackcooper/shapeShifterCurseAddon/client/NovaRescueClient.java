package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaRescue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

final class NovaRescueClient {
    private static final double MARK_HEIGHT = 1.06;
    private static final Map<Long, NovaRescueClient> WARDS = new HashMap<>();
    private static final DustParticleEffect MOON = new DustParticleEffect(new Vector3f(.67f, .65f, 1), 1.13f);
    private static final DustParticleEffect GOLD = new DustParticleEffect(new Vector3f(1, .79f, .38f), 1.2f);
    private final ClientWorld world;
    private final int target;
    private final Vec3d center;
    private final float radius;
    private int ticks, age;

    private NovaRescueClient(ClientWorld world, int target, Vec3d center, float radius) {
        this.world = world;
        this.target = target;
        this.center = center;
        this.radius = radius;
    }

    static void register() {
        ParticleFactoryRegistry.getInstance().register(SscAddon.NOVA_PAW, sprites ->
                (type, world, x, y, z, vx, vy, vz) -> new Paw(world, x, y, z, sprites));
        ClientPlayNetworking.registerGlobalReceiver(NovaRescue.VISUAL, (mc, handler, buf, reply) -> {
            var dimension = buf.readIdentifier();
            long cast = buf.readLong();
            int ticks = buf.readVarInt(), target = buf.readInt();
            Vec3d center = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            float radius = buf.readFloat();
            AbilityVisualLifecycle.receive(mc, handler, dimension, () -> {
                if (ticks <= 0) {
                    NovaRescueClient old = WARDS.remove(cast);
                    if (old != null) old.ticks = 0;
                } else {
                    WARDS.computeIfAbsent(cast, key -> new NovaRescueClient(mc.world, target, center, radius)).ticks = ticks;
                }
            });
        });
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            if (WARDS.isEmpty()) return;
            WARDS.values().removeIf(ward -> ward.world != world || ward.tick());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> WARDS.clear());
    }

    private boolean tick() {
        if (--ticks < -2) return true;
        if (ticks <= 0) return false;
        var mc = MinecraftClient.getInstance();
        var eye = mc.gameRenderer.getCamera().getPos();
        age++;
        if (target >= 0) {
            var player = world.getEntityById(target);
            if (player != null && player.isAlive() && player.squaredDistanceTo(eye) < 40 * 40 && age % 12 == 1) {
                paw(mc, player.getPos().add(0, player.getHeight() + MARK_HEIGHT, 0));
            }
            return false;
        }
        if (center.squaredDistanceTo(eye) > 48 * 48) return false;
        if (age % 12 == 1) {
            for (int i = 0; i < 8; i++) paw(mc, point(i * MathHelper.TAU / 8, radius, .34));
        }
        int count = switch (mc.options.getParticles().getValue()) {
            case ALL -> 24;
            case DECREASED -> 12;
            case MINIMAL -> 5;
        };
        for (int i = 0; i < count; i++) {
            float angle = (i + (age % 6) / 6f) * MathHelper.TAU / count;
            var edge = point(angle, radius, .08 + .035 * MathHelper.sin(8 * angle + age * .1f));
            world.addParticle(i % 4 == 0 ? GOLD : MOON, edge.x, edge.y, edge.z, 0, 0, 0);
        }
        if (age % 2 == 0) {
            var spark = point(age * 2.4f, radius * .94f, .12);
            world.addParticle(ParticleTypes.END_ROD, spark.x, spark.y, spark.z, 0, .025, 0);
        }
        return false;
    }

    private Vec3d point(float angle, float r, double y) {
        return center.add(MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r);
    }

    private void paw(MinecraftClient mc, Vec3d p) {
        if (mc.particleManager.addParticle(SscAddon.NOVA_PAW, p.x, p.y, p.z, 0, 0, 0)
                instanceof Paw paw) paw.ward = this;
    }

    private static final class Paw extends SpriteBillboardParticle {
        private NovaRescueClient ward;

        Paw(ClientWorld world, double x, double y, double z, SpriteProvider sprites) {
            super(world, x, y, z);
            setSprite(sprites);
            collidesWithWorld = false;
            maxAge = 15;
            scale = .33f;
        }

        @Override public void tick() {
            if (++age >= maxAge || ward == null || ward.ticks <= 0) { markDead(); return; }
            prevPosX = x;
            prevPosY = y;
            prevPosZ = z;
            alpha = Math.min(1f, Math.min(age, maxAge-age) / 3f);
            double bob = .045 * MathHelper.sin(ward.age * .18f);
            if (ward.target < 0) {
                setPos(x, ward.center.y + .36 + bob, z);
            } else {
                var entity = world.getEntityById(ward.target);
                if (entity == null || !entity.isAlive()) { markDead(); return; }
                setPos(entity.getX(), entity.getY() + entity.getHeight() + MARK_HEIGHT + bob, entity.getZ());
                scale = .36f;
            }
        }

        @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
        @Override protected int getBrightness(float delta) { return LightmapTextureManager.MAX_LIGHT_COORDINATE; }
    }
}
