package net.jackcooper.shapeShifterCurseAddon.worldgen;

import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisNest;
import net.minecraft.block.Blocks;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.structure.Structure.Context;

/** Shared, bidirectional access from either nest to a real, exposed ocean within 32 blocks. */
final class OrcafisCoast {
    private static final int RADIUS = 32, WADING = OrcafisNest.SHALLOWS_DISTANCE, DEEP = 22;
    private final Context context;
    private final int sea;
    final OrcafisNestSite site;
    private BiomeAccess biomes;

    OrcafisCoast(Context context) {
        this.context = context;
        sea = context.chunkGenerator().getSeaLevel();
        site = new OrcafisNestSite(context, sea - 5, sea + 12);
    }

    // Eight cheap biome probes precede any column calculation. The final test uses the actual
    // biome at the water block and never counts this outside ring towards the 32-block limit.
    static int directions(Context context, BlockPos center) {
        return directions(context, center, true);
    }

    static boolean nearCoast(Context context, BlockPos center) {
        return directions(context, center, false) != 0;
    }

    private static int directions(Context context, BlockPos center, boolean allDirections) {
        if (center.getY() - 5 < context.world().getBottomY() || center.getY() + 12 >= context.world().getTopY())
            return 0;
        int mask = 0, oceans = 0;
        int checked = 0;
        for (Direction front : Direction.Type.HORIZONTAL) {
            Direction side = front.rotateYClockwise();
            if (OrcafisNestSite.biome(context, center.offset(front, 38)).isIn(BiomeTags.IS_OCEAN)) {
                mask |= 1 << front.getHorizontal();
                oceans++;
            }
            if (OrcafisNestSite.biome(context, center.offset(front, 27).offset(side, 27)).isIn(BiomeTags.IS_OCEAN)) {
                mask |= 1 << front.getHorizontal() | 1 << side.getHorizontal();
                oceans++;
            }
            checked += 2;
            if (!allDirections && oceans > 0 && oceans < checked) return mask;
        }
        if (oceans == 8 && OrcafisNestSite.biome(context, center).isIn(BiomeTags.IS_OCEAN)) return 0;
        return mask;
    }

    boolean facesSea(BlockPos bank, Direction front) {
        return water(bank.offset(front, WADING)) && deepWater(bank.offset(front, DEEP));
    }

    boolean openSea(BlockPos home, Direction front, int mouth) {
        if (Math.abs(home.getY() - sea) > 2) return false;
        Direction side = front.rotateYClockwise();
        BlockPos bank = home.withY(sea);
        // All five lanes must work in both directions. Once afloat, seabed relief is irrelevant.
        for (int x = -2; x <= 2; x++) {
            BlockPos lane = bank.offset(side, x);
            int previous = home.getY() - sea;
            for (int z = mouth + 1; z < DEEP; z++) {
                int next = footing(site.column(lane.offset(front, z)));
                if (next > 2 || previous >= 0 && Math.abs(next - previous) > 1
                        || next >= 0 && (previous < 0 || z >= WADING)) return false;
                previous = next;
            }
        }
        // An adult needs eleven by eleven blocks of water with three clear submerged layers.
        for (int z = DEEP; z <= RADIUS; z++) {
            BlockPos row = bank.offset(front, z);
            for (int x = -5; x <= 5; x++) if (!deepWater(row.offset(side, x))) return false;
        }
        for (int z = mouth + 1; z <= RADIUS; z += 3) {
            BlockPos row = bank.offset(front, z);
            if (biomeAt(row.down()).value().isCold(row)) return false;
        }
        return exposed(bank.offset(front, OrcafisNest.SEA_EXIT_DISTANCE)) && connectedOcean(bank, front, side);
    }

    RegistryEntry<Biome> biomeAt(BlockPos pos) {
        if (biomes == null) {
            biomes = new BiomeAccess((x, y, z) -> context.biomeSource().getBiome(
                    x, y, z, context.noiseConfig().getMultiNoiseSampler()), BiomeAccess.hashSeed(context.seed()));
        }
        return biomes.getBiome(pos);
    }

    OrcafisPassagePiece passage(BlockPos home, Direction front, int mouth, boolean cave) {
        BlockPos origin = home.withY(sea);
        byte[] levels = new byte[OrcafisPassagePiece.COLUMNS];
        int i = 0;
        for (int z = OrcafisPassagePiece.BACK; z <= OrcafisPassagePiece.END; z++) {
            BlockPos row = origin.offset(front, z);
            for (int x = -2; x <= 2; x++) {
                int height = z <= mouth ? home.getY() - sea :
                        z >= DEEP ? 0 : Math.max(0, footing(site.column(row.offset(front.rotateYClockwise(), x))));
                levels[i++] = (byte)height;
            }
        }
        return new OrcafisPassagePiece(origin, front, levels, cave);
    }

    private int footing(VerticalBlockSample column) {
        int first = sea + 2;
        while (first > sea && column.getState(first - 1).isAir()) first--;
        for (int y = first; y < first + 7; y++) if (!column.getState(y).isAir()) return Integer.MAX_VALUE;
        if (column.getState(first - 1).isOpaque()) return first - sea;
        if (first == sea && column.getState(sea - 1).isOf(Blocks.WATER)) return -1;
        return Integer.MAX_VALUE;
    }

    private boolean water(BlockPos pos) {
        return site.column(pos).getState(sea - 1).isOf(Blocks.WATER);
    }

    private boolean deepWater(BlockPos pos) {
        VerticalBlockSample column = site.column(pos);
        for (int y = sea - 1; y >= sea - 3; y--) if (!column.getState(y).isOf(Blocks.WATER)) return false;
        for (int y = sea; y < sea + 7; y++) if (!column.getState(y).isAir()) return false;
        return true;
    }

    private boolean exposed(BlockPos pos) {
        return context.chunkGenerator().getHeight(pos.getX(), pos.getZ(), Heightmap.Type.WORLD_SURFACE_WG,
                context.world(), context.noiseConfig()) == sea;
    }

    private boolean connectedOcean(BlockPos bank, Direction front, Direction side) {
        // A beach biome often extends out over the shallows. Follow open water sideways too,
        // checking a five-block-wide connection all the way out to the ocean biome.
        for (int lateral = 0; lateral <= 22; lateral += 2) {
            int far = (int)Math.sqrt(RADIUS * RADIUS - lateral * lateral);
            for (int sign = 1; sign >= (lateral == 0 ? 1 : -1); sign -= 2) {
                Direction turn = sign == 1 ? side : side.getOpposite();
                for (int z = far; z >= DEEP; z -= 3) {
                    BlockPos ocean = bank.offset(front, z).offset(turn, lateral);
                    var biome = biomeAt(ocean.down());
                    if (!biome.isIn(BiomeTags.IS_OCEAN) || biome.value().isCold(ocean) || !exposed(ocean)) continue;
                    if (lateral <= 5 || openChannel(bank.offset(front, Math.max(DEEP, z - 2)), front, turn, lateral)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean openChannel(BlockPos start, Direction front, Direction turn, int distance) {
        for (int x = 6; x <= distance; x++) {
            BlockPos row = start.offset(turn, x);
            for (int z = 0; z < 5; z++) if (!deepWater(row.offset(front, z))) return false;
        }
        return true;
    }
}
