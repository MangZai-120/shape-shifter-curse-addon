package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.LaserBeamEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** The ice spike and enhanced laser can be consumed without a closing phase.
 * Retain only the last visible circle pose for six ticks, never its projectile or beam. */
public final class ArrayAfterglow {
    private static final Map<Entity, ArrayAfterglow[]> LAST = new IdentityHashMap<>();
    private Vec3d center;
    private float yaw, pitch, radius, age, opacity;
    private long tick;
    private float delta;

    private ArrayAfterglow() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(ArrayAfterglow::render);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (LAST.isEmpty()) return;
            LAST.entrySet().removeIf(entry -> {
                if (entry.getKey().getWorld() != client.world) return true;
                for (var pose : entry.getValue()) {
                    if (pose != null && client.world.getTime() - pose.tick <= 7) return false;
                }
                return true;
            });
        });
    }

    static void remember(Entity entity, int slot, Vec3d center, float yaw, float pitch, float radius,
                         float age, float opacity, float tickDelta) {
        var poses = LAST.computeIfAbsent(entity, ignored -> new ArrayAfterglow[3]);
        if (poses[slot] == null) poses[slot] = new ArrayAfterglow();
        var pose = poses[slot];
        pose.center = center;
        pose.yaw = yaw;
        pose.pitch = pitch;
        pose.radius = radius;
        pose.age = age;
        pose.opacity = opacity;
        pose.tick = entity.getWorld().getTime();
        pose.delta = tickDelta;
    }

    private static void render(WorldRenderContext context) {
        if (LAST.isEmpty() || context.consumers() == null) return;
        var matrices = context.matrixStack();
        Vec3d eye = context.camera().getPos();
        for (var entry : LAST.entrySet()) {
            Entity entity = entry.getKey();
            if (entity.getWorld() != context.world()) continue;
            for (int i = 0; i < entry.getValue().length; i++) {
                var pose = entry.getValue()[i];
                if (pose == null) continue;
                if (!entity.isRemoved()) {
                    if (!(entity instanceof LaserBeamEntity laser) || !laser.isEnhanced()
                            || i >= 3 - laser.getArraysLeft() || laser.isFiring() && laser.getFiringIdx() == i) continue;
                }
                float elapsed = context.world().getTime() - pose.tick + context.tickDelta() - pose.delta;
                if (elapsed < 0 || elapsed >= 6) continue;
                float alpha = pose.opacity * SpellSprites.fade(1 - elapsed / 6);
                matrices.push();
                matrices.translate(pose.center.x-eye.x, pose.center.y-eye.y, pose.center.z-eye.z);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(pose.yaw));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pose.pitch));
                var out = SpellSprites.circles(context.consumers());
                if (entity instanceof FrostArrayEntity) {
                    SpellSprites.upright(out, matrices, pose.center, SpellSprites.SNOW, pose.radius, (pose.age + elapsed) * .02f, alpha);
                } else {
                    FluorescentLaserRenderer.drawArray(out, matrices, pose.center, pose.radius, pose.age + elapsed, alpha);
                }
                matrices.pop();
            }
        }
    }
}
