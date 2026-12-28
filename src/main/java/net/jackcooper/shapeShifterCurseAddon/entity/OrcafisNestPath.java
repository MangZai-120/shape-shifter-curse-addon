package net.jackcooper.shapeShifterCurseAddon.entity;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ai.pathing.LandPathNodeMaker;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.chunk.ChunkCache;
import org.jetbrains.annotations.Nullable;

/** Shore routes use the same broad footprint and two-block climb as the adult's walking movement. */
final class OrcafisNestPath extends LandPathNodeMaker {
    private static final int RANGE = OrcafisNest.RANGE + 6;
    private final BlockPos home;
    private final int offset;
    private final double radius;
    private final Long2DoubleOpenHashMap heights = new Long2DoubleOpenHashMap(128);

    private OrcafisNestPath(OrcafisEntity mother) {
        home = mother.nest().home();
        // Path.getNodePosition adds half the rounded-up width to the node's lower corner.
        offset = MathHelper.floor(mother.getWidth() * .5);
        radius = mother.getWidth() * .5 - .0001;
        heights.defaultReturnValue(Double.NaN);
    }

    record Route(Path path, Vec3d end) {}

    static @Nullable Route find(OrcafisEntity mother, Vec3d goal, boolean returning) {
        OrcafisNestPath nodes = new OrcafisNestPath(mother);
        BlockPos home = nodes.home;
        ChunkCache chunks = new ChunkCache(mother.getWorld(), home.add(-RANGE, -RANGE, -RANGE),
                home.add(RANGE, RANGE, RANGE));
        Map<BlockPos, Vec3d> targets = returning ? Map.of(home.add(-nodes.offset, 0, -nodes.offset), goal)
                : nodes.pickupPositions(mother, chunks, goal);
        if (targets.isEmpty()) return null;
        Path route = new PathNodeNavigator(nodes, 384).findPathToAny(chunks, mother,
                targets.keySet(), RANGE * 2, 0, 1);
        if (route == null || !route.reachesTarget()) return null;
        return new Route(route, targets.get(route.getTarget()));
    }

    // A small egg can roll against a sand step where a 2.4-wide adult cannot stand.
    // Search for places from which her jaws can reach it, including the lower side of the bank.
    private Map<BlockPos, Vec3d> pickupPositions(OrcafisEntity mother, ChunkCache chunks, Vec3d egg) {
        Map<BlockPos, Vec3d> targets = new LinkedHashMap<>();
        OrcafisEggRetrieval retrieval = mother.nest().retrieval();
        for (int i = 0; i < 24; i++) {
            Vec3d outward = Vec3d.fromPolar(0, i * 15);
            if (!retrieval.canLiftToward(outward)) continue;
            for (int rise = 0; rise <= 1; rise++) {
                Vec3d at = egg.add(outward.multiply(retrieval.pickupReach(rise))).subtract(0, rise, 0);
                Box body = mother.getDimensions(mother.getPose()).getBoxAt(at);
                if (chunks.getBlockCollisions(mother, body).iterator().hasNext()
                        || !chunks.getBlockCollisions(mother, body.offset(0, -.08, 0)).iterator().hasNext()) continue;
                targets.putIfAbsent(BlockPos.ofFloored(at).add(-offset, 0, -offset), at);
            }
        }
        return targets;
    }

    @Override public PathNode getStart() {
        // An adult has no gravity. The centre column alone can be air above a lower deck.
        return getNode(entity.getBlockX() - offset, MathHelper.ceil(entity.getY() - .001), entity.getBlockZ() - offset);
    }

    @Override public int getSuccessors(PathNode[] nodes, PathNode from) {
        int count = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                int x = from.x + dx, z = from.z + dz;
                if (Math.abs(x + offset - home.getX()) >= RANGE - 2
                        || Math.abs(z + offset - home.getZ()) >= RANGE - 2) continue;
                PathNode next = step(from, x, z);
                if (next != null) nodes[count++] = next;
            }
        }
        return count;
    }

    private double floor(int x, int y, int z) {
        // The same column may be a lower deck or a roof depending on the approach height.
        // This cache belongs to a single search. A later route sees all terrain changes.
        long key = BlockPos.asLong(x, y, z);
        double top = heights.get(key);
        if (!Double.isNaN(top)) return top;
        double cx = x + offset + .5, cz = z + offset + .5;
        Box footprint = new Box(cx - radius, y - 3.001, cz - radius, cx + radius, y + 2.001, cz + radius);
        top = Double.NEGATIVE_INFINITY;
        for (VoxelShape shape : cachedWorld.getBlockCollisions(entity, footprint)) {
            top = Math.max(top, shape.getMax(Direction.Axis.Y));
            if (top > y + 2.001) break;
        }
        heights.put(key, top);
        return top;
    }

    private @Nullable PathNode step(PathNode from, int x, int z) {
        double top = floor(x, from.y, z);
        if (top < from.y - 3 || top > from.y + 2.001) return null;
        int y = MathHelper.ceil(top - .001);
        PathNode node = getNode(x, y, z);
        if (node.visited) return null;
        double cx = x + offset + .5, cz = z + offset + .5;
        double feet = Math.max(from.y, top);
        Box swept = new Box(cx - radius, feet, cz - radius, cx + radius, feet + entity.getHeight(), cz + radius)
                .stretch(from.x - x, 0, from.z - z);
        if (!cachedWorld.getWorldBorder().contains(swept)
                || cachedWorld.getBlockCollisions(entity, swept).iterator().hasNext()) return null;
        if (node.type != PathNodeType.WALKABLE) {
            node.type = PathNodeType.WALKABLE;
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int i = x; i < x + entityBlockXSize; i++) {
                for (int j = z; j < z + entityBlockZSize; j++) {
                    if (cachedWorld.getBlockState(pos.set(i, y, j)).isOf(Blocks.COBWEB)
                            || cachedWorld.getBlockState(pos.set(i, y - 1, j)).isOf(Blocks.COBWEB)) node.penalty = 8;
                }
            }
        }
        return node;
    }
}
