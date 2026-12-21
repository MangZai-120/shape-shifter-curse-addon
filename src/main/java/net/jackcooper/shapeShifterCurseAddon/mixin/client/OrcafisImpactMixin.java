package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.OrcafisImpact;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class OrcafisImpactMixin {
    // Use vanilla's shared world and hand transform without changing the player's aim.
    @Inject(method = "tiltViewWhenHurt", at = @At("RETURN"))
    private void ssca$applyRushImpact(MatrixStack matrices, float delta, CallbackInfo ci) {
        OrcafisImpact.shake(matrices, delta);
    }
}
