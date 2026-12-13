package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.effect.BoughBindingRootsEffect;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.util.math.MathHelper;

import java.util.Map;
import java.util.WeakHashMap;

public final class BoughBindingRootsRenderer {
    private static final BoughVines VINES = new BoughVines();
    private static final Map<LivingEntity, Growth> ROOTS = new WeakHashMap<>();

    private static final class Growth {
        final int emerged;
        int groundSample = -1;
        double groundY;
        boolean particlesStarted;
        Growth(int tick) { emerged = tick; }

        double groundY(LivingEntity target) {
            if (groundSample != target.age) {
                groundSample = target.age;
                groundY = BoughBindingRootsEffect.groundYInReach(target);
            }
            return groundY;
        }
    }

    private BoughBindingRootsRenderer() {}

    private static boolean isBound(LivingEntity target) {
        var speed = target.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        return speed != null && speed.getModifier(BoughBindingRootsEffect.SPEED_MODIFIER) != null;
    }

    static void tickParticles(ClientWorld world) {
        var client = MinecraftClient.getInstance();
        var camera = client.getCameraEntity();
        if (camera == null || client.player == null) return;
        // The local player has no entity render pass in first person.
        if (isBound(client.player)) ROOTS.computeIfAbsent(client.player, entity -> new Growth(entity.age));
        var iterator = ROOTS.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            LivingEntity target = entry.getKey();
            Growth growth = entry.getValue();
            if (target.getWorld() != world || target.isRemoved() || !target.isAlive()) {
                iterator.remove();
                continue;
            }
            boolean visible = camera.squaredDistanceTo(target) <= 32 * 32 && !target.isInvisibleTo(client.player)
                    && Double.isFinite(growth.groundY(target));
            if (!isBound(target)) {
                if (visible && growth.particlesStarted) BoughRootParticles.release(world, target);
                iterator.remove();
            } else if (visible) {
                if (!growth.particlesStarted) {
                    BoughRootParticles.emerge(world, target);
                    growth.particlesStarted = true;
                }
                BoughRootParticles.curl(world, target, target.age - growth.emerged);
            }
        }
    }

    public static void render(LivingEntity target, float delta, MatrixStack matrices, VertexConsumerProvider vertices, int light) {
        if (!isBound(target)) return;
        if (target.isInvisibleTo(MinecraftClient.getInstance().player)) return;
        Growth growth = ROOTS.computeIfAbsent(target, entity -> new Growth(entity.age));
        double groundY = growth.groundY(target);
        double feetY = MathHelper.lerp(delta, target.prevY, target.getY());
        if (!Double.isFinite(groundY) || feetY - groundY >= BoughBindingRootsEffect.REACH) return;
        float base = (float)Math.min(0, groundY - feetY) - .06f;
        float radius = Math.max(.12f, target.getWidth() * .52f);
        float height = Math.min(target.getHeight() * .62f, radius * 2.2f);
        // Four-legged mobs often plant their feet close to the edges of the collision box.
        float spread = MathHelper.clamp((target.getWidth() - .40f * target.getHeight()) * .42f, 0, .18f);
        VINES.bindFeet(matrices.peek(), vertices, light, target.getId(),
                target.age - growth.emerged + delta, base, radius + spread, height);
    }
}
