package net.jackcooper.shapeShifterCurseAddon.particle.client;

import com.google.common.collect.MapMaker;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.FamiliarSoulEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Set;

public final class FamiliarSpiritMote extends SpriteBillboardParticle {
    private final Vec3d origin;
    private final float phase, sweep, startRadius, endRadius, rise;
    @Nullable private FamiliarSoulEntity spirit;

    private FamiliarSpiritMote(ClientWorld world, double x, double y, double z, SpriteProvider sprites) {
        super(world, x, y, z);
        origin = new Vec3d(x, y, z);
        setSprite(sprites);
        maxAge = 34 + random.nextInt(14);
        scale = 0.041F + random.nextFloat() * 0.025F;
        collidesWithWorld = false;
        phase = random.nextFloat() * MathHelper.TAU;
        boolean inward = random.nextInt(3) != 0;
        sweep = (inward ? 1 : -1) * (2.2F + random.nextFloat() * 1.3F);
        startRadius = inward ? 0.49F : 0.24F;
        endRadius = inward ? 0.22F : 0.51F;
        rise = 0.64F + random.nextFloat() * 0.22F;
        alpha = 0;
        place(0);
        prevPosX = this.x;
        prevPosY = this.y;
        prevPosZ = this.z;
    }

    public static void register() {
        ParticleFactoryRegistry.getInstance().register(SscAddon.FAMILIAR_SPIRIT_MOTE, sprites ->
                (type, world, x, y, z, vx, vy, vz) -> new FamiliarSpiritMote(world, x, y, z, sprites));

        // Across dimension changes a new client entity can have the old numeric ID. Use weak identity keys.
        Set<FamiliarSoulEntity> tracked = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof FamiliarSoulEntity spirit) tracked.add(spirit);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof FamiliarSoulEntity spirit) tracked.remove(spirit);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> tracked.clear());
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            if (tracked.isEmpty()) return;
            MinecraftClient client = MinecraftClient.getInstance();
            int interval = switch (client.options.getParticles().getValue()) {
                case ALL -> 3;
                case DECREASED -> 6;
                case MINIMAL -> 14;
            };
            for (FamiliarSoulEntity spirit : tracked) {
                if (spirit.getWorld() != world || spirit.isReturning() || spirit.age < 2 || spirit.age % interval != 0
                        || client.gameRenderer.getCamera().getPos().squaredDistanceTo(spirit.getPos()) > 32 * 32) continue;
                Particle particle = client.particleManager.addParticle(SscAddon.FAMILIAR_SPIRIT_MOTE,
                        spirit.getX(), spirit.getBodyY(0.5), spirit.getZ(), 0, 0, 0);
                if (particle instanceof FamiliarSpiritMote mote) mote.spirit = spirit;
            }
        });
    }

    private void place(float progress) {
        double cx = spirit == null ? origin.x : spirit.getX();
        double cy = spirit == null ? origin.y : spirit.getBodyY(0.5);
        double cz = spirit == null ? origin.z : spirit.getZ();
        float a = phase + sweep * progress;
        float radius = MathHelper.lerp(progress, startRadius, endRadius);
        setPos(cx + MathHelper.cos(a) * radius, cy - 0.32 + rise * progress + 0.065 * MathHelper.sin(a * 2),
                cz + MathHelper.sin(a) * radius);
    }

    @Override public void tick() {
        if (++age >= maxAge || spirit != null && spirit.isRemoved()) { markDead(); return; }
        prevPosX = x;
        prevPosY = y;
        prevPosZ = z;
        prevAngle = angle;
        angle += sweep * 0.01F;
        float t = (float)age / maxAge;
        alpha = Math.min(1, Math.min(t * 5, (1 - t) * 4)) * (0.75F + 0.22F * MathHelper.sin(phase + 10 * t));
        place(t);
    }

    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
    @Override protected int getBrightness(float delta) { return LightmapTextureManager.MAX_LIGHT_COORDINATE; }
}
