package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.Arrays;

/** A hanging tail supported at the hips and by the underside of the mounted hammer. */
final class BoughHammerPose {
    // The central iron cube spans [-4, 1, -4] to [4, 9, 4] pixels in meteor_hammer.geo.json.
    // Its baked mount pivot is (1/6, -5/3, 0).
    static final float CORE_HALF = 4f / 16f;
    static final float CORE_X = -.16667f / 16f, CORE_Y = 6.66667f / 16f;
    private static final int LINKS = 6;

    private record Link(GeoBone bone, int offset, Vector3f span, float length, float along, float bow) {}

    private final Link[] links;
    private final float totalLength;
    private final Vector3f end = new Vector3f();

    private final Quaternionfc mountRotation;
    private final Matrix4f trial = new Matrix4f();
    private final Matrix3f coreAxes = new Matrix3f();
    private final float[] pitchChanges = new float[LINKS];
    private final float[] ground = new float[LINKS];

    BoughHammerPose(GeoBone[] chain, int[] offsets, int first, Vector3f mount, Vector3f blade, Quaternionfc mountRotation) {
        this.mountRotation = mountRotation;
        Link[] rig = new Link[LINKS];
        float length = 0f;
        boolean complete = chain.length - first == LINKS && mount.distanceSquared(blade) > 1e-8f;
        for (int n = 0; complete && n < LINKS; n++) {
            int i = first + n;
            GeoBone bone = chain[i];
            Vector3f span;
            if (n == LINKS - 1) {
                span = mountRotation.transform(new Vector3f(CORE_X, CORE_Y, 0));
            } else {
                GeoBone next = chain[i + 1];
                span = new Vector3f(next.getPivotX() - bone.getPivotX(), next.getPivotY() - bone.getPivotY(),
                        next.getPivotZ() - bone.getPivotZ()).div(16f);
            }
            float size = span.length();
            complete = offsets[i] >= 0 && size > .0001f;
            float along = n / (LINKS - 1f);
            rig[n] = new Link(bone, offsets[i], span, size, along, 4f * along * (1f - along));
            length += size;
        }
        links = complete ? rig : new Link[0];
        totalLength = length;
    }

    // Vary the slope continuously along the chain. One shared bend carries the weight
    // and clears intermediate terrain without pulling each joint to a separate height.
    private float bend(float hip, float first, float last, float coreHeight) {
        float y = hip, influence = 0, bend = -1f;
        for (int n = 0; n < links.length; n++) {
            Link link = links[n];
            y += link.length * MathHelper.lerp(link.along, first, last);
            influence += link.length * link.bow;
            if (influence > 0) {
                float support = ground[n] + (n == LINKS - 1 ? coreHeight : .11f);
                bend = Math.max(bend, (support - y) / influence);
            }
        }
        return MathHelper.clamp(bend, -.75f, .75f);
    }

    void apply(Matrix4f frame, Matrix3f parentAxes, BoughHammerDrag drag, float delta, float[] pose) {
        if (links.length == 0) return;
        // The rendered bend moves the head horizontally as well as vertically. Probing from that
        // result makes a hammer on a lip alternate between the upper and lower blocks at rest.
        if (drag.needsProbes()) {
            for (int plane = 0; plane < BoughHammerDrag.PROBE_PLANES; plane++) {
                float floor = BoughHammerDrag.probeHeight(plane);
                Arrays.fill(ground, floor);
                float slope = endSlope(floor);
                coreAxes.set(parentAxes);
                fit(trial.set(frame), pose, slope, initialHeight(slope), drag, plane);
            }
        }
        for (int n = 0; n < LINKS; n++) ground[n] = drag.floor(n, delta);
        float last = endSlope(ground[LINKS - 1]);
        float height = initialHeight(last);
        Vector3f span = links[LINKS - 1].span;
        for (int pass = 0; pass < 3; pass++) {
            coreAxes.set(parentAxes);
            fit(trial.set(frame), pose, last, height, null, 0);
            float scaledRise = trial.m01() * span.x + trial.m11() * span.y + trial.m21() * span.z;
            coreAxes.rotate(mountRotation);
            float rigidRise = coreAxes.m01() * CORE_X + coreAxes.m11() * CORE_Y;
            // Project the rigid cube's half-extents onto world up, including roll and the mount offset.
            float support = verticalRadius() + scaledRise - rigidRise;
            if (Math.abs(support - height) < .00025f) break;
            height = support;
        }
        float weight = drag.weight(delta);
        for (int n = 0; n < links.length; n++) {
            pose[links[n].offset] -= pitchChanges[n] * MathHelper.DEGREES_PER_RADIAN * weight;
        }
    }

