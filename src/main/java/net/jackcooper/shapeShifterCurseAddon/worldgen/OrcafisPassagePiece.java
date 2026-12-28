package net.jackcooper.shapeShifterCurseAddon.worldgen;

import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisNest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/** New starts alone carry the surveyed walking surface. Old jigsaw saves never run this piece. */
final class OrcafisPassagePiece extends StructurePiece {
    private static final StructurePieceType TYPE = (context, nbt) -> new OrcafisPassagePiece(nbt);
    static final int BACK = -2, END = OrcafisNest.SEA_EXIT_DISTANCE, WIDTH = 5;
    static final int COLUMNS = (END - BACK + 1) * WIDTH;
    private final BlockPos origin;
    private final byte[] levels;
    private final boolean cave;

    static void register() {
        Registry.register(Registries.STRUCTURE_PIECE, new Identifier("ssc_addon", "orcafis_passage"), TYPE);
    }

    OrcafisPassagePiece(BlockPos origin, Direction front, byte[] levels, boolean cave) {
        super(TYPE, 1, BlockBox.create(origin.offset(front, BACK).offset(front.rotateYClockwise(), -2),
                origin.offset(front, END).offset(front.rotateYClockwise(), 2).up(9)));
        setOrientation(front);
        this.origin = origin;
        this.levels = levels;
        this.cave = cave;
    }

    private OrcafisPassagePiece(NbtCompound nbt) {
        super(TYPE, nbt);
        origin = BlockPos.fromLong(nbt.getLong("Origin"));
        levels = nbt.getByteArray("Levels");
        cave = nbt.getBoolean("Cave");
        if (getFacing() == null || !nbt.contains("Origin") || levels.length != COLUMNS) {
            throw new IllegalArgumentException("Invalid Orcafis passage at " + getBoundingBox());
        }
    }

    @Override protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putLong("Origin", origin.asLong());
        nbt.putByteArray("Levels", levels);
        nbt.putBoolean("Cave", cave);
    }

    @Override public void generate(StructureWorldAccess world, StructureAccessor structures, ChunkGenerator generator,
                                   Random random, BlockBox box, ChunkPos chunk, BlockPos pivot) {
        // Only clear during terrain generation, never for a /place invocation in an existing build.
        if (world instanceof ServerWorld) return;
        Direction front = getFacing(), side = front.rotateYClockwise();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int index = 0;
        for (int z = BACK; z <= END; z++) {
            for (int x = -2; x <= 2; x++) {
                int level = levels[index++];
                pos.set(origin.getX() + front.getOffsetX() * z + side.getOffsetX() * x, origin.getY() + level,
                        origin.getZ() + front.getOffsetZ() * z + side.getOffsetZ() * x);
                if (level < 0 || level > 2 || !box.contains(pos) || !boundingBox.contains(pos)) continue;
                for (int up = 0; up < 8; up++, pos.move(Direction.UP)) {
                    if (pos.getY() > box.getMaxY()) break;
                    BlockState state = world.getBlockState(pos);
                    if (state.isAir() || state.hasBlockEntity() || state.isIn(BlockTags.FEATURES_CANNOT_REPLACE)) continue;
                    // Only the last five columns of the original cave mouth lack the upper layers.
                    boolean headroom = cave && z >= 8 && z <= 12 && up >= 5;
                    if (vegetation(state) || headroom && rock(state)) {
                        world.setBlockState(pos, state.getFluidState().getBlockState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                    }
                }
            }
        }
    }

    private static boolean vegetation(BlockState state) {
        return state.isIn(BlockTags.OVERWORLD_NATURAL_LOGS)
                || state.isIn(BlockTags.LEAVES) && (!state.contains(Properties.PERSISTENT) || !state.get(Properties.PERSISTENT))
                || state.isOf(Blocks.VINE) || state.isOf(Blocks.CAVE_VINES) || state.isOf(Blocks.CAVE_VINES_PLANT)
                || state.isOf(Blocks.HANGING_ROOTS) || state.isOf(Blocks.MANGROVE_ROOTS) || state.isOf(Blocks.BAMBOO)
                || state.isOf(Blocks.CACTUS) || state.isOf(Blocks.AZALEA) || state.isOf(Blocks.FLOWERING_AZALEA);
    }

    private static boolean rock(BlockState state) {
        return state.isIn(BlockTags.BASE_STONE_OVERWORLD) || state.isIn(BlockTags.DIRT) || state.isIn(BlockTags.SAND)
                || state.isOf(Blocks.GRAVEL) || state.isOf(Blocks.CLAY) || state.isOf(Blocks.CALCITE)
                || state.isOf(Blocks.DRIPSTONE_BLOCK) || state.isOf(Blocks.POINTED_DRIPSTONE);
    }
}
