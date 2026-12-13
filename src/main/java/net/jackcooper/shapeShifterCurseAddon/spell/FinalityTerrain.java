package net.jackcooper.shapeShifterCurseAddon.spell;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.DeathDomainRecovery;
import net.jackcooper.shapeShifterCurseAddon.ability.DeathDomainRecovery.Change;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;

public final class FinalityTerrain {
    private static final Set<Block> GROUND = Set.of(
            Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL,
            Blocks.MYCELIUM, Blocks.MOSS_BLOCK, Blocks.CLAY, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL,
            Blocks.SNOW_BLOCK, Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.TUFF,
            Blocks.DEEPSLATE, Blocks.CALCITE, Blocks.NETHERRACK, Blocks.SOUL_SOIL, Blocks.END_STONE);

    private FinalityTerrain() {}

    public static Map<BlockPos, BlockState> lift(ServerPlayerEntity caster, UUID castId, Vec3d center,
                                                 double radius, int count) {
        ServerWorld world = caster.getServerWorld();
        if (!caster.canModifyBlocks() || caster.isSpectator() || Banishment.isReserved(caster)
                || !world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return Map.of();

        BlockPos core = BlockPos.ofFloored(center);
        int reach = MathHelper.ceil(radius);
        Map<BlockPos, Change> changes = new LinkedHashMap<>();
        for (int attempt = 0; attempt < count * 16 && changes.size() < count; attempt++) {
            int x = core.getX() + world.random.nextBetween(-reach, reach);
            int z = core.getZ() + world.random.nextBetween(-reach, reach);
            double dx = x + 0.5 - center.x, dz = z + 0.5 - center.z;
            if (dx * dx + dz * dz > radius * radius || !loaded(world, core, x, z)) continue;
            BlockPos pos = surface(world, core.getY(), x, z);
            if (pos == null || changes.containsKey(pos) || !world.canPlayerModifyAt(caster, pos)
                    || !PocketSpaceManager.canChangeBlock(world, pos) || !isolated(world, pos, changes)) continue;

            Vec3d top = pos.toCenterPos().add(0, 0.51, 0);
            if (DomainManager.blocksPath(world, center, top, 0)
                    || world.raycast(new RaycastContext(center, top, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.ANY, caster)).getType() != HitResult.Type.MISS) continue;
            BlockState state = world.getBlockState(pos);
            if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, caster, pos, state, null)) {
                PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(world, caster, pos, state, null);
                continue;
            }
            changes.put(pos, new Change(state, Blocks.AIR.getDefaultState()));
        }

        // Both waves share one cast ID. Save each batch before removing its first block.
        if (changes.isEmpty() || !DeathDomainRecovery.record(world, castId, changes)) return Map.of();
        Map<BlockPos, BlockState> lifted = new LinkedHashMap<>();
        changes.forEach((pos, change) -> {
            if (world.getBlockState(pos) == change.original() && world.setBlockState(pos, change.expected(),
                    Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS)) {
                lifted.put(pos, change.original());
            }
        });
        return lifted;
    }

    public static void restore(ServerWorld world, UUID castId) {
        DeathDomainRecovery.finished(world, castId);
    }

    // Include the line of sight and the one-block rim without requesting any chunks.
    private static boolean loaded(ServerWorld world, BlockPos core, int x, int z) {
        int maxX = (Math.max(core.getX(), x) + 1) >> 4;
        int maxZ = (Math.max(core.getZ(), z) + 1) >> 4;
        for (int cx = (Math.min(core.getX(), x) - 1) >> 4; cx <= maxX; cx++) {
            for (int cz = (Math.min(core.getZ(), z) - 1) >> 4; cz <= maxZ; cz++) {
                if (world.getChunkManager().getWorldChunk(cx, cz) == null) return false;
            }
        }
        return true;
    }

    private static BlockPos surface(ServerWorld world, int coreY, int x, int z) {
        int bottom = Math.max(world.getBottomY() + 1, coreY - 8);
        for (int y = Math.min(coreY - 2, world.getTopY() - 2); y >= bottom; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) continue;
            return GROUND.contains(state.getBlock()) && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                    && world.getBlockState(pos.up()).isAir() ? pos : null;
        }
        return null;
    }

    private static boolean isolated(ServerWorld world, BlockPos pos, Map<BlockPos, Change> changes) {
        if (!GROUND.contains(world.getBlockState(pos.down()).getBlock())) return false;
        // Leave a solid rim around every hole. Its raised edges exclude the bottom from later waves.
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos side = pos.offset(direction);
            if (changes.containsKey(side) || !GROUND.contains(world.getBlockState(side).getBlock())) return false;
            BlockState above = world.getBlockState(side.up());
            if (!above.isReplaceable() || !above.getFluidState().isEmpty()) return false;
        }
        return world.getEntitiesByClass(AbstractDecorationEntity.class, new Box(pos.up()), entity -> true).isEmpty();
    }
}
