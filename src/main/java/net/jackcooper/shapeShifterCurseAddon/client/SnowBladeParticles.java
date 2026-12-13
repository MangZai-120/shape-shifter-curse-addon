package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowRangedSkills;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** One server sample draws the entire crescent or the thread of returning frost. */
@Environment(EnvType.CLIENT)
public final class SnowBladeParticles {
    private static final DustParticleEffect EDGE = new DustParticleEffect(new Vector3f(.76f, .97f, 1), .84f);
    private static final DustParticleEffect ICE = new DustParticleEffect(new Vector3f(.12f, .61f, 1), .72f);

    private SnowBladeParticles() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(SnowRangedSkills.PARTICLES, (client, handler, buf, sender) -> {
            if (buf.readableBytes() != 37) return;
            byte kind = buf.readByte();
            Vec3d center = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Vec3d vector = new Vec3d(buf.readFloat(), buf.readFloat(), buf.readFloat());
            ClientWorld world = client.world;
            if (world == null || kind < SnowRangedSkills.FLIGHT || kind > SnowRangedSkills.SIPHON_TRAIL
                    || !Double.isFinite(center.lengthSquared()) || !Double.isFinite(vector.lengthSquared())) return;
            client.execute(() -> {
                if (world != client.world) return;
                if (kind == SnowRangedSkills.SIPHON_TRAIL) trail(world, center, vector);
                else blade(world, center, vector.normalize(), kind == SnowRangedSkills.HOVER);
            });
        });
    }

    private static void blade(ClientWorld world, Vec3d center, Vec3d forward, boolean hover) {
        Vec3d side = forward.horizontalLengthSquared() < 1.0e-6 ? new Vec3d(1, 0, 0)
                : new Vec3d(forward.z, 0, -forward.x).normalize();
        Vec3d normal = forward.crossProduct(side);
        double angle = world.getTime() * (hover ? .048 : .13);
        Vec3d span = side.multiply(Math.cos(angle)).add(normal.multiply(Math.sin(angle)));
        // Tilt the sweep so its crescent remains legible looking straight down the flight path.
        Vec3d curve = forward.multiply(.68).add(forward.crossProduct(span).multiply(.73));
        for (int i = -5; i <= 5; i++) {
            double f = i / 5.0;
            Vec3d edge = center.add(span.multiply(.68 * f)).add(curve.multiply(.15 - .43 * f * f));
            point(world, EDGE, edge);
            if (i % 2 == 0) point(world, ICE, edge.subtract(curve.multiply(.23 * (1 - f * f))));
        }
        if (hover) {
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3d tip = center.add(span.multiply(sign * .68)).subtract(curve.multiply(.28));
                world.addParticle(ParticleTypes.SNOWFLAKE, tip.x, tip.y, tip.z, 0, -.018, 0);
            }
        } else {
            point(world, ParticleTypes.END_ROD, center);
        }
    }

    private static void trail(ClientWorld world, Vec3d center, Vec3d line) {
        int count = Math.min(32, Math.max(4, (int) Math.ceil(line.length() * 2)));
        for (int i = 0; i < count; i++) {
            double t = i / (double) count;
            Vec3d point = center.add(line.multiply(t)).add(0, .25 * Math.sin(t * Math.PI), 0);
            point(world, i % 2 == 0 ? ICE : EDGE, point);
            if (i % 3 == 0) world.addParticle(ParticleTypes.SNOWFLAKE, point.x, point.y, point.z,
                    line.x * .036, line.y * .036, line.z * .036);
        }
    }

    private static void point(ClientWorld world, ParticleEffect type, Vec3d point) {
        world.addParticle(type, point.x, point.y, point.z, 0, 0, 0);
    }
}
