package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughParryStroke;
import net.jackcooper.shapeShifterCurseAddon.entity.FoxFireballEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** Finish the struck projectile's last interpolated step when the tracker removes it mid-tick. */
final class BoughParryImpact {
    private static final DustParticleEffect SPARK = new DustParticleEffect(new Vector3f(.18f, .64f, 1f), .55f);
    final int projectileId;
    private ProjectileEntity shot;
    private Vec3d lastDrawn, contact, finalCenter;
    private float received, duration, contactPhase, startingPhase, finished = Float.NaN;
    private double hitTime, ribbonStart;

    BoughParryImpact(ClientWorld world, int projectileId) {
        this.projectileId = projectileId;
        findShot(world);
    }

    private void findShot(ClientWorld world) {
        if (shot == null && world.getEntityById(projectileId) instanceof ProjectileEntity projectile) shot = projectile;
    }

    void confirm(ClientWorld world, Vec3d point, Vec3d velocity, float phase, float now, float rawPhase,
                 double serverHit, double visibleTime) {
        findShot(world);
        contact = point;
        finalCenter = shot instanceof FoxFireballEntity ? point.subtract(FoxFireballEntity.leadingEdge(velocity)) : point;
        contactPhase = phase;
        startingPhase = MathHelper.clamp(rawPhase, phase - 1, phase);
        received = now;
        hitTime = serverHit;
        ribbonStart = MathHelper.clamp(visibleTime, serverHit - 1, serverHit);
        if (shot == null) {
            finish(world, now);
            return;
        }
        if (lastDrawn == null) lastDrawn = interpolated(shot, MinecraftClient.getInstance().getTickDelta());
        duration = (float) MathHelper.clamp(lastDrawn.distanceTo(finalCenter) / Math.max(.05, velocity.length()), .15, 1.25);
    }

    float phase(float now, float rawPhase) {
        if (contact == null) return rawPhase;
        if (!Float.isNaN(finished)) return contactPhase + (now - finished) * BoughParryStroke.PLAYBACK_RATE;
        return MathHelper.lerp(progress(now), startingPhase, contactPhase);
    }

    double ribbonTime(float now, double rawTime) {
        if (contact == null) return rawTime;
        if (!Float.isNaN(finished)) return hitTime + (now - finished);
        return MathHelper.lerp(progress(now), ribbonStart, hitTime);
    }

    private float progress(float now) {
        return MathHelper.clamp((now - received) / duration, 0, 1);
    }

    void render(WorldRenderContext ctx, float now) {
        if (!Float.isNaN(finished)) return;
        findShot(ctx.world());
        if (shot == null) return;
        if (!shot.isRemoved()) {
            lastDrawn = interpolated(shot, ctx.tickDelta());
            if (contact != null && now - received > 3f) finish(ctx.world(), now);
            return;
        }
        if (contact == null) return;
        float fraction = progress(now);
        Vec3d position = lastDrawn.lerp(finalCenter, fraction).subtract(ctx.camera().getPos());
        var dispatcher = MinecraftClient.getInstance().getEntityRenderDispatcher();
        float delta = ctx.tickDelta();
        float yaw = MathHelper.lerpAngleDegrees(delta, shot.prevYaw, shot.getYaw());
        dispatcher.render(shot, position.x, position.y, position.z, yaw, delta, ctx.matrixStack(), ctx.consumers(),
                dispatcher.getLight(shot, delta));
        if (fraction >= 1) {
            // Render one actual contact frame even when the frame rate is below the tick rate.
            finish(ctx.world(), now);
        }
    }

    void finish(ClientWorld world, float now) {
        shot = null;
        if (contact != null && Float.isNaN(finished)) {
            finished = now;
            if (world != null) feedback(world, contact);
        }
    }

    private static Vec3d interpolated(ProjectileEntity shot, float delta) {
        return new Vec3d(MathHelper.lerp(delta, shot.lastRenderX, shot.getX()),
                MathHelper.lerp(delta, shot.lastRenderY, shot.getY()),
                MathHelper.lerp(delta, shot.lastRenderZ, shot.getZ()));
    }

    static void feedback(ClientWorld world, Vec3d point) {
        BoughAction.playBlockSound(world, point);
        for (int i = 0; i < 4; i++) {
            var random = world.random;
            world.addParticle(SPARK, point.x, point.y, point.z, (random.nextFloat() - .5) * .1,
                    random.nextFloat() * .08, (random.nextFloat() - .5) * .1);
        }
    }
}
