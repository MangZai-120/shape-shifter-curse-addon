package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import virtuoel.pehkui.util.ScaleUtils;

/** Broken ripples travel down a cone, starting at the snout. Detached bubbles drift up independently. */
final class OrcafisDiveWake {
    private final Vector3f axis = new Vector3f(), side = new Vector3f(), up = new Vector3f();
    private final Vector3f pixel = new Vector3f();
    private Vec3d last, tip;
    private long tick = Long.MIN_VALUE;
    private float scale, strength;
    private double ceiling;
    private boolean rushing;

    boolean expired(long now) { return now - tick > 1; }

    void update(ClientWorld world, PlayerEntity player, Vec3d delta, long now, boolean rush) {
        boolean continuous = now == tick + 1;
        tick = now;
        rushing = rush;
        scale = ScaleUtils.getModelWidthScale(player);
        strength = MathHelper.clamp((float) delta.length() / (rush ? .45f : .24f), .3f, 1);
        Vec3d muzzle = OrcafisBabyAnimation.mouth(player, 0);
        Vec3d next = muzzle.add(delta);
        last = continuous ? tip : muzzle;
        tip = next;
        // Keep the cone behind the jaw when strafing or changing depth.
        float yaw = player.bodyYaw * MathHelper.RADIANS_PER_DEGREE;
        Vec3d motion = delta.normalize();
        axis.set(.4f * (float)motion.x - .6f * MathHelper.sin(yaw), .35f * (float)motion.y,
                .4f * (float)motion.z + .6f * MathHelper.cos(yaw)).normalize();
        side.set(axis.z, 0, -axis.x).normalize();
        axis.cross(side, up);

        // Bound the visible cone at the free surface, with no world lookups in the render loop.
        BlockPos.Mutable cell = BlockPos.ofFloored(tip).mutableCopy();
        ceiling = cell.getY();
        for (int i = 0; i < 4; i++) {
            var water = world.getFluidState(cell);
            if (!water.isIn(FluidTags.WATER)) break;
            float height = water.getHeight(world, cell);
            ceiling = cell.getY() + (double)height;
            if (height < 1) break;
            cell.setY(cell.getY() + 1);
        }
        if (!rush && player.age % 2 != 0) return;
        for (int i = 0; i < (rush ? 3 : 1); i++) {
            float a = world.random.nextFloat() * MathHelper.TAU;
            float t = world.random.nextFloat();
            position(t, a);
            world.addParticle(ParticleTypes.BUBBLE, tip.x + pixel.x, tip.y + pixel.y, tip.z + pixel.z,
                    -.11 * axis.x + side.x * MathHelper.cos(a) * .13, .04, -.11 * axis.z + side.z * MathHelper.cos(a) * .13);
        }
    }

    private void position(float t, float angle) {
        float radius = (.27f + t * (rushing ? 1.62f : 1.05f)) * scale;
        pixel.set(axis).mul((.16f - t * (rushing ? 5.3f : 3.8f)) * scale)
                .fma(radius * MathHelper.cos(angle), side)
                .fma(radius * MathHelper.sin(angle), up);
    }

    void draw(WorldRenderContext context, VertexConsumer out, long now) {
        if (now != tick) return;
        float delta = context.tickDelta();
        Vec3d center = last.lerp(tip, delta);
        Vec3d eye = context.camera().getPos();
        var stack = context.matrixStack();
        stack.push();
        stack.translate(center.x - eye.x, center.y - eye.y, center.z - eye.z);
        var rotation = context.camera().getRotation();
        stack.multiply(rotation);
        Matrix4f pose = stack.peek().getPositionMatrix();
        float phase = ((now % 16) + delta) / 16;
        int bands = rushing ? 5 : 3;
        for (int band = 0; band < bands; band++) {
            float t = (phase + (float)band / bands) % 1;
            float fade = strength * Math.min(1, t * 12) * (1 - t * t);
            int count = rushing ? 22 : 14;
            for (int k = 0; k < count; k++) {
                int seed = k * 31 + band * 17;
                if (seed % 7 < 2) continue;
                float angle = (k + band * .37f) * (MathHelper.TAU / count);
                float radius = scale * (seed % 3 == 0 ? .048f : .033f);
                int length = seed % 4 == 0 ? 3 : 1;
                for (int n = 0; n < length; n++) {
                    position(t + (seed % 5) * .008f + n * .014f, angle);
                    if (center.y + pixel.y >= ceiling - radius) continue;
                    rotation.transformInverse(pixel);
                    float x = pixel.x, y = pixel.y, z = pixel.z;
                    float white = seed % 3 == 0 ? .85f : .38f;
                    float alpha = fade * (.86f - n * .22f) * (rushing ? 1 : .55f);
                    out.vertex(pose, x-radius, y-radius, z).color(white, .91f, 1, alpha).next();
                    out.vertex(pose, x+radius, y-radius, z).color(white, .91f, 1, alpha).next();
                    out.vertex(pose, x+radius, y+radius, z).color(white, .91f, 1, alpha).next();
                    out.vertex(pose, x-radius, y+radius, z).color(white, .91f, 1, alpha).next();
                }
            }
        }
        stack.pop();
    }
}
