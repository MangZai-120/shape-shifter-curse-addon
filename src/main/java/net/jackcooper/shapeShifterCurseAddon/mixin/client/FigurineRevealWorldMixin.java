package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.FigurineRevealFocus;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class FigurineRevealWorldMixin {
    // WorldRenderEvents ends before Iris and the vanilla post processor finish the world frame.
    @Inject(method = "render(FJZ)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gl/Framebuffer;beginWrite(Z)V"))
    private void ssca$focusOnFigurine(float delta, long startTime, boolean tick, CallbackInfo ci) {
        FigurineRevealFocus.afterWorld(delta);
    }
}
