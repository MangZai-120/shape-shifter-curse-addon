package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** An exact polyline shared by projection, server confirmation and underground travel. */
public record BrainFruitPath(List<Step> steps, double length) {
    public record Step(Vec3d pos, boolean throughWall) {}
    public record Selection(Vec3d landing, BrainFruitPath path, String failure) {}
    private static final double EPS = 1e-6;
    private static final double WALL = Double.POSITIVE_INFINITY;
    private static final double GAP = Double.NEGATIVE_INFINITY;

    public Vec3d end() { return steps.get(steps.size() - 1).pos(); }

    public static Selection select(BrainFruitEntity fruit, Vec3d hit) {
        if (hit == null) return new Selection(null, null, "camera_search");
        double distance = fruit.getPos().distanceTo(hit);
        if (!(distance >= .5 && distance <= BrainFruitProjection.RANGE))
            return new Selection(hit, null, "out_of_range");
        Terrain terrain = new Terrain(fruit);
        Vec3d landing = terrain.landing(hit);
        if (landing == null) return new Selection(hit, null, "no_space");
        if (fruit.getPos().distanceTo(landing) < .5 || fruit.getPos().distanceTo(landing) > BrainFruitProjection.RANGE)
            return new Selection(landing, null, "out_of_range");
        BrainFruitPath route = terrain.find(fruit.getPos(), landing, BrainFruitProjection.RANGE);
        return new Selection(landing, route, route == null ? "no_route" : null);
    }

    static BrainFruitPath replan(BrainFruitEntity fruit, Vec3d end, double remaining) {
        if (!(fruit.getPos().distanceTo(end) <= remaining + EPS)) return null;
        Terrain terrain = new Terrain(fruit);
        return terrain.canLand(end) ? terrain.find(fruit.getPos(), end, remaining) : null;
    }

    /** X/Z are continuous. A step up or down contributes its full height to the travel budget. */
    private static double estimate(Vec3d from, Vec3d to) {
        return Math.hypot(to.x - from.x, to.z - from.z) + Math.abs(to.y - from.y);
    }

    private record Node(Vec3d pos, Node previous, double cost, double score) {}

    static final class Terrain {
        private final BrainFruitEntity fruit;
        private final World world;
        private final ShapeContext context;
        private final BlockPos.Mutable block = new BlockPos.Mutable();

        Terrain(BrainFruitEntity fruit) {
            this.fruit = fruit;
            world = fruit.getWorld();
            context = ShapeContext.of(fruit);
        }

        boolean canLand(Vec3d point) {
            return Math.abs(ground(point.x, point.z, point.y) - point.y) < EPS && fruit.canRootAt(point);
        }

        private Vec3d landing(Vec3d hit) {
            if (canLand(hit)) return hit;
            // The closest free center is on an expanded collision-box edge or a pair of such edges.
            var body = fruit.getDimensions(fruit.getPose()).getBoxAt(hit).contract(.015);
            double radius = body.getXLength() / 2 + EPS;
            var xs = new DoubleArrayList();
            var zs = new DoubleArrayList();
            xs.add(hit.x);
            zs.add(hit.z);
            for (var shape : world.getBlockCollisions(fruit, body.expand(1, 0, 1))) {
                for (Box box : shape.getBoundingBoxes()) {
                    addEdge(xs, box.minX - radius, hit.x);
                    addEdge(xs, box.maxX + radius, hit.x);
                    addEdge(zs, box.minZ - radius, hit.z);
                    addEdge(zs, box.maxZ + radius, hit.z);
                }
            }
            double best = 1 + EPS;
            Vec3d chosen = null;
            for (int i = 0; i < xs.size(); i++) {
                for (int j = 0; j < zs.size(); j++) {
                    Vec3d at = new Vec3d(xs.getDouble(i), hit.y, zs.getDouble(j));
                    double d = hit.squaredDistanceTo(at);
                    if (d < best && canLand(at)) {
                        best = d;
                        chosen = at;
                    }
                }
            }
            return chosen;
        }

        private static void addEdge(DoubleArrayList edges, double value, double center) {
            if (Math.abs(value - center) <= 1 && !edges.contains(value)) edges.add(value);
        }

