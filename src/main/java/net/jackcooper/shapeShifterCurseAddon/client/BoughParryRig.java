package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

/** Fit the six existing links to the actual cutting edge. All lengths come from the baked model. */
final class BoughParryRig {
    private final GeoBone[] chain;
    private final int[] offsets;
    private final int first;
    private final Vector3f blade;
    private final Vector3f[] joints = vectors(7), intrinsic = vectors(6);
    private final Quaternionf[] binding = new Quaternionf[6];
    private final float[] lengths = new float[6];
    private final Matrix4f frame = new Matrix4f();
    private final Matrix3f rotation = new Matrix3f();
    private final Quaternionf parent = new Quaternionf(), orientation = new Quaternionf(), turn = new Quaternionf();
    private final Vector3f root = new Vector3f(), wrist = new Vector3f(), tip = new Vector3f();
    private final Vector3f axis = new Vector3f(), target = new Vector3f();

    BoughParryRig(GeoBone[] chain, int[] offsets, int first, Vector3f blade) {
        this.chain = chain;
        this.offsets = offsets;
        this.first = first;
        this.blade = blade;
        for (int i = 0; i < binding.length; i++) binding[i] = new Quaternionf();
    }

    private static Vector3f[] vectors(int n) {
        Vector3f[] result = new Vector3f[n];
        for (int i = 0; i < n; i++) result[i] = new Vector3f();
        return result;
    }

    void fit(float[] pose, BoughParryVisual stroke, float ticks) {
        if (chain.length - first != 6 || ticks <= 0 || ticks >= 8.6f) return;
        float weight = ease(ticks / 2.8f) * (1f - ease((ticks - 4.45f) / 4.15f));
        frame.identity();
        for (int i = 0; i < chain.length; i++) {
            GeoBone bone = chain[i];
            int o = offsets[i];
            var bind = bone.getInitialSnapshot();
            float x = bind.getRotX(), y = bind.getRotY(), z = bind.getRotZ();
            if (o >= 0) {
                frame.translate(-pose[o + 3] / 16, pose[o + 4] / 16, pose[o + 5] / 16);
                x -= pose[o] * MathHelper.RADIANS_PER_DEGREE;
                y -= pose[o + 1] * MathHelper.RADIANS_PER_DEGREE;
                z += pose[o + 2] * MathHelper.RADIANS_PER_DEGREE;
            }
            float px = bone.getPivotX() / 16, py = bone.getPivotY() / 16, pz = bone.getPivotZ() / 16;
            frame.translate(px, py, pz);
            if (i == first) frame.getUnnormalizedRotation(parent).normalize();
            if (i >= first) {
                if (o < 0) return;
                frame.getTranslation(joints[i - first]);
                binding[i - first].rotationZYX(z, y, x);
            }
            frame.rotateZYX(z, y, x);
            if (o >= 0) frame.scale(pose[o + 6], pose[o + 7], pose[o + 8]);
            frame.translate(-px, -py, -pz);
        }
        frame.transformPosition(blade, joints[6]);
        root.set(joints[0]);
        orientation.set(parent);
        float reach = 0f;
        for (int i = 0; i < 6; i++) {
            axis.set(joints[i + 1]).sub(joints[i]);
            lengths[i] = axis.length();
            if (lengths[i] < .001f) return;
            if (i < 5) reach += lengths[i];
            orientation.mul(binding[i]);
            orientation.transformInverse(axis, intrinsic[i]).normalize();
        }
        stroke.targets(ticks, tip, wrist);
        // Move the point along a compact lifted path. Blending six rotations independently
        // swings their combined lever far outside the stroke, particularly on the return.
        target.set(wrist).sub(tip).normalize();
        axis.set(joints[5]).sub(joints[6]).normalize();
        turn.rotationTo(axis, target);
        orientation.identity().slerp(turn, weight).transform(axis);
        tip.lerp(joints[6], 1f - weight);
        tip.y += .48f * weight * (1f - weight);
        wrist.set(tip).fma(lengths[5], axis);
        if (root.distance(wrist) > reach) {
            // Keep the point exact at the edge of reach. Choose the nearest feasible
            // blade angle on the intersection of the wrist and tip spheres.
            axis.set(tip).sub(root);
            float d = axis.length();
            if (d > .001f) {
                axis.div(d);
                float along =
                        MathHelper.clamp((reach * reach + d * d - lengths[5] * lengths[5]) / (2 * d), -reach, reach);
                target.set(wrist).sub(root);
                target.fma(-target.dot(axis), axis);
                if (target.lengthSquared() < 1e-7f) target.set(0, 1, 0).fma(-axis.y, axis);
                target.normalize((float) Math.sqrt(Math.max(0, reach * reach - along * along)));
                wrist.set(root).fma(along, axis).add(target);
            }
        }
        for (int iteration = 0; iteration < 8; iteration++) {
            joints[5].set(wrist);
            for (int i = 4; i >= 0; i--) constrain(joints[i], joints[i + 1], lengths[i]);
            joints[0].set(root);
            for (int i = 1; i <= 5; i++) constrain(joints[i], joints[i - 1], lengths[i - 1]);
            if (joints[5].distanceSquared(wrist) < .000004f) break;
        }
        joints[6].set(tip);
        for (int i = 0; i < 6; i++) {
            orientation.set(parent).mul(binding[i]);
            orientation.transform(intrinsic[i], axis);
            target.set(joints[i + 1]).sub(joints[i]).normalize();
            turn.rotationTo(axis, target).mul(orientation);
            parent.conjugate(orientation).mul(turn).normalize();
            parent.set(turn).normalize();
            orientation.get(rotation);
            GeoBone bone = chain[first + i];
            var b = bone.getInitialSnapshot();
            int o = offsets[first + i];
            float x = (float) Math.atan2(rotation.m12(), rotation.m22());
            float y = (float) Math.atan2(-rotation.m02(), Math.hypot(rotation.m00(), rotation.m01()));
            float z = (float) Math.atan2(rotation.m01(), rotation.m00());
            pose[o] = (b.getRotX() - x) * MathHelper.DEGREES_PER_RADIAN;
            pose[o + 1] = (b.getRotY() - y) * MathHelper.DEGREES_PER_RADIAN;
            pose[o + 2] = (z - b.getRotZ()) * MathHelper.DEGREES_PER_RADIAN;
        }
    }

    private static void constrain(Vector3f point, Vector3f pivot, float length) {
        point.sub(pivot);
        if (point.lengthSquared() < 1e-9f) point.set(0, 1, 0);
        point.normalize(length).add(pivot);
    }

    private static float ease(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
