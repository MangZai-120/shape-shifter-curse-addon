package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.common.base.Suppliers;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BasicBakedModel;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** The item uses south. Only materialize another direction if a chunk actually requests it. */
final class FigurineBlockModel extends BasicBakedModel {
    private final Supplier<List<BakedQuad>> geometry;

    FigurineBlockModel(BakedModel plinth, List<BakedQuad> body, Direction facing) {
        super(plinth.getQuads(null, null, Random.create(0)), emptySides(), plinth.useAmbientOcclusion(),
                plinth.isSideLit(), true, plinth.getParticleSprite(), plinth.getTransformation(), ModelOverrideList.EMPTY);
        // Chunk builders can request the same facing concurrently. The supplier belongs to this reload.
        geometry = Suppliers.memoize(() -> {
            var result = new ArrayList<BakedQuad>(quads.size() + body.size());
            result.addAll(quads);
            if (facing == Direction.SOUTH) {
                result.addAll(body);
            } else {
                for (BakedQuad face : body) result.add(rotate(face, facing));
            }
            return List.copyOf(result);
        });
    }

    // Match the vanilla builder. FerriteCore 6.0.1 replaces entries during model construction.
    static Map<Direction, List<BakedQuad>> emptySides() {
        var sides = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (Direction side : Direction.values()) sides.put(side, List.of());
        return sides;
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, Random random) {
        return side == null ? geometry.get() : List.of();
    }

    private static BakedQuad rotate(BakedQuad source, Direction facing) {
        int[] data = source.getVertexData().clone();
        Direction side = source.getFace();
        int turns = facing.getHorizontal();
        if (side.getAxis().isHorizontal()) {
            side = Direction.fromHorizontal(side.getHorizontal() + turns);
        }
        for (int i = 0; i < data.length; i += 8) {
            // Clockwise around the block center. Keep UVs, winding and the packed vertex normals.
            float x = Float.intBitsToFloat(data[i]), z = Float.intBitsToFloat(data[i + 2]);
            int normal = data[i + 7];
            int nx = (byte)normal, nz = (byte)(normal >> 16);
            if (facing == Direction.NORTH) {
                data[i] = Float.floatToRawIntBits(1 - x);
                data[i + 2] = Float.floatToRawIntBits(1 - z);
                data[i + 7] = packNormal(normal, -nx, -nz);
            } else if (facing == Direction.WEST) {
                data[i + 2] = data[i];
                data[i] = Float.floatToRawIntBits(1 - z);
                data[i + 7] = packNormal(normal, -nz, nx);
            } else {
                data[i] = data[i + 2];
                data[i + 2] = Float.floatToRawIntBits(1 - x);
                data[i + 7] = packNormal(normal, nz, -nx);
            }
        }
        return new BakedQuad(data, source.getColorIndex(), side, source.getSprite(), source.hasShade());
    }

    private static int packNormal(int normal, int x, int z) {
        return (normal & 0xff00) | (x & 255) | ((z & 255) << 16);
    }
}
