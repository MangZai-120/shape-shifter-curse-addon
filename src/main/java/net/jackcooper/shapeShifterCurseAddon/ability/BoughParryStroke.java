package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Short cutting arc in the defender's locked frame: right, up, forward, in blocks. */
public final class BoughParryStroke {
    public static final float END_TICK = 9f;
    public static final double EDGE_LENGTH = .24;

    private BoughParryStroke() {}

    public static Vec3d tipLocal(int direction, Vec3d anchor, double elapsedTicks) {
        double t = MathHelper.clamp((elapsedTicks - 2.45) / 2.10, 0, 1);
        double s = 2 * t * t * (3 - 2 * t) - 1;
        Vec3d radial = bearing(direction, anchor);
        double sweep = direction == BoughStance.TAIL_BLOCK_LEFT || direction == BoughStance.TAIL_BLOCK_BACK ? -.36 : .36;
        // The central point is the predicted intersection. The tip crosses it with speed.
        return anchor.add(radial.z * sweep * s - radial.x * .075 * s * s, -.20 * s,
                -radial.x * sweep * s - radial.z * .075 * s * s);
    }

    public static Vec3d bladeBaseLocal(int direction, Vec3d anchor, double elapsedTicks) {
        Vec3d tip = tipLocal(direction, anchor, elapsedTicks);
        Vec3d radial = bearing(direction, anchor);
        // Project only the distal cutting edge; the rest of the tail does not block a projectile.
        Vec3d edge = new Vec3d(radial.x, MathHelper.clamp((anchor.y - .95) * .9, -.72, .55), radial.z).normalize();
        return tip.subtract(edge.multiply(EDGE_LENGTH));
    }

    private static Vec3d bearing(int direction, Vec3d anchor) {
        double length = Math.sqrt(anchor.horizontalLengthSquared());
        if (length > .08) return new Vec3d(anchor.x / length, 0, anchor.z / length);
        return switch (direction) {
            case BoughStance.TAIL_BLOCK_RIGHT -> new Vec3d(1, 0, 0);
            case BoughStance.TAIL_BLOCK_LEFT -> new Vec3d(-1, 0, 0);
            case BoughStance.TAIL_BLOCK_BACK -> new Vec3d(0, 0, -1);
            default -> new Vec3d(0, 0, 1);
        };
    }
}