        private double top(int x, int y, int z, double localX, double localZ) {
            block.set(x, y, z);
            var state = world.getBlockState(block);
            if (state.isAir()) return GAP;
            var shape = state.getCollisionShape(world, block, context);
            // VoxelShape cycles Y -> Z -> X for the two coordinates perpendicular to Y.
            return y + shape.getEndingCoord(Direction.Axis.Y, localZ, localX);
        }

        private boolean loaded(int x, int z) {
            return world.isChunkLoaded(x >> 4, z >> 4) && world.getWorldBorder().contains(x + .5, z + .5);
        }

        boolean supported(double x, double z, double y) {
            int bx = MathHelper.floor(x), bz = MathHelper.floor(z);
            return loaded(bx, bz) && top(bx, MathHelper.floor(y - EPS), bz, x - bx, z - bz) >= y - EPS;
        }

        double ground(double x, double z, double previous) {
            int bx = MathHelper.floor(x), bz = MathHelper.floor(z);
            if (!loaded(bx, bz)) return GAP;
            int base = MathHelper.floor(previous + EPS);
            double surface = GAP;
            for (int y = base; y >= MathHelper.floor(previous - 2 - EPS); y--) {
                surface = top(bx, y, bz, x - bx, z - bz);
                if (surface != GAP) break;
            }
            if (surface < previous - 2 - EPS) return GAP;
            // Measure the connected surface and leave headroom for the stem.
            for (int y = base + 1; y < surface + 1 - EPS; y++) {
                double above = top(bx, y, bz, x - bx, z - bz);
                if (above == GAP) break;
                if (above > previous + 2 + EPS) return WALL;
                surface = Math.max(surface, above);
            }
            return surface > previous + 2 + EPS ? WALL : surface;
        }

        private BrainFruitPath find(Vec3d from, Vec3d to, double budget) {
            if (estimate(from, to) > budget + EPS) return null;
            var straight = trace(from, to);
            // A grazing ray may leave through the end of the wall. Try a short turn across
            // the narrow axis before spending the extra distance on a climb.
            if (straight != null && Math.abs(from.y - to.y) < EPS && Math.abs(from.x - to.x) > EPS
                    && Math.abs(from.z - to.z) > EPS && straight.length > estimate(from, to) + EPS) {
                var crossing = turnAcross(straight, from, to, budget);
                if (crossing != null) return crossing;
            }
            return straight != null && straight.length <= budget + EPS ? straight : detour(from, to, budget);
        }

        private BrainFruitPath turnAcross(BrainFruitPath route, Vec3d from, Vec3d to, double budget) {
            for (int i = 1; i < route.steps.size(); i++) {
                Vec3d edge = route.steps.get(i - 1).pos;
                if (route.steps.get(i).pos.y <= edge.y + EPS || Math.abs(edge.y - from.y) > EPS) continue;
                boolean x = Math.abs(edge.x - Math.rint(edge.x)) < EPS;
                double dx = x ? Math.signum(to.x - from.x) : 0;
                double dz = x ? 0 : Math.signum(to.z - from.z);
                double beyond = (to.x - edge.x) * dx + (to.z - edge.z) * dz;
                for (int width = 1; width <= 2 && width + .25 <= beyond; width++) {
                    Vec3d exit = edge.add(dx * (width + .25), 0, dz * (width + .25));
                    if (Math.abs(ground(exit.x, exit.z, edge.y) - edge.y) > EPS) continue;
                    Vec3d entry = edge.add(-dx * .25, 0, -dz * .25);
                    var across = trace(entry, exit);
                    if (across == null || across.steps.stream().noneMatch(Step::throughWall)) continue;
                    var approach = trace(from, entry);
                    var departure = trace(exit, to);
                    if (approach == null || departure == null || approach.length + across.length + departure.length > budget + EPS)
                        continue;
                    var steps = new ArrayList<>(approach.steps);
                    steps.addAll(across.steps.subList(1, across.steps.size()));
                    steps.addAll(departure.steps.subList(1, departure.steps.size()));
                    return path(steps);
                }
            }
            return null;
        }

