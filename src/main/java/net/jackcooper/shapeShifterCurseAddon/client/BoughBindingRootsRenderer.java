package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.effect.BoughBindingRootsEffect;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.WeakHashMap;

public final class BoughBindingRootsRenderer {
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
        double base = Math.min(0, groundY - feetY) - 0.06;
        double radius = Math.max(0.12, target.getWidth() * 0.52);
        double height = Math.min(target.getHeight() * 0.62, radius * 2.2);
        double progress = MathHelper.clamp((target.age - growth.emerged + delta) / 5.0, 0, 1);
        for (int root = 0; root < 3; root++) {
            double angle = root * Math.PI * 2 / 3 + target.getId();
            Vec3d previous = new Vec3d(Math.cos(angle) * radius * 1.4, base, Math.sin(angle) * radius * 1.4);
            for (int segment = 0; segment < 5 && segment < 5 * progress; segment++) {
                double t = Math.min((segment + 1) / 5.0, progress);
                double theta = angle + 2.6 * t;
                double reach = radius * (1 + 0.4 * Math.pow(1 - t, 3));
                Vec3d next = new Vec3d(Math.cos(theta) * reach, MathHelper.lerp(t, base, height), Math.sin(theta) * reach);
                drawSegment(matrices, vertices, light, previous, next, Math.min(0.15, radius * 0.34) * (1 - 0.65 * t));
                previous = next;
            }
        }
    }

    private static void drawSegment(MatrixStack matrices, VertexConsumerProvider vertices, int light,
                                    Vec3d from, Vec3d to, double thickness) {
        Vec3d direction = to.subtract(from);
        float length = (float)direction.length();
        if (length < 0.0001f) return;
        matrices.push();
        matrices.translate(from.x, from.y, from.z);
        matrices.multiply(new Quaternionf().rotationTo(0, 1, 0,
                (float)direction.x / length, (float)direction.y / length, (float)direction.z / length));
        matrices.scale((float)thickness, length + (float)thickness * 0.4f, (float)thickness);
        matrices.translate(-0.5, 0, -0.5);
        MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(
                Blocks.OAK_WOOD.getDefaultState(), matrices, vertices, light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }
}
