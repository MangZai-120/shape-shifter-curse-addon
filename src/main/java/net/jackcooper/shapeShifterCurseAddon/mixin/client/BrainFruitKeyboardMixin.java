package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitCamera;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class BrainFruitKeyboardMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void ssca$keepBodyInFruit(boolean slow, float factor, CallbackInfo ci) {
        BrainFruitCamera.suppressBodyInput((KeyboardInput)(Object)this);
    }
}
