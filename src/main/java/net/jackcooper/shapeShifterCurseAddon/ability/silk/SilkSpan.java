package net.jackcooper.shapeShifterCurseAddon.ability.silk;

import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Placement, targeting and intersections share the same baseline on both sides. */
public record SilkSpan(Vec3d start, Vec3d end, boolean hanging) {
    public static final double HEIGHT = 3;
    private static final double OFFSET = .016;

    public record Pin(BlockPos block, Block material, Direction face, Vec3d point) {
        public boolean intact(World world) {
            if (!world.isChunkLoaded(block)) return false;
            var state = world.getBlockState(block);
            return state.isOf(material) && !state.getCollisionShape(world, block).isEmpty();
        }
    }

    public record Placement(Pin first, @Nullable Pin last, SilkSpan span) {
        public boolean supported(World world) {
            return first.intact(world) && (last == null || last.intact(world));
        }
    }

    public static BlockHitResult ray(Entity caster, Vec3d a, Vec3d b) {
        return caster.getWorld().raycast(new RaycastContext(a, b, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, caster));
    }

    private static Pin pin(World world, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getSide();
        return new Pin(pos, world.getBlockState(pos).getBlock(), face,
                hit.getPos().add(Vec3d.of(face.getVector()).multiply(OFFSET)));
    }

    @Nullable
    public static Pin aim(PlayerEntity player, Vec3d look) {
        Vec3d eye = player.getEyePos();
        var hit = ray(player, eye, eye.add(look.multiply(MoonSilk.REACH)));
        World world = player.getWorld();
        if (hit.getType() != HitResult.Type.BLOCK || hit.isInsideBlock()
                || !world.getWorldBorder().contains(hit.getBlockPos())
                || DomainManager.blocksAimBoundary(world, eye, hit.getPos())) return null;
        return pin(world, hit);
    }

    @Nullable
    public static Placement wall(PlayerEntity player, Pin origin) {
        if (!origin.face.getAxis().isHorizontal()) return null;
        Vec3d far = origin.point.add(Vec3d.of(origin.face.getVector()).multiply(10));
        var hit = ray(player, origin.point, far);
        Pin opposite = hit.getType() == HitResult.Type.BLOCK ? pin(player.getWorld(), hit) : null;
        Vec3d end = opposite == null ? far : opposite.point;
        if (origin.point.squaredDistanceTo(end) < .93 || !player.getWorld().getWorldBorder().contains(BlockPos.ofFloored(end))
                || DomainManager.blocksAimBoundary(player.getWorld(), origin.point, end)) return null;
        return new Placement(origin, opposite, new SilkSpan(origin.point, end, true));
    }

    @Nullable
    public static Placement between(PlayerEntity player, MoonSilk type, Pin a, Pin b) {
        Vec3d d = b.point.subtract(a.point);
        if (type == MoonSilk.SNARE) {
            if (d.lengthSquared() < 4 || d.lengthSquared() > 256) return null;
        } else if (a.face != Direction.UP || b.face != Direction.UP
                || d.horizontalLengthSquared() < 1 || d.lengthSquared() > 100) return null;
        var span = new SilkSpan(a.point, b.point, false);
        if (!a.intact(player.getWorld()) || !span.clear(player)
                || DomainManager.blocksAimBoundary(player.getWorld(), a.point, b.point)) return null;
        return new Placement(a, b, span);
    }

    public boolean clear(Entity owner) {
        return ray(owner, start, end).getType() == HitResult.Type.MISS;
    }

    public double rise() { return hanging ? -HEIGHT : HEIGHT; }

    public Box bounds(boolean open) {
        Box box = new Box(start, end);
        return (open ? box.stretch(0, rise(), 0) : box).expand(.08);
    }

    // Extrude the target in the opposite direction. This also handles sloped curtains.
    public boolean touches(Box box, boolean open) {
        Box target = (open ? box.stretch(0, -rise(), 0) : box).expand(.046);
        return target.contains(start) || target.contains(end) || target.raycast(start, end).isPresent();
    }

    /** A strand under the crosshair wins over a raised sheet between the caster and that strand. */
    public double aimDistance(Vec3d eye, Vec3d look, boolean open) {
        look = look.normalize();
        Vec3d d = end.subtract(start);
        Vec3d off = start.subtract(eye);
        double dd = d.lengthSquared(), dl = d.dotProduct(look);
        double along = off.dotProduct(look);
        double projected = dd - dl * dl;
        double t = projected < 1.0e-8 ? 0 : MathHelper.clamp((along * dl - off.dotProduct(d)) / projected, 0, 1);
        double best = miss(off.add(d.multiply(t)), look);
        best = Math.min(best, Math.min(miss(off, look), miss(end.subtract(eye), look)));
        if (best <= 1) return best;
        if (open) {
            // Only use the face as a fallback. Otherwise a front curtain steals taps on the next anchor.
            double det = d.x * look.z - d.z * look.x;
            if (Math.abs(det) > 1.0e-7) {
                double u = MathHelper.clamp((off.z * look.x - off.x * look.z) / det, 0, 1);
                Vec3d side = off.add(d.multiply(u));
                double forward = (side.x * look.x + side.z * look.z) / look.horizontalLengthSquared();
                double dy = MathHelper.clamp(forward * look.y - side.y, Math.min(0, rise()), Math.max(0, rise()));
                double face = miss(side.add(0, dy, 0), look);
                if (face <= 1) return 2 + face;
            }
        }
        return Double.POSITIVE_INFINITY;
    }

    private static double miss(Vec3d offset, Vec3d look) {
        double t = offset.dotProduct(look);
        if (t < 0 || offset.lengthSquared() > MoonSilk.TRIGGER_RANGE * MoonSilk.TRIGGER_RANGE) return Double.POSITIVE_INFINITY;
        return Math.max(0, offset.lengthSquared() - t*t);
    }
}