        // Break at grid boundaries, including slab and stair subdivisions. A short oblique crossing
        // may span more than two blocks of travel while still crossing a two-block wall.
        private BrainFruitPath trace(Vec3d from, Vec3d to) {
            double dx = to.x - from.x, dz = to.z - from.z;
            double tx = boundary(from.x, dx), tz = boundary(from.z, dz);
            double y = from.y;
            var steps = new ArrayList<Step>();
            steps.add(new Step(from, false));
            for (double t = 0; t < 1 - EPS;) {
                double end = Math.min(1, Math.min(tx, tz));
                double mid = (t + end) * .5;
                double x = from.x + dx * mid, z = from.z + dz * mid;
                double h = ground(x, z, y);
                if (h == GAP) return null;
                if (Math.abs(h - y) > EPS) {
                    Vec3d edge = new Vec3d(from.x + dx*t, y, from.z + dz*t);
                    // Prefer a supported passage even when the top is low enough to climb.
                    double exit = h > y ? tunnelExit(edge, dx, dz, t, tx, tz) : t;
                    if (exit > t) {
                        append(steps, edge, false);
                        append(steps, new Vec3d(from.x + dx*exit, y, from.z + dz*exit), true);
                        end = exit;
                    } else {
                        if (h == WALL) return null;
                        append(steps, edge, false);
                        y = h;
                        append(steps, new Vec3d(edge.x, y, edge.z), false);
                    }
                }
                while (tx <= end + EPS) tx += .25 / Math.abs(dx);
                while (tz <= end + EPS) tz += .25 / Math.abs(dz);
                t = end;
            }
            if (Math.abs(y - to.y) > EPS) return null;
            append(steps, to, false);
            return path(steps);
        }

        // Probe the same subdivisions as trace without committing to a climb. A summit target
        // has no exit before the end of the ray, so it still gets the ordinary vertical step.
        private double tunnelExit(Vec3d entry, double dx, double dz, double start, double tx, double tz) {
            for (double t = start; t < 1 - EPS;) {
                double end = Math.min(1, Math.min(tx, tz));
                double mid = (t + end) * .5 - start;
                double x = entry.x + dx * mid, z = entry.z + dz * mid;
                if (t > start) {
                    double h = ground(x, z, entry.y);
                    if (h == GAP) return start;
                    if (h <= entry.y + EPS) {
                        Vec3d exit = entry.add(dx * (t - start), 0, dz * (t - start));
                        return thin(entry, exit) ? t : start;
                    }
                }
                if (!supported(x, z, entry.y) || (dx*dx + dz*dz) * (end-start) * (end-start) > 8 + EPS)
                    return start;
                if (tx <= end + EPS) tx += .25 / Math.abs(dx);
                if (tz <= end + EPS) tz += .25 / Math.abs(dz);
                t = end;
            }
            return start;
        }

        private static double boundary(double start, double delta) {
            if (delta == 0) return Double.POSITIVE_INFINITY;
            double next = delta > 0 ? Math.floor(start * 4 + EPS) + 1 : Math.ceil(start * 4 - EPS) - 1;
            return (next * .25 - start) / delta;
        }

        private boolean thin(Vec3d a, Vec3d b) {
            // Test the two opposite faces. Grazing the corner of a thick wall is not a tunnel.
            double x = (a.x + b.x) * .5, z = (a.z + b.z) * .5;
            return crosses(a.x, b.x) && ground(Math.min(a.x,b.x) - EPS, z, a.y) <= a.y + EPS
                    && ground(Math.max(a.x,b.x) + EPS, z, a.y) <= a.y + EPS
                    || crosses(a.z, b.z) && ground(x, Math.min(a.z,b.z) - EPS, a.y) <= a.y + EPS
                    && ground(x, Math.max(a.z,b.z) + EPS, a.y) <= a.y + EPS;
        }

        private static boolean crosses(double a, double b) {
            double width = Math.abs(a - b);
            return width > EPS && width <= 2 + EPS && Math.abs(a - Math.rint(a)) < EPS && Math.abs(b - Math.rint(b)) < EPS;
        }

        private static void append(List<Step> steps, Vec3d pos, boolean tunnel) {
            if (steps.get(steps.size() - 1).pos.squaredDistanceTo(pos) > EPS * EPS)
                steps.add(new Step(pos, tunnel));
        }

        private static BrainFruitPath path(List<Step> steps) {
            double length = 0;
            for (int i = 1; i < steps.size(); i++) length += steps.get(i - 1).pos.distanceTo(steps.get(i).pos);
            return new BrainFruitPath(List.copyOf(steps), length);
        }

