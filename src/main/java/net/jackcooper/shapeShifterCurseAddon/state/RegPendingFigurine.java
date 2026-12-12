package net.jackcooper.shapeShifterCurseAddon.state;

import dev.onyxstudios.cca.api.v3.component.ComponentKey;
import dev.onyxstudios.cca.api.v3.component.ComponentRegistry;
import dev.onyxstudios.cca.api.v3.entity.EntityComponentFactoryRegistry;
import dev.onyxstudios.cca.api.v3.entity.EntityComponentInitializer;
import dev.onyxstudios.cca.api.v3.entity.RespawnCopyStrategy;
import net.minecraft.util.Identifier;

public final class RegPendingFigurine implements EntityComponentInitializer {
    static final ComponentKey<PendingFigurine> KEY = ComponentRegistry.getOrCreate(
            new Identifier("ssc_addon", "pending_figurine"), PendingFigurine.class);

    @Override public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.registerForPlayers(KEY, PendingFigurine::new, RespawnCopyStrategy.ALWAYS_COPY);
    }
}
