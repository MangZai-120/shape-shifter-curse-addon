package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Vector3f;

final class BoughHammerDrag {
    private static final float TURN_FOLLOW_RATE = .10f;
    private static final float MAX_TURN_LAG = 48f;

    // Potential contact paths on a rise, at foot level and over a drop, all in model space.
    static final int PROBE_PLANES = 3;
    private static final float TOP = 1.30f, BOTTOM = -1.35f;
    private final float[] floors = new float[3], previousFloors = new float[3];
    private final Vector3f[][] probes = new Vector3f[PROBE_PLANES][3];
    private final Matrix3f[] coreAxes = new Matrix3f[PROBE_PLANES];
    private int lastPose = -1;
    private float strength, previousStrength;
    private float lastBodyYaw, bodyLead, previousBodyLead;
    private int tick = -1;

    BoughHammerDrag() {
        for (int plane = 0; plane < PROBE_PLANES; plane++) {
            coreAxes[plane] = new Matrix3f();
            for (int i = 0; i < probes[plane].length; i++) probes[plane][i] = new Vector3f();
        }
    }

    void tick(PlayerEntity player, boolean walkingPose) {
        if (tick == player.age) return;
        boolean mounted = walkingPose && BoughStance.hammerMounted(player);
        boolean reset = tick < 0 || player.age - tick != 1 || player.squaredDistanceTo(player.prevX, player.prevY, player.prevZ) > 9;
        tick = player.age;
        previousStrength = reset ? (mounted ? 1f : 0f) : strength;
        strength = MathHelper.stepTowards(previousStrength, mounted ? 1f : 0f, .13f);
        if (strength == 0 && previousStrength == 0) return;
        boolean start = reset || previousStrength == 0;
        // Keep a bounded lead in Minecraft yaw. Continuous turns can cross 180 degrees many times.
        previousBodyLead = start ? 0f : bodyLead;
        float step = start ? 0f : MathHelper.wrapDegrees(player.bodyYaw - lastBodyYaw);
        bodyLead = MathHelper.clamp((previousBodyLead + step) * (1f - TURN_FOLLOW_RATE), -MAX_TURN_LAG, MAX_TURN_LAG);
        lastBodyYaw = player.bodyYaw;
        if (start) lastPose = -1;
        // A low frame rate can skip several ticks. The last body-local path still turns with the player.
        boolean sampled = lastPose >= 0 && tick >= lastPose;
        double yaw = (sampled ? player.bodyYaw : player.bodyYaw - bodyLead) * MathHelper.RADIANS_PER_DEGREE;
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        float width = BoughAnimation.modelWidth(player, 1f), height = BoughAnimation.modelHeight(player, 1f);
        for (int i = 0; i < floors.length; i++) {
            Vec3d top = probePoint(player, 0, i, sampled, sin, cos, width, height);
            Vec3d level = probePoint(player, 1, i, sampled, sin, cos, width, height);
            Vec3d bottom = probePoint(player, 2, i, sampled, sin, cos, width, height);
            double rx = .10f, rz = .10f;
            if (i == 2) {
                rx = sampled ? coreRadius(cos, -sin) : BoughHammerPose.CORE_HALF;
                rz = sampled ? coreRadius(sin, cos) : BoughHammerPose.CORE_HALF;
            }
            double surface = firstSupport(player, top, level, bottom, rx * width, rz * width, player.getY() + BOTTOM * height);
            float ground = (float)(surface - player.getY()) / height;
            previousFloors[i] = start ? ground : floors[i];
            // Ride up a step promptly, then let the weight settle over an edge.
            floors[i] = Math.max(ground, previousFloors[i] - .18f);
        }
    }

    float weight(float delta) {
        return MathHelper.lerp(delta, previousStrength, strength);
    }

    float bodyLeadDegrees(float delta) {
        return MathHelper.lerp(delta, previousBodyLead, bodyLead);
    }

    static float probeHeight(int plane) {
        return plane == 0 ? TOP : plane == 1 ? 0f : BOTTOM;
    }

    boolean needsProbes() { return lastPose != tick; }

    private Vec3d probePoint(PlayerEntity player, int plane, int i, boolean sampled,
                             double sin, double cos, float width, float height) {
        Vector3f probe = probes[plane][i];
        float side = sampled ? probe.x : 0f;
        float back = sampled ? probe.z - BoughAnimation.torsoOffset(player) : -(.8f + .70f * i);
        float y = sampled ? probe.y : probeHeight(plane);
        if (plane == 0) y = Math.max(TOP, y);
        return new Vec3d(player.getX() + (side * cos - back * sin) * width,
                player.getY() + y * height, player.getZ() + (side * sin + back * cos) * width);
    }

    private double coreRadius(double x, double z) {
        double extent = 0;
        for (Matrix3f m : coreAxes) {
            extent = Math.max(extent, Math.abs(x * m.m00() + z * m.m02()) + Math.abs(x * m.m10() + z * m.m12())
                    + Math.abs(x * m.m20() + z * m.m22()));
        }
        return BoughHammerPose.CORE_HALF * extent;
    }

    private static double firstSupport(PlayerEntity player, Vec3d top, Vec3d level, Vec3d bottom,
                                       double rx, double rz, double lowest) {
        Box search = new Box(top, level).union(new Box(level, bottom)).expand(rx, 1e-5, rz);
        double highest = lowest;
        // Overlap the rays at foot level so an exactly level block top is included from either side.
        Vec3d justAbove = level.add(0, 1e-5, 0), justBelow = level.add(0, -1e-5, 0);
        for (var shape : player.getWorld().getBlockCollisions(player, search)) {
            for (Box box : shape.getBoundingBoxes()) {
                Box footprint = box.expand(rx, 0, rz);
                highest = Math.max(highest, contactHeight(footprint, top, justBelow));
                if (highest < level.y) highest = Math.max(highest, contactHeight(footprint, justAbove, bottom));
            }
        }
        return highest;
    }

    private static double contactHeight(Box box, Vec3d from, Vec3d to) {
        if (box.contains(from)) return from.y;
        var hit = box.raycast(from, to);
        return hit.isPresent() ? hit.get().y : Double.NEGATIVE_INFINITY;
    }

    void recordProbe(int plane, int i, Vector3f underside) {
        probes[plane][i].set(underside);
        lastPose = tick;
    }

    void recordCore(int plane, Vector3f underside, Matrix3f axes) {
        recordProbe(plane, 2, underside);
        coreAxes[plane].set(axes);
    }

    float floor(int link, float delta) {
        float probe = Math.max(0f, (link - 1) * .5f);
        int a = (int)probe, b = Math.min(2, a + 1);
        float fraction = probe - a;
        return MathHelper.lerp(delta, MathHelper.lerp(fraction, previousFloors[a], previousFloors[b]),
                MathHelper.lerp(fraction, floors[a], floors[b]));
    }
}
