package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
abstract class OrcafisBabyViewMixin {
    // Leave room between the near plane and the shoulders, including the armor layer.
    @Inject(method = "scale(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;F)V",
            at = @At("TAIL"))
    private void ssca$firstPersonShoulders(AbstractClientPlayerEntity player, MatrixStack matrices, float delta, CallbackInfo ci) {
        if (LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player) && OrcafisBabyForm.is(player)) {
            // SSC rotates the feature pass 180 degrees about X after this hook.
            matrices.translate(0, 0, 1.49f);
        }
    }

    @ModifyReturnValue(method = "getPositionOffset(Lnet/minecraft/client/network/AbstractClientPlayerEntity;F)Lnet/minecraft/util/math/Vec3d;",
            at = @At("RETURN"))
    private Vec3d ssca$rideOrcafis(Vec3d original, AbstractClientPlayerEntity rider, float delta) {
        if (rider.getVehicle() instanceof PlayerEntity mount && OrcafisBabyForm.is(mount)) {
            return original.add(OrcafisBabyAnimation.riderOffset(rider, mount, delta));
        }
        return original;
    }

    // 飞行和游泳的动画都已经水平展开。保留原版算出的身体朝向，省掉二次卧倒。
    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFF)V",
            at = {
                    @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;getRoll()I"),
                    @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;isTouchingWater()Z")
            }, cancellable = true)
    private void ssca$levelOrcafis(AbstractClientPlayerEntity player, MatrixStack matrices, float age,
                                   float bodyYaw, float delta, CallbackInfo ci) {
        if (!OrcafisBabyForm.is(player) || player.isUsingRiptide()) return;
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-OrcafisBabyAnimation.travelPitch(player, delta)));
        ci.cancel();
    }
}
