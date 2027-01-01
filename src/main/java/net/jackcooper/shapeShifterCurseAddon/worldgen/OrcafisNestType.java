package net.jackcooper.shapeShifterCurseAddon.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

// Connector beta.49 can leave a StructureType lambda's codec name unmapped on Forge.
final class OrcafisNestType<S extends Structure> implements StructureType<S> {
    private final Codec<S> codec;

    OrcafisNestType(Codec<S> codec) {
        this.codec = codec;
    }

    @Override
    public Codec<S> codec() {
        return codec;
    }
}
