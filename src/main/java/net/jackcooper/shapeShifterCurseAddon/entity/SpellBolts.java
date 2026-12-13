package net.jackcooper.shapeShifterCurseAddon.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class SpellBolts {
    public static final EntityType<ReturningMoonEntity> RETURNING_MOON = type(ReturningMoonEntity::new, .5f);
    public static final EntityType<LightEaterEntity> LIGHT_EATER = type(LightEaterEntity::new, .3f);

    private SpellBolts() {}

    private static <T extends ProjectileEntity> EntityType<T> type(EntityType.EntityFactory<T> factory, float size) {
        return FabricEntityTypeBuilder.create(SpawnGroup.MISC, factory)
                .dimensions(EntityDimensions.fixed(size, size)).disableSummon()
                .trackRangeChunks(8).trackedUpdateRate(1).forceTrackedVelocityUpdates(true).build();
    }

    public static void register() {
        Registry.register(Registries.ENTITY_TYPE, new Identifier("ssc_addon", "spell_returning_moon"), RETURNING_MOON);
        Registry.register(Registries.ENTITY_TYPE, new Identifier("ssc_addon", "spell_light_eater"), LIGHT_EATER);
    }
}
