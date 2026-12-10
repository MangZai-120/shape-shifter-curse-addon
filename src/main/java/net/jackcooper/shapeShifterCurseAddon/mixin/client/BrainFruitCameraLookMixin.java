package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitCamera;
import net.minecraft.client.network.ClientPlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class BrainFruitCameraLookMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void ssca$lookFromFruit(double dx, double dy, CallbackInfo ci) {
        if ((Object)this instanceof ClientPlayerEntity player
                && (BrainFruitEntity.locksControls(player) || BrainFruitCamera.look(dx, dy))) ci.cancel();
    }
}
