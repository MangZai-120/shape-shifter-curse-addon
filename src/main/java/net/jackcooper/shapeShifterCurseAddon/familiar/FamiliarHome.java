package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.minecraft.block.BedBlock;
import net.minecraft.block.AbstractGlassBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Walkable rooms and fenced yards connected to the bed. Doorways split the flood so an open
 * front door can connect rooms without annexing the whole street. All searches stay in loaded chunks. */
final class FamiliarHome {
    private static final int SURVEY_RADIUS = 32;
    private static final int CELL_LIMIT = 1536;
    private final BlockPos bed;
    private final Set<BlockPos> inside = new HashSet<>();
    private final List<BlockPos> destinations;
    private boolean built;

    @Nullable
    static BlockPos nearestBed(ServerWorld world, BlockPos origin) {
        BlockPos best = null;
        double distance = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.iterateOutwards(origin, 10, 10, 10)) {
            double d = pos.getSquaredDistance(origin);
            if (d > 100 || d >= distance || !loaded(world, pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof BedBlock)) continue;
            best = state.get(BedBlock.PART) == BedPart.HEAD ? pos.toImmutable()
                    : pos.offset(state.get(BedBlock.FACING));
            distance = d;
        }
        return best;
    }

    FamiliarHome(ServerWorld world, BlockPos bed) {
        this.bed = bed;
        Set<BlockPos> checked = new HashSet<>();
        ArrayDeque<BlockPos> rooms = new ArrayDeque<>();
        rooms.add(bed.up());
        while (!rooms.isEmpty() && checked.size() < CELL_LIMIT * 3) {
            BlockPos start = rooms.removeFirst();
            if (checked.contains(start)) continue;
            Set<BlockPos> room = new HashSet<>();
            Set<BlockPos> doors = new HashSet<>();
            boolean enclosed = survey(world, start, checked, room, doors, false);
            if (!enclosed) {
                // A roofed shelter can open directly onto the landscape without a door.
                if (start.equals(bed.up()) && hasRoof(world, start)) {
                    room.clear();
                    doors.clear();
                    survey(world, start, new HashSet<>(), room, doors, true);
                    inside.addAll(room);
                }
                continue;
            }
            inside.addAll(room);
            inside.addAll(doors);
            for (BlockPos door : doors) {
                for (Direction direction : Direction.Type.HORIZONTAL) {
                    BlockPos other = walkableNeighbor(world, door, direction);
                    if (other != null && !checked.contains(other) && !isDoor(world.getBlockState(other))) rooms.add(other);
                }
            }
        }
        if (!built) inside.clear();
        destinations = List.copyOf(inside);
    }

    private boolean survey(ServerWorld world, BlockPos start, Set<BlockPos> checked, Set<BlockPos> room,
                           Set<BlockPos> doors, boolean roofOnly) {
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        checked.add(start);
        while (!open.isEmpty()) {
            BlockPos pos = open.removeFirst();
            if (Math.abs(pos.getX() - bed.getX()) >= SURVEY_RADIUS || Math.abs(pos.getZ() - bed.getZ()) >= SURVEY_RADIUS
                    || Math.abs(pos.getY() - bed.getY()) > 12 || room.size() >= CELL_LIMIT) return false;
            room.add(pos);
            if (!built) built = buildingMaterial(world.getBlockState(pos.down()));
            for (Direction dir : Direction.Type.HORIZONTAL) {
                BlockPos adjacent = pos.offset(dir);
                if (!loaded(world, adjacent)) return false;
                if (!built) built = buildingMaterial(world.getBlockState(adjacent));
                BlockPos next = walkableNeighbor(world, pos, dir);
                if (next == null) continue;
                if (isDoor(world.getBlockState(next))) {
                    doors.add(next);
                } else if ((!roofOnly || hasRoof(world, next)) && checked.add(next)) {
                    open.add(next);
                }
            }
        }
        return true;
    }

    @Nullable
    private static BlockPos walkableNeighbor(ServerWorld world, BlockPos from, Direction dir) {
        BlockPos next = from.offset(dir);
        if (!loaded(world, next)) return null;
        BlockState state = world.getBlockState(next);
        if (isDoor(state)) return next;
        if (!clear(world, next)) {
            // A fence, pane or garden wall bounds the yard, even beside a raised flower bed.
            if (state.isIn(BlockTags.FENCES) || state.isIn(BlockTags.WALLS)
                    || !state.isIn(BlockTags.STAIRS) && !state.isIn(BlockTags.SLABS)
                    && !(state.getBlock() instanceof BedBlock)) return null;
            next = next.up();
        } else if (clear(world, next.down())) {
            next = next.down();
        }
        if (clear(world, next) && !clear(world, next.down()) && world.getFluidState(next).isEmpty()) return next;
        return null;
    }

    private static boolean clear(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
    }

    static boolean loaded(ServerWorld world, BlockPos pos) {
        return world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static boolean buildingMaterial(BlockState state) {
        return isDoor(state) || state.isIn(BlockTags.PLANKS) || state.isIn(BlockTags.FENCES)
                || state.isIn(BlockTags.WALLS) || state.isIn(BlockTags.STONE_BRICKS)
                || state.isIn(BlockTags.STAIRS) || state.isIn(BlockTags.SLABS)
                || state.isOf(Blocks.COBBLESTONE) || state.isOf(Blocks.BRICKS)
                || state.getBlock() instanceof AbstractGlassBlock || state.getBlock() instanceof PaneBlock;
    }

    private static boolean isDoor(BlockState state) {
        return state.getBlock() instanceof DoorBlock || state.getBlock() instanceof FenceGateBlock;
    }

    private static boolean hasRoof(ServerWorld world, BlockPos pos) {
        for (int dy = 2; dy <= 8; dy++) {
            BlockPos above = pos.up(dy);
            BlockState roof = world.getBlockState(above);
            if (!roof.getCollisionShape(world, above).isEmpty()) return !roof.isIn(BlockTags.LEAVES);
        }
        return false;
    }

    boolean contains(BlockPos pos) {
        if (inside.isEmpty()) return bed.getSquaredDistance(pos) <= 16 * 16;
        return inside.contains(pos) || inside.contains(pos.up()) || inside.contains(pos.down());
    }

    List<BlockPos> destinations() {
        return destinations;
    }
}
