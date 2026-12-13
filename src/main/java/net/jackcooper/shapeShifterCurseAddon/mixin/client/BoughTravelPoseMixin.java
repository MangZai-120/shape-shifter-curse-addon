package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.BoughDragRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
abstract class BoughTravelPoseMixin {
    @Inject(method = "scale(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;F)V",
            at = @At("TAIL"))
    private void ssca$scaleBoughModel(AbstractClientPlayerEntity player, MatrixStack matrices, float delta, CallbackInfo ci) {
        BoughAnimation.scaleModel(matrices, player, delta);
    }

    @Inject(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"), cancellable = true)
    private void ssca$beginPlayerPass(AbstractClientPlayerEntity player, float yaw, float delta, MatrixStack matrices,
                                      VertexConsumerProvider buffers, int light, CallbackInfo ci) {
        if (BoughDragRenderer.INSTANCE.render(player, delta, matrices, buffers, light)) {
            ci.cancel();
            return;
        }
        BoughAnimation.beginPlayerRender();
    }

    @Inject(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("RETURN"))
    private void ssca$endPlayerPass(CallbackInfo ci) { BoughAnimation.endPlayerRender(); }

    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;getRoll()I"),
            cancellable = true)
    private void ssca$glideInAuthoredPose(AbstractClientPlayerEntity player, MatrixStack matrices, float age,
                                          float bodyYaw, float delta, CallbackInfo ci) {
        if (!BoughStance.isBough(player) || player.isUsingRiptide()) return;
        // The superclass has applied body yaw. This rig already lies along the direction of flight.
        float ticks = player.getRoll() + delta;
        float blend = MathHelper.clamp(ticks * ticks / 100f, 0f, 1f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-player.getPitch(delta) * blend));
        var look = player.getRotationVec(delta);
        var velocity = player.lerpVelocity(delta);
        if (velocity.horizontalLengthSquared() > 1e-8 && look.horizontalLengthSquared() > 1e-8) {
            double cross = velocity.x * look.z - velocity.z * look.x;
            double dot = velocity.x * look.x + velocity.z * look.z;
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float)Math.atan2(cross, dot)));
        }
        ci.cancel();
    }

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
