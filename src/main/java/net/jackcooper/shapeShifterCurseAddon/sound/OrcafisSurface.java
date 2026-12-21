package net.jackcooper.shapeShifterCurseAddon.sound;

import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Sliding contact follows the exposed surface, including thin coverings and modded sound groups. */
public enum OrcafisSurface {
    GRASS(true), WOOD, STONE, METAL, CRYSTAL, GLASS, ICE, SAND, GRAVEL, SOIL, WOOL, SNOW, MUD,
    DIAMOND, STONE_BLOCK;

    public final SoundEvent slide;
    public final SoundEvent glide;

    OrcafisSurface() { this(false); }

    OrcafisSurface(boolean original) {
        // Keep the original grass event IDs for resource packs.
        String key = original ? "" : "." + name().toLowerCase(Locale.ROOT);
        slide = SoundEvent.of(new Identifier("ssc_addon", "orcafis_baby.slide" + key), 12f);
        glide = SoundEvent.of(new Identifier("ssc_addon", "orcafis_baby.glide" + key), 22f);
    }

    public static OrcafisSurface of(BlockState state) {
        if (state.isOf(Blocks.GRASS_BLOCK)) return GRASS;
        if (state.isOf(Blocks.DIAMOND_BLOCK)) return DIAMOND;
        if (state.isOf(Blocks.STONE)) return STONE_BLOCK;
        BlockSoundGroup group = state.getSoundGroup();
        if (state.isIn(BlockTags.ICE)) return ICE;
        if (state.isIn(BlockTags.SNOW) || group == BlockSoundGroup.SNOW || group == BlockSoundGroup.POWDER_SNOW) return SNOW;
        if (state.isIn(BlockTags.WOOL_CARPETS) || state.isIn(BlockTags.WOOL) || group == BlockSoundGroup.WOOL
                || group == BlockSoundGroup.MOSS_CARPET || group == BlockSoundGroup.MOSS_BLOCK) return WOOL;
        if (state.isOf(Blocks.EMERALD_BLOCK)
                || state.isIn(BlockTags.CRYSTAL_SOUND_BLOCKS) || group == BlockSoundGroup.AMETHYST_BLOCK
                || group == BlockSoundGroup.AMETHYST_CLUSTER) return CRYSTAL;
        if (group == BlockSoundGroup.GLASS) return GLASS;
        if (group == BlockSoundGroup.METAL || group == BlockSoundGroup.COPPER || group == BlockSoundGroup.ANVIL
                || group == BlockSoundGroup.NETHERITE || group == BlockSoundGroup.CHAIN
                || group == BlockSoundGroup.LANTERN || group == BlockSoundGroup.ANCIENT_DEBRIS) return METAL;
        if (group == BlockSoundGroup.WOOD || group == BlockSoundGroup.NETHER_WOOD || group == BlockSoundGroup.NETHER_STEM
                || group == BlockSoundGroup.BAMBOO_WOOD || group == BlockSoundGroup.CHERRY_WOOD
                || group == BlockSoundGroup.SCAFFOLDING || group == BlockSoundGroup.LADDER
                || group == BlockSoundGroup.CHISELED_BOOKSHELF || state.isIn(BlockTags.PLANKS)
                || state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.WOODEN_SLABS)
                || state.isIn(BlockTags.WOODEN_STAIRS)) return WOOD;
        if (state.isIn(BlockTags.SAND) || group == BlockSoundGroup.SAND || group == BlockSoundGroup.SOUL_SAND
                || group == BlockSoundGroup.SUSPICIOUS_SAND) return SAND;
        if (group == BlockSoundGroup.MUD || group == BlockSoundGroup.MUDDY_MANGROVE_ROOTS
                || group == BlockSoundGroup.SLIME || group == BlockSoundGroup.HONEY || group == BlockSoundGroup.WET_GRASS) return MUD;
        if (state.isOf(Blocks.GRAVEL) || group == BlockSoundGroup.SUSPICIOUS_GRAVEL) return GRAVEL;
        if (state.isIn(BlockTags.DIRT) || group == BlockSoundGroup.GRAVEL || group == BlockSoundGroup.ROOTED_DIRT
                || group == BlockSoundGroup.SOUL_SOIL || group == BlockSoundGroup.PACKED_MUD
                || group == BlockSoundGroup.GRASS || state.isIn(BlockTags.SHOVEL_MINEABLE)) return SOIL;
        return STONE;
    }
}
