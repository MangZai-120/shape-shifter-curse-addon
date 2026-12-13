package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.ArrayList;
import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.compat.FluorescentAxolotlPerks;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillAim;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

/** 施法与准星预览共用的有限光路。每段只携带到达该段之前的反弹次数。 */
public final class PrismPath {
    static final BalanceReader PEARL = new BalanceReader("abilities.prism_pearl");
    static final BalanceReader RICOCHET = new BalanceReader("abilities.ricochet_light");
    private static final double TOLERANCE = .75;
    private static final double EPS = .0001;

    public record Lens(Vec3d center, @Nullable Vec3d direction, boolean split) {}
    public record Segment(Vec3d start, Vec3d end, int reflections, boolean branch) {}
    public record Bend(Vec3d center, Vec3d end, @Nullable Vec3d straight) {
        public List<Segment> segments(Vec3d origin) {
            Segment before = new Segment(origin, center, 0, false);
            Segment after = new Segment(center, end, 0, false);
            return straight == null ? List.of(before, after)
                    : List.of(before, after, new Segment(center, straight, 0, true));
        }
    }

    private PrismPath() {}

    public static double range(PlayerEntity player, boolean pearl) {
        double base = pearl ? PEARL.d("range", 24) : RICOCHET.d("range", 32);
        return FluorescentAxolotlPerks.hasWaterMagicEfficiency(player) ? base * 1.25 : base;
    }

    /** 按住时的虚影和松键时服务端放珠都按当下视线取点。 */
    public static @Nullable Vec3d placement(PlayerEntity player) {
        HitResult hit = player.raycast(PEARL.d("placement_range", 8), 1, false);
        Vec3d pos = hit.getPos();
        if (hit.getType() == HitResult.Type.BLOCK) {
            if (pos.squaredDistanceTo(player.getEyePos()) < .25) return null;
            pos = pos.subtract(player.getRotationVector().multiply(.25));
        }
        if (!player.getWorld().getWorldBorder().contains(BlockPos.ofFloored(pos))
                || DomainManager.blocksAimBoundary(player.getWorld(), player.getEyePos(), pos)) return null;
        return pos;
    }

    public static Vec3d aim(PlayerEntity player) {
        HitResult hit = SkillAim.raycast(player, 32, e -> e != player && e.isAlive() && !e.isSpectator());
        return hit instanceof EntityHitResult target ? target.getEntity().getBoundingBox().getCenter() : hit.getPos();
    }

    public static boolean aligned(Vec3d origin, Vec3d unit, double length, Vec3d center) {
        Vec3d offset = center.subtract(origin);
        double along = offset.dotProduct(unit);
        return along > EPS && along <= length + EPS && offset.lengthSquared() <= length*length + EPS
                && offset.lengthSquared() - along*along <= TOLERANCE*TOLERANCE;
    }

    /** 激光保留原有穿墙能力。斜后方法阵锁点决定射线方向，余程从法阵到珠心的真实距离扣除。 */
    public static @Nullable Bend laser(@Nullable Lens lens, Vec3d from, Vec3d unit, double reach, double budget) {
        if (lens == null || lens.direction == null || !aligned(from, unit, Math.min(reach, budget), lens.center)) return null;
        double left = budget - from.distanceTo(lens.center);
        if (left <= EPS) return null;
        return new Bend(lens.center, lens.center.add(lens.direction.multiply(left)),
                lens.split ? lens.center.add(unit.multiply(left)) : null);
    }

    public static List<Segment> jump(PlayerEntity player, @Nullable Lens lens) {
        List<Segment> segments = new ArrayList<>(5);
        trace(player, segments, player.getEyePos(), player.getRotationVector().normalize(), range(player, false),
                FormUtils.isForm(player, FormIdentifiers.AXOLOTL_ALING) ? 2 : 1, 0, false, lens);
        return segments;
    }

    public static List<Segment> fire(PlayerEntity player, Vec3d from, Vec3d direction) {
        List<Segment> segments = new ArrayList<>(1);
        trace(player, segments, from, direction, range(player, true), 0, 0, false, null);
        return segments;
    }

    private static BlockHitResult wall(PlayerEntity player, Vec3d start, Vec3d end) {
        return player.getWorld().raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player));
    }

    private static void trace(PlayerEntity player, List<Segment> path, Vec3d from, Vec3d unit,
                              double left, int limit, int count, boolean branch, @Nullable Lens lens) {
        if (left <= EPS || unit.lengthSquared() < EPS) return;
        Vec3d end = from.add(unit.multiply(left));
        // 仅反弹后的碰撞查询略过已碰到的面，不延长实际光路。
        Vec3d probe = count == 0 ? from : from.add(unit.multiply(EPS));
        BlockHitResult hit = wall(player, probe, end);
        boolean blocked = hit.getType() == HitResult.Type.BLOCK;
        if (blocked) end = hit.getPos();
        double distance = from.distanceTo(end);
        if (lens != null && lens.direction != null && aligned(from, unit, distance, lens.center)
                && wall(player, probe, lens.center).getType() == HitResult.Type.MISS) {
            path.add(new Segment(from, lens.center, count, false));
            double rest = left - from.distanceTo(lens.center);
            trace(player, path, lens.center, lens.direction, rest, limit, count, false, null);
            if (lens.split) trace(player, path, lens.center, unit, rest, limit, count, true, null);
            return;
        }
        if (distance <= EPS) return;
        path.add(new Segment(from, end, count, branch));
        if (!blocked || count >= limit || hit.isInsideBlock()) return;
        Vec3d normal = Vec3d.of(hit.getSide().getVector());
        Vec3d reflected = unit.subtract(normal.multiply(2 * unit.dotProduct(normal)));
        trace(player, path, end, reflected, left - distance, limit, count + 1, branch, lens);
    }
}
