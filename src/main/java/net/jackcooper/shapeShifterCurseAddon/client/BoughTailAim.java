package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

final class BoughTailAim {
    private final GeoBone[] chain;
    private final String[] trackNames;
    private final int[] offsets;
    private final int tailStart;
    private final Quaternionf parent = new Quaternionf(), local = new Quaternionf(), steered = new Quaternionf();
    private final Matrix3f rotation = new Matrix3f();
    private final Vector3f axis = new Vector3f(), angles = new Vector3f();
    private final Vector3f bladeRoot = new Vector3f(), bladeTip = new Vector3f();
    private final Matrix4f boneMatrix = new Matrix4f();
    private final MatrixStack renderedBones = new MatrixStack();
    private final float[] trailPose;

    BoughTailAim(GeoBone tip, String[] names) {
        trackNames = names;
        var ancestors = new ArrayList<GeoBone>();
        for (GeoBone b = tip; b != null; b = b.getParent()) ancestors.add(b);
        Collections.reverse(ancestors);
        chain = ancestors.toArray(GeoBone[]::new);
        offsets = new int[chain.length];
        var tracks = Arrays.asList(names);
        int root = chain.length;
        for (int i = 0; i < chain.length; i++) {
            chain[i].saveInitialSnapshot();
            offsets[i] = tracks.indexOf(chain[i].getName()) * BoughClips.STRIDE;
            if (chain[i].getName().equals("tail_1")) root = i;
        }
        tailStart = root;
        trailPose = new float[names.length * BoughClips.STRIDE];
        if (tip != null) {
            bladeRoot.set(tip.getPivotX(), tip.getPivotY(), tip.getPivotZ()).div(16f);
            bladeTip.set(bladeRoot);
            // The distal corner belongs to a rotated flat cube, well beyond the final joint's pivot.
            MatrixStack stack = new MatrixStack();
            Vector3f v = new Vector3f();
            for (var cube : tip.getCubes()) {
                stack.push();
                RenderUtils.translateToPivotPoint(stack, cube);
                RenderUtils.rotateMatrixAroundCube(stack, cube);
                RenderUtils.translateAwayFromPivotPoint(stack, cube);
                for (var quad : cube.quads()) {
                    if (quad == null) continue;
                    for (var vertex : quad.vertices()) {
                        stack.peek().getPositionMatrix().transformPosition(v.set(vertex.position()));
                        if (v.distanceSquared(bladeRoot) > bladeTip.distanceSquared(bladeRoot)) bladeTip.set(v);
                    }
                }
                stack.pop();
            }
        }
    }

    boolean canTrace(String[] names) {
        return trackNames == names && bladeTip.distanceSquared(bladeRoot) > 1e-8f;
    }

    void renderedBlade(Matrix4f root, Vector3f tip, Vector3f base) {
        renderedBones.push();
        renderedBones.peek().getPositionMatrix().set(root);
        for (GeoBone bone : chain) RenderUtils.prepMatrixForBone(renderedBones, bone);
        var transform = renderedBones.peek().getPositionMatrix();
        transform.transformPosition(bladeTip, tip);
        transform.transformPosition(bladeRoot, base);
        renderedBones.pop();
    }

    void sampleBlade(PlayerEntity player, float delta, float seconds, BoughAction action, float pitch,
                     BoughClips.Clip strike, BoughClips.Clip gait, float gaitSeconds,
                     Matrix4f root, Vector3f tip, Vector3f base) {
        for (int i = 0; i < chain.length; i++) {
            if (offsets[i] < 0) continue;
            if (i < tailStart && gait != null) gait.sampleBone(offsets[i], gaitSeconds, trailPose);
            else strike.sampleBone(offsets[i], seconds, trailPose);
        }
        apply(player, delta, seconds, action, pitch, trailPose, trailPose);
        boneMatrix.set(root);
        for (int i = 0; i < chain.length; i++) {
            GeoBone b = chain[i];
            var bind = b.getInitialSnapshot();
            int o = offsets[i];
            float x = bind.getRotX(), y = bind.getRotY(), z = bind.getRotZ();
            if (o >= 0) {
                x -= trailPose[o] * MathHelper.RADIANS_PER_DEGREE;
                y -= trailPose[o + 1] * MathHelper.RADIANS_PER_DEGREE;
                z += trailPose[o + 2] * MathHelper.RADIANS_PER_DEGREE;
                boneMatrix.translate(-trailPose[o + 3] / 16, trailPose[o + 4] / 16, trailPose[o + 5] / 16);
            }
            float px = b.getPivotX() / 16, py = b.getPivotY() / 16, pz = b.getPivotZ() / 16;
            boneMatrix.translate(px, py, pz).rotateZYX(z, y, x);
            if (o >= 0) boneMatrix.scale(trailPose[o + 6], trailPose[o + 7], trailPose[o + 8]);
            boneMatrix.translate(-px, -py, -pz);
        }
        boneMatrix.transformPosition(bladeTip, tip);
        boneMatrix.transformPosition(bladeRoot, base);
    }

    void apply(PlayerEntity player, float delta, float seconds, BoughAction action, float sweepPitch, float[] body, float[] tail) {
        if (tailStart == chain.length) return;
        boolean thrust = action == BoughAction.THRUST;
        float strength = smooth(seconds / .22f) * (1f - smooth((seconds - (thrust ? .36f : .50f)) / .27f));
        if (strength <= 0) return;
        float angle;
        if (thrust) {
            float bodyYaw = MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw);
            float lookYaw = player == MinecraftClient.getInstance().player ? player.getYaw()
                    : MathHelper.lerpAngleDegrees(delta, player.prevHeadYaw, player.headYaw);
            float pitch = player == MinecraftClient.getInstance().player ? player.getPitch() : player.getPitch(delta);
            var aim = BoughTailStrike.direction(0, lookYaw - bodyYaw, pitch);
            angle = (float) Math.acos(MathHelper.clamp(aim.z, -1, 1)) * strength;
            axis.set((float) -aim.y, (float) aim.x, 0);
        } else {
            angle = sweepPitch * MathHelper.RADIANS_PER_DEGREE * strength;
            axis.set(1, 0, 0);
        }
        if (Math.abs(angle) < 1e-5f) return;
        axis.normalize();
        parent.identity();
        int count = chain.length - tailStart;
        float weightSum = count * (count + 1) / 2f;
        // Pitch the authored sweep as one piece at the tail root. The thrust steers along the chain.
        int end = thrust ? chain.length : tailStart + 1;
        for (int i = 0; i < end; i++) {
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
                float share = thrust ? (i - tailStart + 1) / weightSum : 1f;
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
