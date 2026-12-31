package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.DeerSkills;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.onixary.shapeShifterCurseFabric.additional_power.AdditionalPowers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AdditionalPowers.class, remap = false)
public abstract class CrownGuardReleaseMixin {
    // SSC 1.10.3+ sends an explicit release before clearing the held power. Older builds have no deer.
    @Inject(method = "releaseAntlerBlock", at = @At("HEAD"), require = 0)
    private static void ssca$lower(PlayerEntity player, CallbackInfo ci) {
        if (player instanceof ServerPlayerEntity server) DeerSkills.lower(server);
    }
}
