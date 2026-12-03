package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/** Generate candidates asynchronously and yield long vertical scans between server ticks. */
final class FamiliarSoulSearch {
    static final int RADIUS = 256;
    private static final long SCAN_BUDGET_NANOS = 1_000_000;
    private final BlockPos origin;
    private final BlockPos player;
    private final List<ChunkPos> chunks = new ArrayList<>();
    private final Random random;
    private int next;
    private CompletableFuture<Chunk> pending;
    @Nullable private Chunk scanning;
    private int firstCell, nextCell;
    @Nullable private BlockPos nearby;
    @Nullable BlockPos result;
    boolean finished;

    FamiliarSoulSearch(ServerWorld world, BlockPos origin, BlockPos player, long seed) {
        this.origin = origin;
        this.player = player;
        random = new Random(seed);
        List<ChunkPos> unloaded = new ArrayList<>();
        for (int x = (origin.getX() - RADIUS) >> 4; x <= (origin.getX() + RADIUS) >> 4; x++) {
            for (int z = (origin.getZ() - RADIUS) >> 4; z <= (origin.getZ() + RADIUS) >> 4; z++) {
                int dx = Math.max(0, Math.max(x * 16 - origin.getX(), origin.getX() - (x * 16 + 15)));
                int dz = Math.max(0, Math.max(z * 16 - origin.getZ(), origin.getZ() - (z * 16 + 15)));
                if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
                ChunkPos chunk = new ChunkPos(x, z);
                if (chunk.getEndX() + 1 > world.getWorldBorder().getBoundWest() && chunk.getStartX() < world.getWorldBorder().getBoundEast()
                        && chunk.getEndZ() + 1 > world.getWorldBorder().getBoundNorth() && chunk.getStartZ() < world.getWorldBorder().getBoundSouth()) {
                    (world.isChunkLoaded(x, z) ? chunks : unloaded).add(chunk);
                }
            }
        }
        Collections.shuffle(chunks, random);
        Collections.shuffle(unloaded, random);
        chunks.addAll(unloaded);
    }

    void advance(ServerWorld world) {
        if (scanning == null) {
            if (pending == null) {
                if (next >= chunks.size()) { result = nearby; finished = true; return; }
                ChunkPos pos = chunks.get(next++);
                scanning = world.getChunkManager().getWorldChunk(pos.x, pos.z);
                if (scanning == null) {
                    pending = CompletableFuture.supplyAsync(() -> world.getChunkManager()
                                    .getChunkFutureSyncOnMainThread(pos.x, pos.z, ChunkStatus.FULL, true))
                            .thenCompose(future -> future).thenApply(either -> either.left().orElse(null));
                    return;
                }
            } else {
                if (!pending.isDone()) return;
                scanning = pending.join();
                pending = null;
                if (scanning == null) return;
            }
            firstCell = random.nextInt(256);
            nextCell = 0;
        }

        long deadline = System.nanoTime() + SCAN_BUDGET_NANOS;
        BlockPos.Mutable feet = new BlockPos.Mutable();
        do {
            int cell = (firstCell + nextCell++ * 73) & 255;
            int x = scanning.getPos().getStartX() + (cell & 15), z = scanning.getPos().getStartZ() + (cell >> 4);
            int dx = x - origin.getX(), dz = z - origin.getZ();
            if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
            for (int y = 0; y <= 32; y++) {
                int offset = (y & 1) == 0 ? y / 2 : -(y + 1) / 2;
                feet.set(x, origin.getY() + offset, z);
                if (feet.getY() <= world.getBottomY() || feet.getY() + 1 >= world.getTopY()
                        || !world.getWorldBorder().contains(feet) || !safe(scanning, world, feet)) continue;
                if (feet.getSquaredDistance(player) >= 16 * 16) {
                    result = feet.toImmutable();
                    finished = true;
                    return;
                }
                if (nearby == null) nearby = feet.toImmutable();
            }
        } while (nextCell < 256 && System.nanoTime() < deadline);
        if (nextCell == 256) scanning = null;
    }

    static boolean safe(ServerWorld world, BlockPos feet) {
        return safe(world, world, feet);
    }

    // Crossing the compass radius must never synchronously load terrain just to spawn the spirit.
    static boolean safeLoadedTarget(ServerWorld world, BlockPos feet) {
        Chunk chunk = world.getChunkManager().getWorldChunk(feet.getX() >> 4, feet.getZ() >> 4);
        return chunk != null && safe(chunk, world, feet);
    }

    private static boolean safe(BlockView states, ServerWorld world, BlockPos feet) {
        BlockPos below = feet.down();
        BlockState floor = states.getBlockState(below);
        if (floor.isAir() || hazard(floor) || !floor.getFluidState().isEmpty()) return false;
        double support = floor.getCollisionShape(world, below).getEndingCoord(Direction.Axis.Y, 0.5, 0.5);
        return support > 0 && support <= 1 && clear(states, world, feet) && clear(states, world, feet.up());
    }

    private static boolean clear(BlockView states, ServerWorld world, BlockPos pos) {
        BlockState state = states.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.getCollisionShape(world, pos).isEmpty() && !hazard(state);
    }

    static boolean destroysItem(BlockState state) {
        return state.isIn(BlockTags.FIRE) || state.getFluidState().isIn(FluidTags.LAVA)
                || state.isOf(Blocks.LAVA_CAULDRON) || state.isOf(Blocks.CACTUS);
    }

    static boolean hazard(BlockState state) {
        return destroysItem(state) || state.isOf(Blocks.MAGMA_BLOCK) || CampfireBlock.isLitCampfire(state);
    }
}
