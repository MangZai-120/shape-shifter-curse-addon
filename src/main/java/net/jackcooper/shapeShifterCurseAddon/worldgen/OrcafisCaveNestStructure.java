package net.jackcooper.shapeShifterCurseAddon.worldgen;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

public final class OrcafisCaveNestStructure extends Structure {
    private static final Identifier ID = new Identifier("ssc_addon", "orcafis_cave_nest");
    private static final Codec<OrcafisCaveNestStructure> CODEC = createCodec(OrcafisCaveNestStructure::new);
    private static final StructureType<OrcafisCaveNestStructure> TYPE = () -> CODEC;
    // The guardian stands here in the template. The mouth of the cave faces local +Z.
    private static final BlockPos GUARDIAN = new BlockPos(11, 4, 10);
    private static final int EXIT = 13;

    public static void register() {
        Registry.register(Registries.STRUCTURE_TYPE, ID, TYPE);
    }

    private OrcafisCaveNestStructure(Config config) { super(config); }

    @Override public StructureType<?> getType() { return TYPE; }

    @Override protected Optional<StructurePosition> getStructurePosition(Context context) {
        // Only sample terrain noise in candidate chunks. Never load neighboring chunks to look for a cave.
        BlockPos center = context.chunkPos().getCenterAtY(0);
        VerticalBlockSample column = sample(context, center);
        int bottom = Math.max(context.world().getBottomY() + GUARDIAN.getY(), -30);
        boolean stoneCeiling = false;
        int clearance = 0;
        for (int y = context.world().getTopY() - 1; y >= bottom - 1; y--) {
            var state = column.getState(y);
            if (state.isAir()) {
                clearance++;
                continue;
            }
            if (stoneCeiling && clearance >= 11 && state.isOpaque() && y < 48) {
                BlockPos home = center.withY(y + 1);
                BlockRotation rotation = BlockRotation.random(context.random());
                for (int i = 0; i < 4; i++) {
                    if (opensIntoCave(context, home, rotation.rotate(Direction.SOUTH))) {
                        return Optional.of(placeNest(context, home, rotation));
                    }
                    rotation = rotation.rotate(BlockRotation.CLOCKWISE_90);
                }
            }
            stoneCeiling = state.isOpaque();
            clearance = 0;
        }
        return Optional.empty();
    }

    private static VerticalBlockSample sample(Context context, BlockPos pos) {
        return context.chunkGenerator().getColumnSample(pos.getX(), pos.getZ(), context.world(), context.noiseConfig());
    }

    private static boolean opensIntoCave(Context context, BlockPos home, Direction direction) {
        int y = home.getY();
        VerticalBlockSample outside = sample(context, home.offset(direction, EXIT));
        // Leave a rollable step at the edge and check that the opening continues past the template.
        for (int dy = 1; dy <= 4; dy++) if (!outside.getState(y + dy).isAir()) return false;
        int floor = y;
        while (floor > y - 2 && outside.getState(floor).isAir()) floor--;
        if (!outside.getState(floor).isOpaque()) return false;
        VerticalBlockSample beyond = sample(context, home.offset(direction, EXIT + 4));
        return beyond.getState(y + 1).isAir() && beyond.getState(y + 2).isAir() && beyond.getState(y + 3).isAir();
    }

    private static StructurePosition placeNest(Context context, BlockPos home, BlockRotation rotation) {
        return new StructurePosition(home, pieces -> {
            var templates = context.structureTemplateManager();
            var element = StructurePoolElement.ofSingle(ID.toString()).apply(StructurePool.Projection.RIGID);
            BlockPos origin = home.subtract(GUARDIAN.rotate(rotation));
            pieces.addPiece(new PoolStructurePiece(templates, element, origin, element.getGroundLevelDelta(),
                    rotation, element.getBoundingBox(templates, origin, rotation)));
        });
    }
}
