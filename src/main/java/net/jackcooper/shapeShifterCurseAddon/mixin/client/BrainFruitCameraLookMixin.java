package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.FruitGardenClient;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitCamera;
import net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView;
import net.minecraft.client.network.ClientPlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitView;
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
                && (OrcafisIncubation.active(player) && OrcafisIncubation.KEY.get(player).guardian() != null
                || FruitGardenClient.look(dx,dy) || BoughTransformView.watching() || BrainFruitView.look(dx, dy) || BrainFruitCamera.look(dx, dy))) ci.cancel();
    }
}
