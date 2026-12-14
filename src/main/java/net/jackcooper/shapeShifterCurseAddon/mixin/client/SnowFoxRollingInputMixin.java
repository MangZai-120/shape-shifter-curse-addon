package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.renderer.BatVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandClient;
import net.jackcooper.shapeShifterCurseAddon.client.SnowFoxEvolutionClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class SnowFoxRollingInputMixin {
    @Inject(method="tick",at=@At("TAIL"))
    private void ssca$steer(boolean slow,float multiplier,CallbackInfo ci) {
        if (BatVisuals.lockMovement((Input)(Object)this)) return;
        if (!SandClient.movement((Input)(Object)this)) SnowFoxEvolutionClient.movement((Input)(Object)this);
    }
}
