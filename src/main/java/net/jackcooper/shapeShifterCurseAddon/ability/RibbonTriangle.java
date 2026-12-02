package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector2d;

/** Continuous contact between a translating projectile box and a triangle that lights up along its length. */
final class RibbonTriangle {
    private Vector2d[] polygon = buffer(), clipped = buffer();
    private int count;

    private static Vector2d[] buffer() {
        Vector2d[] points = new Vector2d[16]; // Three vertices plus at most one per clipping plane.
        for (int i = 0; i < points.length; i++) points[i] = new Vector2d();
        return points;
    }

    // Clip in barycentric coordinates against a linear inequality whose values at A, B, C are supplied.
    private void clip(double a, double b, double c) {
        if (count == 0 || a >= 0 && b >= 0 && c >= 0) return;
        int size = 0;
        Vector2d prev = polygon[count - 1];
        double du = b - a, dv = c - a;
        double last = a + prev.x * du + prev.y * dv;
        for (int i = 0; i < count; i++) {
            Vector2d next = polygon[i];
            double value = a + next.x * du + next.y * dv;
            if ((last < 0) != (value < 0)) prev.lerp(next, last / (last - value), clipped[size++]);
            if (value >= 0) clipped[size++].set(next);
            prev = next;
            last = value;
        }
        Vector2d[] swap = polygon;
        polygon = clipped;
        clipped = swap;
        count = size;
    }

    BoughParryRibbon.Hit intersect(Vec3d a, Vec3d b, Vec3d c, double litA, double litB, double litC,
                                   double lifetime, Box box, Vec3d velocity, BoughParryRibbon.Hit best) {
        // At first overlap, either the tick starts, the light appears, or an advancing box face touches it.
        for (int face = 0; face < 5; face++) {
            double ta = 0, tb = 0, tc = 0;
            switch (face) {
                case 1 -> { ta = litA; tb = litB; tc = litC; }
                case 2 -> {
                    if (velocity.x == 0) continue;
                    double x = velocity.x > 0 ? box.maxX : box.minX;
                    ta = (a.x - x) / velocity.x; tb = (b.x - x) / velocity.x; tc = (c.x - x) / velocity.x;
                }
                case 3 -> {
                    if (velocity.y == 0) continue;
                    double y = velocity.y > 0 ? box.maxY : box.minY;
                    ta = (a.y - y) / velocity.y; tb = (b.y - y) / velocity.y; tc = (c.y - y) / velocity.y;
                }
                case 4 -> {
                    if (velocity.z == 0) continue;
                    double z = velocity.z > 0 ? box.maxZ : box.minZ;
                    ta = (a.z - z) / velocity.z; tb = (b.z - z) / velocity.z; tc = (c.z - z) / velocity.z;
                }
            }
            double limit = best == null ? 1 : best.fraction();
            if (Math.max(ta, Math.max(tb, tc)) < 0 || Math.min(ta, Math.min(tb, tc)) > limit) continue;
            count = 3;
            polygon[0].set(0, 0); polygon[1].set(1, 0); polygon[2].set(0, 1);
            clip(ta, tb, tc);
            clip(limit - ta, limit - tb, limit - tc);
            clip(ta - litA, tb - litB, tc - litC);
            clip(litA + lifetime - ta, litB + lifetime - tb, litC + lifetime - tc);
            if (count == 0) continue;
            Vec3d p = a.subtract(velocity.multiply(ta)), q = b.subtract(velocity.multiply(tb)), r = c.subtract(velocity.multiply(tc));
            // Rounding a point back onto the same moving face may leave it a few ulps outside.
            double eps = 1e-8;
            clip(p.x - box.minX + eps, q.x - box.minX + eps, r.x - box.minX + eps);
            clip(box.maxX - p.x + eps, box.maxX - q.x + eps, box.maxX - r.x + eps);
            clip(p.y - box.minY + eps, q.y - box.minY + eps, r.y - box.minY + eps);
            clip(box.maxY - p.y + eps, box.maxY - q.y + eps, box.maxY - r.y + eps);
            clip(p.z - box.minZ + eps, q.z - box.minZ + eps, r.z - box.minZ + eps);
            clip(box.maxZ - p.z + eps, box.maxZ - q.z + eps, box.maxZ - r.z + eps);
            for (int i = 0; i < count; i++) {
                double u = polygon[i].x, v = polygon[i].y, t = ta + (tb - ta) * u + (tc - ta) * v;
                if (best == null || t < best.fraction()) {
                    best = new BoughParryRibbon.Hit(Math.max(0, t), a.add(b.subtract(a).multiply(u)).add(c.subtract(a).multiply(v)));
                }
            }
        }
        return best;
    }
}
