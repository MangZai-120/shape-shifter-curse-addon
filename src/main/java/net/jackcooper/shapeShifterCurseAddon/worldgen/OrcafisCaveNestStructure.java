package net.jackcooper.shapeShifterCurseAddon.worldgen;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

public final class OrcafisCaveNestStructure extends Structure {
    private static final Identifier ID = new Identifier("ssc_addon", "orcafis_cave_nest");
    private static final Codec<OrcafisCaveNestStructure> CODEC = createCodec(OrcafisCaveNestStructure::new);
    private static final StructureType<OrcafisCaveNestStructure> TYPE = new OrcafisNestType<>(CODEC);
    private static final BlockPos GUARDIAN = new BlockPos(11, 4, 10);
    private static final int MOUTH = 12;
    private static final int[] DEPTHS = {9, 11, 7, 12, 6};
    private static final int[] LANES = {0, -2, 2};

    public static void register() { Registry.register(Registries.STRUCTURE_TYPE, ID, TYPE); }

    OrcafisCaveNestStructure(Config config) { super(config); }

    @Override public StructureType<?> getType() { return TYPE; }

    @Override protected Optional<StructurePosition> getStructurePosition(Context context) {
        BlockPos center = context.chunkPos().getCenterAtY(context.chunkGenerator().getSeaLevel());
        BlockRotation first = BlockRotation.random(context.random());
        // Draw once in the same seeded order. A roll rejected by both biomes needs no terrain samples.
        int roll = context.random().nextInt(10);
        if (roll >= 7 || !OrcafisCoast.nearCoast(context, center)) return Optional.empty();
        OrcafisCoast coast = new OrcafisCoast(context);
        int step = coast.site.searchStep();
        List<BlockPos> openings = new ArrayList<>();
        for (BlockPos offset : BlockPos.iterateOutwards(BlockPos.ORIGIN, 32 / step, 0, 32 / step)) {
            BlockPos opening = center.add(offset.getX() * step, 0, offset.getZ() * step);
            if (!coast.site.possibleEntrance(opening)) continue;
            VerticalBlockSample passage = coast.site.column(opening);
            if (!clear(passage, center.getY()) || !roof(passage, center.getY())) continue;
            openings.add(opening);
        }
        // Rolls 2 through 6 can only succeed in lush caves. Skip expensive cliff and
        // chamber samples if no possible home is lush. Preserve the original search
        // order below so an ordinary cave never gets a reroll at a second opening.
        if (roll >= 2 && !hasLushSite(coast, openings)) return Optional.empty();
        for (BlockPos opening : openings) {
            BlockRotation rotation = first;
            for (int i = 0; i < 4; i++, rotation = rotation.rotate(BlockRotation.CLOCKWISE_90)) {
                Direction front = rotation.rotate(Direction.SOUTH);
                Direction side = front.rotateYClockwise();
                for (int depth : DEPTHS) {
                    BlockPos anchor = opening.offset(front, -depth);
                    for (int lateral : LANES) {
                        BlockPos home = anchor.offset(side, lateral);
                        if (Math.abs(home.getX() - center.getX()) > 32 || Math.abs(home.getZ() - center.getZ()) > 32
                                || !cliff(coast.site, home) || !entrance(coast.site, home, front, side)
                                || !coast.facesSea(home, front) || !chamber(coast.site, home)
                                || !context.biomePredicate().test(OrcafisNestSite.biome(context, home))
                                || !coast.openSea(home, front, MOUTH)) continue;
                        // Reject the entire candidate on a failed roll, including its other orientations.
                        if (roll >= 2 && !coast.biomeAt(home.up(5)).matchesKey(BiomeKeys.LUSH_CAVES))
                            return Optional.empty();
                        return Optional.of(OrcafisNestSite.place(context, ID, GUARDIAN, home, rotation,
                                coast.passage(home, front, MOUTH, true)));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean hasLushSite(OrcafisCoast coast, List<BlockPos> openings) {
        for (BlockPos opening : openings) {
            for (Direction front : Direction.Type.HORIZONTAL) {
                Direction side = front.rotateYClockwise();
                for (int depth : DEPTHS) {
                    BlockPos anchor = opening.offset(front, -depth).up(5);
                    for (int lateral : LANES) {
                        if (coast.biomeAt(anchor.offset(side, lateral)).matchesKey(BiomeKeys.LUSH_CAVES)) return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean cliff(OrcafisNestSite site, BlockPos pos) {
        VerticalBlockSample column = site.column(pos);
        // The 15-high template extends from four below the floor to ten above it.
        return column.getState(pos.getY() - 5).isOpaque() && column.getState(pos.getY() + 11).isOpaque();
    }

    private static boolean chamber(OrcafisNestSite site, BlockPos home) {
        int roof = 0;
        for (int x = -8; x <= 8; x += 4) {
            for (int z = -8; z <= 8; z += 4) {
                VerticalBlockSample sample = site.column(home.add(x, 0, z));
                if (!sample.getState(home.getY() - 5).isOpaque()) return false;
                if (Math.abs(x) <= 4 && Math.abs(z) <= 4 && sample.getState(home.getY() + 10).isOpaque()) roof++;
            }
        }
        return roof >= 5;
    }

    private static boolean entrance(OrcafisNestSite site, BlockPos home, Direction front, Direction side) {
        // Follow a real two-wide, two-high opening in from the exposed side of the cliff.
        // It must extend under a natural roof before we can widen it into the den.
        int y = home.getY();
        int left = 0, right = 0;
        for (int z = MOUTH; z >= 6; z--) {
            BlockPos center = home.offset(front, z);
            VerticalBlockSample middle = site.column(center);
            if (!clear(middle, y)) return false;
            boolean roofed = roof(middle, y);
            if (left >= 0) left = coveredLength(site.column(center.offset(side, -1)), y, roofed, left);
            if (right >= 0) right = coveredLength(site.column(center.offset(side)), y, roofed, right);
            if (left >= 2 || right >= 2) return true;
            if (left < 0 && right < 0) return false;
        }
        return false;
    }

    // A blocked lane cannot start again behind the obstruction.
    private static int coveredLength(VerticalBlockSample edge, int y, boolean roofed, int length) {
        if (!clear(edge, y)) return -1;
        return roofed && roof(edge, y) ? length + 1 : 0;
    }

    private static boolean clear(VerticalBlockSample column, int y) {
        return column.getState(y + 1).isAir() && column.getState(y + 2).isAir();
    }

    private static boolean roof(VerticalBlockSample column, int y) {
        for (int dy = 3; dy <= 12; dy++) if (column.getState(y + dy).isOpaque()) return true;
        return false;
    }
}
