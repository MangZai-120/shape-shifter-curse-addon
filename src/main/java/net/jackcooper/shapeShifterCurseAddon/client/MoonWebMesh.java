package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** X follows the anchor line, Y grows away from it and Z is the bow of the silk in blocks. */
final class MoonWebMesh {
    record Strand(Vec3d from, Vec3d to, double radius, int opacity, boolean support) {}

    // A moving preview and the deployed web both sample this bounded set. No new random knots per frame.
    private static final MoonWebMesh[][] WEAVES = new MoonWebMesh[3][8];
    final Strand[] strands;

    static MoonWebMesh forSpan(Vec3d anchor, double width) {
        int size = width < 2.4 ? 0 : width < 5.5 ? 1 : 2;
        int seed = BlockPos.ofFloored(anchor).hashCode() & 7;
        MoonWebMesh web = WEAVES[size][seed];
        if (web == null) WEAVES[size][seed] = web = new MoonWebMesh(size, seed);
        return web;
    }

    private MoonWebMesh(int size, int seed) {
        var random = new SplittableRandom(0x5350494eL + seed);
        var silk = new ArrayList<Strand>();
        double width = switch (size) { case 0 -> 1.6; case 1 -> 3.8; default -> 8.0; };
        var hub = new Vec3d(.5 + random.nextDouble(.065, .145) * (random.nextBoolean() ? 1 : -1),
                random.nextDouble(.38, .59), random.nextDouble(.065, .12));

        // The baseline is taut. The remaining three sides hang between uneven attachment points.
        int across = 2 + size;
        Vec3d[] rim = perimeter(random, across, width, hub);
        int rings = size == 0 ? 2 : 3;
        Vec3d[][] knots = new Vec3d[rim.length][rings + 1];
        for (int i = 0; i < rim.length; i++) {
            Vec3d tip = rim[i];
            double reach = distance(hub, tip, width);
            // Keep the centre nearly round on wide spans by stretching the outer courses more.
            double stretch = Math.sqrt(reach / Math.min(width * .5, 1.5));
            Vec3d core = hub.lerp(tip, (size == 0 ? .075 : .116) / reach);
            Vec3d joint = hub.lerp(tip, .70).add(random.nextDouble(-.085, .085) / width,
                    random.nextDouble(-.03, .03), random.nextDouble(-.085, .085));
            double radius = random.nextDouble(.016, .022);
            int alpha = random.nextInt(215, 248);
            silk.add(new Strand(core, joint, radius, alpha, true));
            silk.add(new Strand(joint, tip, radius, alpha, true));
            knots[i][0] = core;
            double offset = random.nextDouble(-.12, .12);
            for (int ring = 1; ring <= rings; ring++) {
                double t = (ring + offset + random.nextDouble(-.12, .12)) / (rings + .92);
                double f = t / (t + (1 - t) * stretch);
                knots[i][ring] = f < .70 ? hub.lerp(joint, f / .70) : joint.lerp(tip, (f - .70) / .30);
            }
        }

        for (int i = 0; i < rim.length; i++) {
            int next = (i + 1) % rim.length;
            silk.add(new Strand(knots[i][0], knots[next][0], .014, 219, true));
            for (int ring = 1; ring <= rings; ring++) {
                if (ring == rings && i == (seed + 2) % rim.length) continue;
                lace(silk, random, width, hub, knots[i][ring], knots[next][ring], false);
            }
            if (i >= across) lace(silk, random, width, hub, rim[i], rim[next], true);
        }
        // Two small, blocky highlights at silk junctions, in the same grey-white palette as the web.
        star(silk, knots[seed % rim.length][rings], width);
        star(silk, knots[(seed + rim.length / 2) % rim.length][rings - 1], width);
        strands = silk.toArray(Strand[]::new);
    }

    private static void star(List<Strand> silk, Vec3d point, double width) {
        double dx = .077 / width;
        silk.add(new Strand(point.add(-dx, 0, 0), point.add(dx, 0, 0), .018, 254, false));
        silk.add(new Strand(point.add(0, -.033, 0), point.add(0, .033, 0), .020, 254, false));
    }

    private static Vec3d[] perimeter(SplittableRandom random, int across, double width, Vec3d hub) {
        int up = 2;
        Vec3d[] rim = new Vec3d[(across + up) * 2];
        int index = 0;
        for (int side = 0; side < 4; side++) {
            int count = (side & 1) == 0 ? across : up;
            for (int i = 0; i < count; i++) {
                double u = i == 0 ? 0 : (i + random.nextDouble(-.26, .26)) / count;
                double inset = i == 0 ? 0 : Math.min(.13, .52 / width) * random.nextDouble(.35, 1.15);
                if ((side & 1) == 0) {
                    double x = side == 0 ? u : 1 - u;
                    double y = side == 0 ? 0 : i == 0 ? 1 : 1 - random.nextDouble(.008, .15);
                    if (i > 0) {
                        // Space the central spokes by angle, while leaving a few long lines to the corners.
                        double h = 3 * Math.abs(hub.y - y);
                        double left = Math.atan2(-hub.x * width, h);
                        double right = Math.atan2((1 - hub.x) * width, h);
                        double radial = hub.x + Math.tan(left + x * (right - left)) * h / width;
                        x += (radial - x) * .59;
                    }
                    rim[index++] = new Vec3d(x, y, 0);
                } else {
                    rim[index++] = side == 1 ? new Vec3d(1 - inset, u, 0) : new Vec3d(inset, 1 - u, 0);
                }
            }
        }
        return rim;
    }

    private static double distance(Vec3d a, Vec3d b, double width) {
        return Math.hypot((a.x - b.x) * width, (a.y - b.y) * 3);
    }

    private static void lace(List<Strand> silk, SplittableRandom random, double width,
                             Vec3d hub, Vec3d a, Vec3d b, boolean outer) {
        double length = distance(a, b, width);
        Vec3d middle = a.lerp(b, random.nextDouble(.38, .62));
        double sag = Math.min(outer ? .32 : .24, length * random.nextDouble(.115, .205));
        Vec3d control = middle.lerp(hub, Math.min(.42, 2 * sag / distance(middle, hub, width)))
                .add(0, 0, random.nextDouble(-.05, .05));
        double radius = outer ? .017 : random.nextDouble(.012, .016);
        int opacity = outer ? 210 : random.nextInt(183, 227);
        int steps = length < .54 ? 2 : length < 1.25 ? 3 : 4;
        Vec3d prev = a;
        for (int i = 1; i <= steps; i++) {
            double t = (double)i / steps;
            Vec3d point = i == steps ? b : a.lerp(control, t).lerp(control.lerp(b, t), t);
            silk.add(new Strand(prev, point, radius, opacity, outer));
            prev = point;
        }
    }
}