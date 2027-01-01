package net.jackcooper.shapeShifterCurseAddon.worldgen;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisNest;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

public final class OrcafisShoreNestStructure extends Structure {
    private static final Identifier ID = new Identifier("ssc_addon", "orcafis_nest");
    private static final Codec<OrcafisShoreNestStructure> CODEC = createCodec(OrcafisShoreNestStructure::new);
    private static final StructureType<OrcafisShoreNestStructure> TYPE = new OrcafisNestType<>(CODEC);
    private static final BlockPos GUARDIAN = new BlockPos(11, 1, 8);
    private static final int[] OFFSETS = {0, -4, 4, -7, 7, -2, 2, -6, 6};
    private static final int[] SIDESTEPS = {0, -5, 5};
    // Conservative half-widths of the hull's foundation from local Z=1 through Z=18.
    private static final int[] HULL = {5, 8, 9, 10, 10, 11, 11, 11, 11, 11, 11, 11, 10, 10, 9, 7, 4, 3};
    private static final int MOUTH = 10;

    public static void register() {
        Registry.register(Registries.STRUCTURE_TYPE, ID, TYPE);
        OrcafisPassagePiece.register();
    }

    OrcafisShoreNestStructure(Config config) { super(config); }

    @Override public StructureType<?> getType() { return TYPE; }

    @Override protected Optional<StructurePosition> getStructurePosition(Context context) {
        int sea = context.chunkGenerator().getSeaLevel();
        BlockPos center = context.chunkPos().getCenterAtY(sea);
        // Avoid terrain sampling for the overwhelming majority of region candidates, including /locate.
        if (!context.biomePredicate().test(OrcafisNestSite.biome(context, center))) return Optional.empty();
        int directions = OrcafisCoast.directions(context, center);
        if (directions == 0) return Optional.empty();
        OrcafisCoast coast = new OrcafisCoast(context);
        OrcafisNestSite site = coast.site;
        BlockRotation rotation = BlockRotation.random(context.random());
        for (int i = 0; i < 4; i++, rotation = rotation.rotate(BlockRotation.CLOCKWISE_90)) {
            Direction front = rotation.rotate(Direction.SOUTH);
            if ((directions & 1 << front.getHorizontal()) == 0) continue;
            Direction side = front.rotateYClockwise();
            boolean facesWater = false;
            for (int lateral : SIDESTEPS) {
                if (lateral != 0 && !facesWater) break;
                BlockPos line = center.offset(side, lateral);
                for (int shift : OFFSETS) {
                    BlockPos bank = line.offset(front, shift);
                    if (!dry(site, bank) || !dry(site, bank.offset(front, MOUTH))
                            || !site.column(bank.offset(front, OrcafisNest.SHALLOWS_DISTANCE)).getState(sea - 1).isOf(Blocks.WATER)) continue;
                    facesWater = true;
                    if (!coast.facesSea(bank, front)) continue;
                    BlockPos home = bank.up();
                    if (!context.biomePredicate().test(OrcafisNestSite.biome(context, home))) continue;
                    if (supported(site, bank, front, side) && coast.openSea(home, front, MOUTH)) {
                        return Optional.of(OrcafisNestSite.place(context, ID, GUARDIAN, home, rotation,
                                coast.passage(home, front, MOUTH, false)));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean dry(OrcafisNestSite site, BlockPos pos) {
        VerticalBlockSample column = site.column(pos);
        int sea = pos.getY();
        if (!column.getState(sea - 1).isOpaque() || !column.getState(sea - 2).isOpaque()) return false;
        for (int y = sea + 5; y <= sea + 11; y++) if (!column.getState(y).isAir()) return false;
        return true;
    }

    private static boolean supported(OrcafisNestSite site, BlockPos bank, Direction front, Direction side) {
        // Check the wider apron first, then the complete dry footprint, including the taper at the opening.
        for (int x = -8; x <= 8; x += 4) {
            if (!dry(site, bank.offset(side, x).offset(front, -9))) return false;
        }
        for (int z = -7; z <= MOUTH; z++) {
            BlockPos row = bank.offset(front, z);
            int width = HULL[z + 7];
            if (Math.abs(z) <= 3 && (!dry(site, row.offset(side, 13)) || !dry(site, row.offset(side, -13)))) return false;
            for (int x = -width; x <= width; x++) if (!dry(site, row.offset(side, x))) return false;
        }
        return true;
    }
}
