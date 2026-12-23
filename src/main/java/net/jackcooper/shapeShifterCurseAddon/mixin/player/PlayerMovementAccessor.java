package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerPlayNetworkHandler.class)
public interface PlayerMovementAccessor {
    @Accessor("movePacketsCount")
    int ssca$getMovePacketsCount();

    @Accessor("requestedTeleportId")
    int ssca$getRequestedTeleportId();
}
