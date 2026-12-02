package net.jackcooper.shapeShifterCurseAddon.ability;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.io.InputStreamReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** World-space blade edges from the eight authored clips, with the lifetime of each strip of light. */
public final class BoughParryRibbon {
    public static final int SEGMENTS = 32;
    private static final float TRAIL = 1.75f;
    private static final float CUT = BoughParryStroke.CUT_END - BoughParryStroke.CUT_START;
    private static final Vec3d SOCKET = new Vec3d(0, .78, -.22);
    private static final Map<String, double[][]> CLIPS = loadClips();
    private final Vec3d[] tips = new Vec3d[SEGMENTS + 1], edges = new Vec3d[SEGMENTS + 1];
    private final double[] starts = new double[SEGMENTS + 1], ends = new double[SEGMENTS + 1];
    private final Box[] bounds = new Box[SEGMENTS];
    private final Box extent;

    private static Map<String, double[][]> loadClips() {
        // Baked at equal phase intervals from the V3 Blockbench blade tip and last joint, in blocks.
        String file = "/data/ssc_addon/bough_parry_blades.json";
        try (var reader = new InputStreamReader(Objects.requireNonNull(
                BoughParryRibbon.class.getResourceAsStream(file), file), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, TypeToken.getParameterized(
                    Map.class, String.class, double[][].class).getType());
        } catch (IOException e) {
            throw new UncheckedIOException(file, e);
        }
    }

    public BoughParryRibbon(BoughParryStroke stroke, Vec3d anchor, float yaw, Vec3d worldContact,
                            double contactTime, double announced, BoughParryRibbon previous) {
        double[][] clip = CLIPS.get(stroke.sector.name().toLowerCase(Locale.ROOT));
        double progress = previous == null ? 0 : previous.indexAt(announced);
        double at = Math.min(SEGMENTS, Math.max((stroke.contactPhase - BoughParryStroke.CUT_START) * SEGMENTS / CUT,
                progress == 0 ? 0 : progress + .25 * SEGMENTS / CUT));
        int left = Math.min((int) at, SEGMENTS - 1);
        Vec3d reference = read(clip[left], 0).lerp(read(clip[left + 1], 0), at - left);
        Vec3d source = reference.subtract(SOCKET), aim = anchor.subtract(SOCKET);
        Quaterniond turn = new Quaterniond();
        if (aim.lengthSquared() > 1e-12) turn.rotationTo(source.x, source.y, source.z, aim.x, aim.y, aim.z);
        double scale = aim.length() / source.length();
        double angle = Math.toRadians(yaw), sin = Math.sin(angle), cos = Math.cos(angle);
        double tickStep = CUT / (SEGMENTS * BoughParryStroke.PLAYBACK_RATE);
        double begin = Math.max(announced, contactTime - (at - progress) * tickStep);
        Box all = null;
        for (int i = 0; i <= SEGMENTS; i++) {
            Vec3d tip = read(clip[i], 0);
            Vec3d edge = read(clip[i], 3).subtract(tip).normalize().multiply(BoughParryStroke.EDGE_LENGTH);
            tips[i] = worldContact.add(rotate(tip.subtract(reference).multiply(scale), turn, sin, cos));
            edges[i] = tips[i].add(rotate(edge, turn, sin, cos));
            starts[i] = i < at ? MathHelper.lerp((i - progress) / (at - progress), begin, contactTime)
                    : contactTime + (i - at) * tickStep;
            ends[i] = starts[i] + TRAIL / BoughParryStroke.PLAYBACK_RATE;
            if (previous != null && previous.starts[i] <= announced) {
                starts[i] = previous.starts[i];
                ends[i] = previous.ends[i];
                tips[i] = previous.tips[i];
                edges[i] = previous.edges[i];
            } else if (progress > 0 && i < at) {
                double blend = (i - progress) / (at - progress);
                tips[i] = previous.tips[i].lerp(tips[i], blend);
                edges[i] = previous.edges[i].lerp(edges[i], blend);
            }
            if (i > 0) {
                bounds[i - 1] = new Box(tips[i - 1], edges[i - 1]).union(new Box(tips[i], edges[i]));
                all = all == null ? bounds[0] : all.union(bounds[i - 1]);
            }
        }
        extent = all;
    }

    private static Vec3d read(double[] row, int offset) {
        return new Vec3d(row[offset], row[offset + 1], row[offset + 2]);
    }

    private static Vec3d rotate(Vec3d point, Quaterniond turn, double sin, double cos) {
        Vector3d p = turn.transform(new Vector3d(point.x, point.y, point.z));
        return new Vec3d(-cos * p.x - sin * p.z, p.y, -sin * p.x + cos * p.z);
    }

    public Vec3d tip(int i) { return tips[i]; }
    public Vec3d edge(int i) { return edges[i]; }
    public double start(int i) { return starts[i]; }
    public double end(int i) { return ends[i]; }

    private double indexAt(double time) {
        int i = 0;
        while (i < SEGMENTS && starts[i + 1] <= time) i++;
        return i == SEGMENTS ? i : i + fraction(time, starts[i], starts[i + 1]);
    }

    public Vec3d tipAt(double time) {
        double index = indexAt(time);
        int i = Math.min((int) index, SEGMENTS - 1);
        return tips[i].lerp(tips[i + 1], index - i);
    }

    public static double fraction(double time, double a, double b) {
        return b <= a ? (time >= b ? 1 : 0) : MathHelper.clamp((time - a) / (b - a), 0, 1);
    }

    record Hit(double fraction, Vec3d point) {}

    Hit intersect(Box box, Vec3d velocity, double tick, RibbonTriangle triangle) {
        if (tick + 1 < starts[0] || tick >= ends[SEGMENTS]) return null;
        Box travel = box.stretch(velocity).expand(1e-7);
        if (!travel.intersects(extent)) return null;
        Hit best = null;
        for (int i = 0; i < SEGMENTS; i++) {
            if (starts[i] > tick + 1) break;
            if (ends[i + 1] <= tick || !travel.intersects(bounds[i])) continue;
            double a = starts[i] - tick, b = starts[i + 1] - tick;
            double lifetime = ends[i] - starts[i];
            best = triangle.intersect(tips[i], tips[i + 1], edges[i + 1], a, b, b, lifetime, box, velocity, best);
            best = triangle.intersect(tips[i], edges[i + 1], edges[i], a, b, a, lifetime, box, velocity, best);
        }
        return best;
    }
}