        // A* over supported column centers. Only a completed route, retraced at the exact
        // hit coordinates, can be used. The vanilla mob navigator also accepts partial paths.
        private BrainFruitPath detour(Vec3d from, Vec3d to, double budget) {
            var open = new PriorityQueue<Node>(Comparator.comparingDouble(Node::score));
            Map<Vec3d, Node> best = new HashMap<>();
            var heights = new Long2DoubleOpenHashMap();
            heights.defaultReturnValue(Double.NaN);
            var start = new Node(from, null, 0, estimate(from, to));
            open.add(start);
            best.put(from, start);
            // Smoothing removes the center offsets and excess length of octile grid walks.
            double searchLimit = budget * 1.09 + 2;
            while (!open.isEmpty()) {
                Node node = open.remove();
                Vec3d p = node.pos;
                if (best.get(p) != node) continue;
                if (p.squaredDistanceTo(to) <= 4 && trace(p, to) != null) {
                    var result = smooth(node, to);
                    if (result != null && result.length <= budget + EPS) return result;
                }
                int x = MathHelper.floor(p.x), z = MathHelper.floor(p.z);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0) continue;
                        boolean diagonal = dx != 0 && dz != 0;
                        if (diagonal && (!Double.isFinite(height(heights, x + dx, z, p.y))
                                || !Double.isFinite(height(heights, x, z + dz, p.y)))) continue;
                        for (int n = 1; n <= 3; n++) {
                            int nx = x + dx * n, nz = z + dz * n;
                            double y = height(heights, nx, nz, p.y);
                            // For a low wall keep both the climb and the level exit in the search.
                            boolean probeBeyond = !diagonal && y > p.y + EPS && supported(nx + .5, nz + .5, p.y);
                            if (probeBeyond && (y == WALL || n > 1)) continue;
                            if (!Double.isFinite(y)) break;
                            Vec3d next = new Vec3d(nx + .5, y, nz + .5);
                            // No amount of corner smoothing can recover an over-budget climb or descent.
                            if (estimate(from, next) + estimate(next, to) > budget + EPS) {
                                if (probeBeyond) continue;
                                break;
                            }
                            double cost = node.cost + estimate(p, next);
                            double score = cost + estimate(next, to);
                            Node prior = best.get(next);
                            if (score <= searchLimit && (prior == null || cost < prior.cost - EPS)) {
                                Node candidate = new Node(next, node, cost, score);
                                best.put(next, candidate);
                                open.add(candidate);
                            }
                            if (!probeBeyond) break;
                        }
                    }
                }
            }
            return null;
        }

        private double height(Long2DoubleOpenHashMap cache, int x, int z, double y) {
            long key = BlockPos.asLong(x, MathHelper.floor(y * 16), z);
            double h = cache.get(key);
            if (Double.isNaN(h)) {
                h = ground(x + .5, z + .5, y);
                cache.put(key, h);
            }
            return h;
        }

        private BrainFruitPath smooth(Node last, Vec3d to) {
            var corners = new ArrayList<Vec3d>();
            corners.add(to);
            for (Node node = last; node != null; node = node.previous) {
                Vec3d next = corners.get(corners.size() - 1);
                if (node.pos.equals(next)) continue;
                if (node.previous != null) {
                    Vec3d prev = node.previous.pos;
                    if (prev.y == node.pos.y && next.y == node.pos.y
                            && prev.distanceTo(node.pos) + node.pos.distanceTo(next) <= prev.distanceTo(next) + EPS)
                        continue;
                }
                corners.add(node.pos);
            }
            Collections.reverse(corners);
            var route = new ArrayList<Step>();
            route.add(new Step(corners.get(0), false));
            for (int i = 0; i < corners.size() - 1;) {
                int next = i + 1;
                BrainFruitPath link = trace(corners.get(i), corners.get(next));
                if (link == null) return null;
                double walked = 0, elevation = 0;
                for (int j = i + 1; j < corners.size(); j++) {
                    walked += estimate(corners.get(j - 1), corners.get(j));
                    elevation += Math.abs(corners.get(j - 1).y - corners.get(j).y);
                    if (j == i + 1) continue;
                    var shortcut = trace(corners.get(i), corners.get(j));
                    // Do not smooth an already level passage back into a climb over the wall.
                    if (shortcut != null && shortcut.length <= walked + EPS
                            && (elevation > EPS || shortcut.length <= corners.get(i).distanceTo(corners.get(j)) + EPS)) {
                        link = shortcut;
                        next = j;
                    }
                }
                route.addAll(link.steps.subList(1, link.steps.size()));
                i = next;
            }
            return path(route);
        }
    }
}
