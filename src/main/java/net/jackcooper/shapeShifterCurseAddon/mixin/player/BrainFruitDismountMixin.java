package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
abstract class BrainFruitDismountMixin {
    @Inject(method = "shouldDismount", at = @At("RETURN"), cancellable = true)
    private void ssca$leaveWhenUnfolded(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || !((Object)this instanceof ServerPlayerEntity player)
                || !(player.getVehicle() instanceof BrainFruitEntity fruit)) return;
        if (fruit.occupant() == BrainFruitOccupant.RESTING) fruit.startBirth(player, BrainFruitOccupant.BIRTH);
        if (fruit.occupant().locked()) cir.setReturnValue(false);
    }
}