    private float verticalRadius() {
        return CORE_HALF * (Math.abs(coreAxes.m01()) + Math.abs(coreAxes.m11()) + Math.abs(coreAxes.m21()));
    }

    private static float endSlope(float floor) {
        return Math.max(-.45f, -.14f + .4f * Math.min(0f, floor));
    }

    private static float initialHeight(float slope) {
        return CORE_HALF * (Math.abs(slope) + MathHelper.sqrt(1f - slope * slope));
    }

    private void fit(Matrix4f frame, float[] pose, float last, float coreHeight, BoughHammerDrag probes, int plane) {
        float floor = ground[LINKS - 1];
        float first = 0, bend = 0;
        for (int n = 0; n < links.length; n++) {
            Link link = links[n];
            GeoBone bone = link.bone;
            var bind = bone.getInitialSnapshot();
            int o = link.offset;
            float px = bone.getPivotX() / 16f, py = bone.getPivotY() / 16f, pz = bone.getPivotZ() / 16f;
            float y = bind.getRotY() - pose[o + 1] * MathHelper.RADIANS_PER_DEGREE;
            float z = bind.getRotZ() + pose[o + 2] * MathHelper.RADIANS_PER_DEGREE;
            frame.translate(-pose[o + 3] / 16f + px, pose[o + 4] / 16f + py, pose[o + 5] / 16f + pz).rotateZ(z).rotateY(y);
            float x = bind.getRotX() - pose[o] * MathHelper.RADIANS_PER_DEGREE;
            Vector3f v = link.span;
            float vx = v.x * pose[o + 6], vy = v.y * pose[o + 7], vz = v.z * pose[o + 8];
            // The endpoint rises by a + b cos(x) + c sin(x) at pitch x.
            // The authored yaw and roll remain in the parent frame, including the curled sitting pose.
            float a = frame.m01() * vx;
            float b = frame.m11() * vy + frame.m21() * vz;
            float c = frame.m21() * vy - frame.m11() * vz;
            if (n == 0) {
                float authored = elevation((a + b * MathHelper.cos(x) + c * MathHelper.sin(x)) / link.length);
                float chord = elevation((floor + coreHeight - frame.m31()) / totalLength);
                first = MathHelper.sin(authored + MathHelper.clamp(chord - authored, -17f * MathHelper.RADIANS_PER_DEGREE, 0));
                bend = bend(frame.m31(), first, last, coreHeight);
            }
            float rise = link.length * (MathHelper.lerp(link.along, first, last) + bend * link.bow);
            float change = hingeChange(x, rise - a, b, c);
            pitchChanges[n] = change;
            coreAxes.rotateZYX(z, y, x + change);
            frame.rotateX(x + change).scale(pose[o + 6], pose[o + 7], pose[o + 8]);
            if (probes != null && (n & 1) == 1) {
                if (n == LINKS - 1) {
                    coreAxes.rotate(mountRotation).transform(end.set(CORE_X, CORE_Y, 0));
                    end.add(frame.m30(), frame.m31() - verticalRadius(), frame.m32());
                    probes.recordCore(plane, end, coreAxes);
                } else {
                    frame.transformPosition(v, end);
                    end.y -= .11f;
                    probes.recordProbe(plane, n / 2, end);
                }
            }
            frame.translate(-px, -py, -pz);
        }
    }

    private static float elevation(float sine) {
        return (float)Math.asin(MathHelper.clamp(sine, -1f, 1f));
    }

    private static float hingeChange(float x, float rise, float b, float c) {
        float range = (float)Math.hypot(b, c);
        if (range < 1e-6f) return 0f;
        float center = (float)Math.atan2(c, b) - x;
        float angle = (float)Math.acos(MathHelper.clamp(rise / range, -1f, 1f));
        float plus = MathHelper.wrapDegrees((center + angle) * MathHelper.DEGREES_PER_RADIAN);
        float minus = MathHelper.wrapDegrees((center - angle) * MathHelper.DEGREES_PER_RADIAN);
        float nearer = Math.abs(plus) < Math.abs(minus) ? plus : minus;
        return MathHelper.clamp(nearer, -75f, 75f) * MathHelper.RADIANS_PER_DEGREE;
    }
}
