package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

final class BoughTailAim {
    private final GeoBone[] chain;
    private final int[] offsets;
    private final int tailStart;
    private final Quaternionf parent = new Quaternionf(), local = new Quaternionf(), steered = new Quaternionf();
    private final Matrix3f rotation = new Matrix3f();
    private final Vector3f axis = new Vector3f(), angles = new Vector3f();

    BoughTailAim(GeoBone tip, String[] names) {
        var ancestors = new ArrayList<GeoBone>();
        for (GeoBone b = tip; b != null; b = b.getParent()) ancestors.add(b);
        Collections.reverse(ancestors);
        chain = ancestors.toArray(GeoBone[]::new);
        offsets = new int[chain.length];
        var tracks = Arrays.asList(names);
        int root = chain.length;
        for (int i = 0; i < chain.length; i++) {
            offsets[i] = tracks.indexOf(chain[i].getName()) * BoughClips.STRIDE;
            if (chain[i].getName().equals("tail_1")) root = i;
        }
        tailStart = root;
    }

    void apply(PlayerEntity player, float delta, float seconds, float[] body, float[] tail) {
        if (tailStart == chain.length) return;
        float strength = smooth(seconds / .22f) * (1f - smooth((seconds - .36f) / .27f));
        if (strength <= 0) return;
        float bodyYaw = MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw);
        float lookYaw = player == MinecraftClient.getInstance().player ? player.getYaw()
                : MathHelper.lerpAngleDegrees(delta, player.prevHeadYaw, player.headYaw);
        float pitch = player == MinecraftClient.getInstance().player ? player.getPitch() : player.getPitch(delta);
        var aim = BoughTailStrike.direction(0, lookYaw - bodyYaw, pitch);
        float angle = (float) Math.acos(MathHelper.clamp(aim.z, -1, 1)) * strength;
        if (angle < 1e-5f) return;
        axis.set((float) -aim.y, (float) aim.x, 0).normalize();
        parent.identity();
        int count = chain.length - tailStart;
        float weightSum = count * (count + 1) / 2f;
        for (int i = 0; i < chain.length; i++) {
            int offset = offsets[i];
            float[] pose = i < tailStart ? body : tail;
            var bind = chain[i].getInitialSnapshot();
            float x = bind.getRotX(), y = bind.getRotY(), z = bind.getRotZ();
            if (offset >= 0) {
                x -= pose[offset] * MathHelper.RADIANS_PER_DEGREE;
                y -= pose[offset + 1] * MathHelper.RADIANS_PER_DEGREE;
                z += pose[offset + 2] * MathHelper.RADIANS_PER_DEGREE;
            }
            local.rotationZYX(z, y, x);
            if (i >= tailStart && offset >= 0) {
                // Express this segment's share of the model-space turn in its authored parent frame.
                float share = (i - tailStart + 1) / weightSum;
                parent.conjugate(steered).rotateAxis(angle * share, axis).mul(parent).mul(local).normalize().get(rotation);
                angles.set((float) Math.atan2(rotation.m12(), rotation.m22()),
                        (float) Math.atan2(-rotation.m02(), Math.hypot(rotation.m00(), rotation.m01())),
                        (float) Math.atan2(rotation.m01(), rotation.m00()));
                // Choose the equivalent Euler representation nearest the keyframe at gimbal crossings.
                if (distance(angles.x, x) + distance(angles.y, y) + distance(angles.z, z)
                        > distance(angles.x + MathHelper.PI, x) + distance(MathHelper.PI - angles.y, y) + distance(angles.z + MathHelper.PI, z)) {
                    angles.set(angles.x + MathHelper.PI, MathHelper.PI - angles.y, angles.z + MathHelper.PI);
                }
                pose[offset] -= MathHelper.wrapDegrees((angles.x - x) * MathHelper.DEGREES_PER_RADIAN);
                pose[offset + 1] -= MathHelper.wrapDegrees((angles.y - y) * MathHelper.DEGREES_PER_RADIAN);
                pose[offset + 2] += MathHelper.wrapDegrees((angles.z - z) * MathHelper.DEGREES_PER_RADIAN);
            }
            parent.mul(local);
        }
    }

    private static float distance(float a, float b) {
        return Math.abs(MathHelper.wrapDegrees((a - b) * MathHelper.DEGREES_PER_RADIAN));
    }

    private static float smooth(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
