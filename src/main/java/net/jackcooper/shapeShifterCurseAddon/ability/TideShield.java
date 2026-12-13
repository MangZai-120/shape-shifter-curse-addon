package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.util.math.Vec3d;

/** 水幕沿横向向内弯曲。渲染与拦截都使用持盾者视线所在的局部坐标系。 */
public record TideShield(Vec3d center, Vec3d forward, Vec3d right, Vec3d up) {
    public static final double HALF_WIDTH = 1.5;
    public static final double HALF_HEIGHT = 1;
    private static final double BEND = .14;

    public static TideShield at(Vec3d chest, float yaw, float pitch) {
        Vec3d front = Vec3d.fromPolar(pitch, yaw);
        Vec3d side = Vec3d.fromPolar(0, yaw + 90);
        return new TideShield(chest.add(front), front, side, side.crossProduct(front));
    }

    public Vec3d point(double x, double y) {
        return center.add(right.multiply(x)).add(up.multiply(y)).subtract(forward.multiply(BEND * x * x));
    }

    /** 返回从正面进入弧面的一次线段交点参数。负数表示未穿过实际盾面。 */
    public double crossing(Vec3d start, Vec3d step) {
        Vec3d local = start.subtract(center);
        double x = local.dotProduct(right), vx = step.dotProduct(right);
        double a = BEND * vx * vx;
        double b = step.dotProduct(forward) + 2 * BEND * x * vx;
        double c = local.dotProduct(forward) + BEND * x * x;
        if (c < 0 || b >= -1e-8) return -1;
        double det = b*b - 4*a*c;
        if (det < 0) return -1;
        double t = 2*c / (Math.sqrt(det) - b);
        if (t > 1 || Math.abs(x + vx*t) > HALF_WIDTH
                || Math.abs(local.dotProduct(up) + step.dotProduct(up)*t) > HALF_HEIGHT) return -1;
        return t;
    }
}
