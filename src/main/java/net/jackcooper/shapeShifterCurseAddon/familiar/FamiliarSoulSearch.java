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
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/** Inspect one chunk per turn; never synchronously generate a whole 256-block circle. */
final class FamiliarSoulSearch {
    static final int RADIUS = 256;
    private final BlockPos origin;
    private final BlockPos player;
    private final List<ChunkPos> chunks = new ArrayList<>();
    private final Random random;
    private int next;
    private CompletableFuture<Chunk> pending;
    @Nullable private BlockPos nearby;
    @Nullable BlockPos result;
    boolean finished;

    FamiliarSoulSearch(ServerWorld world, BlockPos origin, BlockPos player, long seed) {
        this.origin = origin;
        this.player = player;
        random = new Random(seed);
        for (int x = (origin.getX() - RADIUS) >> 4; x <= (origin.getX() + RADIUS) >> 4; x++) {
            for (int z = (origin.getZ() - RADIUS) >> 4; z <= (origin.getZ() + RADIUS) >> 4; z++) {
                int dx = Math.max(0, Math.max(x * 16 - origin.getX(), origin.getX() - (x * 16 + 15)));
                int dz = Math.max(0, Math.max(z * 16 - origin.getZ(), origin.getZ() - (z * 16 + 15)));
                if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
                ChunkPos chunk = new ChunkPos(x, z);
                if (chunk.getEndX() + 1 > world.getWorldBorder().getBoundWest() && chunk.getStartX() < world.getWorldBorder().getBoundEast()
                        && chunk.getEndZ() + 1 > world.getWorldBorder().getBoundNorth() && chunk.getStartZ() < world.getWorldBorder().getBoundSouth()) {
                    chunks.add(chunk);
                }
            }
        }
        Collections.shuffle(chunks, random);
        chunks.sort((a, b) -> Boolean.compare(world.isChunkLoaded(b.x, b.z), world.isChunkLoaded(a.x, a.z)));
    }

    void advance(ServerWorld world) {
        if (pending == null) {
            if (next >= chunks.size()) { result = nearby; finished = true; return; }
            ChunkPos pos = chunks.get(next++);
            Chunk loaded = world.getChunkManager().getWorldChunk(pos.x, pos.z);
            pending = loaded != null ? CompletableFuture.completedFuture(loaded)
                    : CompletableFuture.supplyAsync(() -> world.getChunkManager()
                            .getChunkFutureSyncOnMainThread(pos.x, pos.z, ChunkStatus.FULL, true))
                            .thenCompose(future -> future).thenApply(either -> either.left().orElse(null));
        }
        if (!pending.isDone()) return;
        Chunk chunk = pending.join();
        pending = null;
        if (chunk == null) return;
        int first = random.nextInt(256);
        BlockPos.Mutable feet = new BlockPos.Mutable();
        for (int i = 0; i < 256; i++) {
            int cell = (first + i * 73) & 255;
            int x = chunk.getPos().getStartX() + (cell & 15), z = chunk.getPos().getStartZ() + (cell >> 4);
            int dx = x - origin.getX(), dz = z - origin.getZ();
            if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
            for (int y = 0; y <= 32; y++) {
                int offset = (y & 1) == 0 ? y / 2 : -(y + 1) / 2;
                feet.set(x, origin.getY() + offset, z);
                if (feet.getY() <= world.getBottomY() || feet.getY() + 1 >= world.getTopY()
                        || !world.getWorldBorder().contains(feet) || !safe(world, feet)) continue;
                if (feet.getSquaredDistance(player) >= 16 * 16) {
                    result = feet.toImmutable();
                    finished = true;
                    return;
                }
                if (nearby == null) nearby = feet.toImmutable();
            }
        }
    }

    static boolean safe(ServerWorld world, BlockPos feet) {
        BlockPos below = feet.down();
        BlockState floor = world.getBlockState(below);
        if (floor.isAir() || hazard(floor) || !floor.getFluidState().isEmpty()) return false;
        double support = floor.getCollisionShape(world, below).getEndingCoord(Direction.Axis.Y, 0.5, 0.5);
        return support > 0 && support <= 1 && clear(world, feet) && clear(world, feet.up());
    }

    private static boolean clear(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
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
