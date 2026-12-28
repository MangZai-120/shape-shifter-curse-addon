package net.jackcooper.shapeShifterCurseAddon.worldgen;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.gen.chunk.AquiferSampler;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGeneratorSettings;
import net.minecraft.world.gen.chunk.ChunkNoiseSampler;
import net.minecraft.world.gen.chunk.NoiseChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import net.minecraft.world.gen.densityfunction.DensityFunctionTypes;
import net.minecraft.world.gen.structure.Structure.Context;
import net.minecraft.world.gen.structure.Structure.StructurePosition;

/** Column samples live for one placement attempt. No chunk requests, including across a template boundary. */
final class OrcafisNestSite {
    private final Context context;
    private final int firstY, lastY;
    private final ChunkGeneratorSettings settings;
    private final Long2ObjectOpenHashMap<VerticalBlockSample> columns = new Long2ObjectOpenHashMap<>();

    OrcafisNestSite(Context context, int firstY, int lastY) {
        this.context = context;
        this.firstY = firstY;
        this.lastY = lastY;
        settings = vanillaSettings(context);
    }

    // Only batch vanilla Overworld cells with the expected dimensions and fluid rules.
    // Other generators keep control of their own column samples and native height limits.
    private static ChunkGeneratorSettings vanillaSettings(Context context) {
        if (context.chunkGenerator().getClass() != NoiseChunkGenerator.class) return null;
        NoiseChunkGenerator noise = (NoiseChunkGenerator)context.chunkGenerator();
        if (!noise.matchesSettings(ChunkGeneratorSettings.OVERWORLD) || noise.getSeaLevel() != 63
                || context.world().getBottomY() != -64 || context.world().getTopY() != 320) return null;
        ChunkGeneratorSettings settings = noise.getSettings().value();
        var shape = settings.generationShapeConfig();
        return settings.defaultFluid() == Blocks.WATER.getDefaultState() && shape.minimumY() == -64 && shape.height() == 384
                && shape.horizontalCellBlockCount() == 4 && shape.verticalCellBlockCount() == 8 ? settings : null;
    }

    VerticalBlockSample column(BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        long key = ChunkPos.toLong(x, z);
        VerticalBlockSample result = columns.get(key);
        if (result != null) return result;
        if (settings == null) {
            result = context.chunkGenerator().getColumnSample(x, z, context.world(), context.noiseConfig());
            columns.put(key, result);
            return result;
        }
        new Cell(this, x & ~3, z & ~3).sample(this);
        return columns.get(key);
    }

    // Probe only at vanilla cell corners. A positive density overhead and non-positive
    // density at standing height are a cheap prefilter; the real air and roof checks follow.
    boolean possibleEntrance(BlockPos pos) {
        if (settings == null) return true;
        var density = context.noiseConfig().getNoiseRouter().finalDensity();
        return density.sample(new DensityFunction.UnblendedNoisePos(pos.getX(), 72, pos.getZ())) > 0
                && density.sample(new DensityFunction.UnblendedNoisePos(pos.getX(), 64, pos.getZ())) <= 0;
    }

    int searchStep() { return settings != null ? 8 : 16; }

    // Share the vanilla column sampler's interpolation across all sixteen adjacent columns.
    // Aquifers need full-height surface estimates. Only materialize the tested layers.
    private static final class Cell extends ChunkNoiseSampler {
        // No neighboring structure pieces participate in a vanilla column sample.
        private static final DensityFunctionTypes.Beardifying NO_STRUCTURES = new DensityFunctionTypes.Beardifying() {
            @Override public double sample(DensityFunction.NoisePos pos) { return 0; }
            @Override public double minValue() { return 0; }
            @Override public double maxValue() { return 0; }
        };
        private static final AquiferSampler.FluidLevel SEA = new AquiferSampler.FluidLevel(63, Blocks.WATER.getDefaultState());
        private static final AquiferSampler.FluidLevel LAVA = new AquiferSampler.FluidLevel(-54, Blocks.LAVA.getDefaultState());
        private final int x, z;

        Cell(OrcafisNestSite site, int x, int z) {
            super(1, site.context.noiseConfig(), x, z, site.settings.generationShapeConfig(),
                    NO_STRUCTURES, site.settings, (a, y, b) -> y < -54 ? LAVA : SEA, Blender.getNoBlending());
            this.x = x;
            this.z = z;
        }

        void sample(OrcafisNestSite site) {
            BlockState[][] states = new BlockState[16][site.lastY - site.firstY + 1];
            sampleStartDensity();
            sampleEndDensity(0);
            for (int y = site.lastY; y >= site.firstY; y--) {
                if (y == site.lastY || (y & 7) == 7) {
                    onSampledCellCorners((y - site.settings.generationShapeConfig().minimumY()) >> 3, 0);
                }
                interpolateY(y, (y & 7) / 8.0);
                for (int dx = 0; dx < 4; dx++) {
                    interpolateX(x + dx, dx / 4.0);
                    for (int dz = 0; dz < 4; dz++) {
                        interpolateZ(z + dz, dz / 4.0);
                        BlockState state = sampleBlockState();
                        states[dx * 4 + dz][y - site.firstY] = state == null ? site.settings.defaultBlock() : state;
                    }
                }
            }
            stopInterpolation();
            for (int i = 0; i < 16; i++) {
                site.columns.put(ChunkPos.toLong(x + i / 4, z + i % 4), new VerticalBlockSample(site.firstY, states[i]));
            }
        }
    }

    static RegistryEntry<Biome> biome(Context context, BlockPos pos) {
        return context.biomeSource().getBiome(BiomeCoords.fromBlock(pos.getX()), BiomeCoords.fromBlock(pos.getY()),
                BiomeCoords.fromBlock(pos.getZ()), context.noiseConfig().getMultiNoiseSampler());
    }

    static StructurePosition place(Context context, Identifier template, BlockPos guardian, BlockPos home,
                                   BlockRotation rotation, OrcafisPassagePiece passage) {
        // Both templates face local +Z. Anchor the actual guardian, including after 90° rotations.
        return new StructurePosition(home, pieces -> {
            var templates = context.structureTemplateManager();
            var element = StructurePoolElement.ofSingle(template.toString()).apply(StructurePool.Projection.RIGID);
            BlockPos origin = home.subtract(guardian.rotate(rotation));
            pieces.addPiece(new PoolStructurePiece(templates, element, origin, element.getGroundLevelDelta(),
                    rotation, element.getBoundingBox(templates, origin, rotation)));
            pieces.addPiece(passage);
        });
    }
}
