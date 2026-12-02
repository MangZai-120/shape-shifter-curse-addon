package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughParryStroke;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

/** Aim the authored blade path at the predicted 3D contact. Keep the socket and the V3 joint distribution. */
final class BoughParryRig {
    private static final float[] AIM = {0f, .30f, .65f, .90f, 1f, 1f};
    private final GeoBone[] chain;
    private final int[] offsets;
    private final int first;
    private final Vector3f blade;
    private final Vector3f[] points = new Vector3f[7];
    private final Quaternionf[] binding = new Quaternionf[6];
    private final Matrix4f frame = new Matrix4f(), socket = new Matrix4f(), inverse = new Matrix4f();
    private final Vector3f target = new Vector3f(), axis = new Vector3f(), link = new Vector3f();
    private final Vector3f angles = new Vector3f();
    private final Quaternionf aim = new Quaternionf(), rotation = new Quaternionf();
    private final Matrix3f rotationMatrix = new Matrix3f();

    BoughParryRig(GeoBone[] chain, int[] offsets, int first, Vector3f blade) {
        this.chain = chain;
        this.offsets = offsets;
        this.first = first;
        this.blade = blade;
        for (int i = 0; i < points.length; i++) points[i] = new Vector3f();
        for (int i = 0; i < binding.length; i++) binding[i] = new Quaternionf();
    }

    private void orientation(int i, float[] pose, Quaternionf out) {
        var bind = chain[i].getInitialSnapshot();
        int o = offsets[i];
        if (o < 0) out.rotationZYX(bind.getRotZ(), bind.getRotY(), bind.getRotX());
        else out.rotationZYX(bind.getRotZ() + pose[o + 2] * MathHelper.RADIANS_PER_DEGREE,
                bind.getRotY() - pose[o + 1] * MathHelper.RADIANS_PER_DEGREE,
                bind.getRotX() - pose[o] * MathHelper.RADIANS_PER_DEGREE);
    }

    private void toPivot(int i, float[] pose) {
        GeoBone b = chain[i];
        int o = offsets[i];
        if (o >= 0) frame.translate(-pose[o + 3] / 16, pose[o + 4] / 16, pose[o + 5] / 16);
        frame.translate(b.getPivotX() / 16, b.getPivotY() / 16, b.getPivotZ() / 16);
    }

    private void fromPivot(int i, float[] pose, Quaternionf q) {
        GeoBone b = chain[i];
        int o = offsets[i];
        frame.rotate(q);
        if (o >= 0) frame.scale(pose[o + 6], pose[o + 7], pose[o + 8]);
        frame.translate(-b.getPivotX() / 16, -b.getPivotY() / 16, -b.getPivotZ() / 16);
    }

    void fit(float[] pose, float[] scratch, BoughClips.Clip clip, BoughParryVisual stroke, float ticks) {
        if (clip == null || chain.length - first != 6) return;
        for (int i = first; i < chain.length; i++) if (offsets[i] < 0) return;
        // The reference is relative to the second joint. Sample once per swing, independent
        // of body yaw, live gait and camera. It also works with replacement animation assets.
        if (stroke.referenceRig != this || stroke.referenceClip != clip) {
            frame.identity();
            for (int i = first + 1; i < chain.length; i++) {
                clip.sampleBone(offsets[i], stroke.referencePhase / 20f, scratch);
                if (i != first + 1) toPivot(i, scratch);
                orientation(i, scratch, rotation);
                fromPivot(i, scratch, rotation);
            }
            frame.transformPosition(blade, stroke.referenceTip);
            stroke.referenceRig = this;
            stroke.referenceClip = clip;
        }
        frame.identity();
        for (int i = 0; i < chain.length; i++) {
            toPivot(i, pose);
            if (i == first + 1) {
                socket.set(frame);
                frame.identity();
            }
            Quaternionf q = i > first ? binding[i - first] : rotation;
            orientation(i, pose, q);
            if (i > first) frame.getTranslation(points[i - first]);
            fromPivot(i, pose, q);
        }
        frame.transformPosition(blade, points[6]);
        stroke.modelContact(target);
        float follow = stroke.followRibbon(target);
        axis.set(stroke.referenceTip).lerp(points[6], follow);
        socket.invertAffine(inverse).transformPosition(target);
        float distance = target.length(), authored = axis.length();
        if (distance < .001f || authored < .001f) return;
        aim.rotationTo(axis.div(authored), target.div(distance));
        float reach = distance / authored;
        float weight = smooth(ticks / BoughParryStroke.CUT_START)
                * smooth((BoughParryStroke.END_TICK - ticks) / (BoughParryStroke.END_TICK - BoughParryStroke.CUT_END));
        weight = Math.max(weight, follow);
        // Lift or lower the whole authored rod and blade together. The first link retains its
        // authored rotation, later links take progressively more of the aiming correction.
        for (int i = 2; i <= 6; i++) {
            float w = weight * AIM[i - 1];
            rotation.identity().slerp(aim, w).transform(points[i]);
            points[i].mul(MathHelper.lerp(w, 1f, reach));
        }
        frame.identity();
        for (int i = first + 1; i < chain.length; i++) {
            int n = i - first, o = offsets[i];
            GeoBone b = chain[i];
            if (n < 5) {
                GeoBone next = chain[i + 1];
                int child = offsets[i + 1];
                link.set(next.getPivotX() - pose[child + 3], next.getPivotY() + pose[child + 4], next.getPivotZ() + pose[child + 5]).div(16);
            } else link.set(blade);
            link.sub(b.getPivotX() / 16, b.getPivotY() / 16, b.getPivotZ() / 16);
            frame.invertAffine(inverse).transformPosition(points[n + 1], target);
            axis.set(link).mul(pose[o + 6], pose[o + 7], pose[o + 8]);
            int longitudinal = n == 5 ? 1 : 2;
            float component = link.get(longitudinal);
            if (Math.abs(component) > .001f) {
                float lateral = axis.lengthSquared() - axis.get(longitudinal) * axis.get(longitudinal);
                float scale = MathHelper.clamp((float)Math.sqrt(Math.max(0, target.lengthSquared() - lateral)) / Math.abs(component), .08f, 6f);
                pose[o + 6 + longitudinal] = scale;
                axis.setComponent(longitudinal, component * scale);
            }
            if (axis.lengthSquared() > 1e-9f && target.lengthSquared() > 1e-9f) {
                binding[n].transform(axis.normalize());
                rotation.rotationTo(axis, target.normalize()).mul(binding[n]).normalize();
            } else rotation.set(binding[n]);
            frame.rotate(rotation).scale(pose[o + 6], pose[o + 7], pose[o + 8]).translate(link);
            var bind = b.getInitialSnapshot();
            BoughAnimation.readJointAngles(rotation, rotationMatrix, angles);
            pose[o] = (bind.getRotX() - angles.x) * MathHelper.DEGREES_PER_RADIAN;
            pose[o + 1] = (bind.getRotY() - angles.y) * MathHelper.DEGREES_PER_RADIAN;
            pose[o + 2] = (angles.z - bind.getRotZ()) * MathHelper.DEGREES_PER_RADIAN;
        }
    }

    private static float smooth(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
