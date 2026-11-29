package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
abstract class BoughSwimmingPoseMixin {
    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;isTouchingWater()Z"),
            cancellable = true)
    private void ssca$swimInAuthoredPose(AbstractClientPlayerEntity player, MatrixStack matrices, float age,
                                          float bodyYaw, float delta, CallbackInfo ci) {
        if (!player.isTouchingWater() || !BoughStance.isBough(player)) return;
        // The BB swim cycle already lies horizontally. Retain body yaw and incline with the dive.
        float lean = player.getLeaningPitch(delta);
        matrices.translate(0, -0.55 * lean, 0);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-player.getPitch(delta) * lean));
        ci.cancel();
    }
}
