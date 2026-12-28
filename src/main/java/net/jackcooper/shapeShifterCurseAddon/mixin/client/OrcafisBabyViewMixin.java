package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.OrcafisEggRenderer;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisNest;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.custom_ui.FormUpgradeScreen;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import net.onixary.shapeShifterCurseFabric.util.ClientUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
abstract class OrcafisBabyViewMixin {
    @Inject(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), cancellable = true)
    private void ssca$renderShell(AbstractClientPlayerEntity player, float yaw, float delta, MatrixStack matrices,
                                  VertexConsumerProvider buffers, int light, CallbackInfo ci) {
        if (!OrcafisIncubation.active(player)) return;
        OrcafisIncubation state = OrcafisIncubation.KEY.get(player);
        if (state.inJaws()) return;
        if (!state.held() && !state.carried()) OrcafisEggRenderer.draw(player, state, matrices, buffers, light, delta);
        ci.cancel();
    }

    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFF)V",
            at = @At("HEAD"), cancellable = true)
    private void ssca$alignPlayer(AbstractClientPlayerEntity player, MatrixStack matrices, float age,
                                         float bodyYaw, float delta, CallbackInfo ci) {
        if (player.isSleeping() && OrcafisBabyForm.is(player)) {
            Direction facing = player.getSleepingDirection();
            if (facing != null) {
                // Before SSC returns the calf to STANDING, vanilla offsets the sleeper by its eye height.
                if (player.isInPose(EntityPose.SLEEPING)) {
                    float shift = player.getEyeHeight(EntityPose.STANDING) - .1f;
                    matrices.translate(facing.getOffsetX() * shift, 0, facing.getOffsetZ() * shift);
                }
                // The bed anchors sleeping entities at 11/16. The quilt sits at 9/16.
                matrices.translate(0, -.125f, 0);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180 - facing.asRotation()));
                ci.cancel();
                return;
            }
        }
        if (player.getVehicle() instanceof PlayerEntity mount && OrcafisBabyForm.is(mount)) {
            OrcafisBabyAnimation.alignRider(player, mount, matrices, delta);
            return;
        }
        if (!OrcafisIncubation.active(player)) return;
        OrcafisIncubation captive = OrcafisIncubation.KEY.get(player);
        if (!captive.inJaws()) return;
        var mother = captive.guardian();
        if (mother == null) return;
        float tick = mother.motionTick(delta) - OrcafisNest.GRIP;
        float lift = MathHelper.clamp(tick / 6, 0, 1);
        lift *= lift * (3 - 2 * lift);
        float swallowed = MathHelper.clamp((tick - 6) / (OrcafisNest.GULP - OrcafisNest.GRIP - 6), 0, 1);
        float size = 1 - .93f * swallowed * swallowed;
        float yaw = MathHelper.lerpAngleDegrees(delta, mother.prevBodyYaw, mother.bodyYaw);
        Vec3d offset = mother.animatedMouth(delta).subtract(player.getLerpedPos(delta))
                .subtract(Vec3d.fromPolar(0, yaw).multiply(.14 + .24 * swallowed));
        // Pivot about the bite rather than the player's feet, even while the jaw rises and turns.
        matrices.translate(offset.x * lift, offset.y * lift, offset.z * lift);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-lift * (20 + 84 * swallowed)));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
        matrices.scale(size, size, size);
        matrices.translate(0, -1.16 * lift, 0);
    }

    // Leave room between the near plane and the shoulders, including the armor layer.
    @Inject(method = "scale(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;F)V",
            at = @At("TAIL"))
    private void ssca$firstPersonShoulders(AbstractClientPlayerEntity player, MatrixStack matrices, float delta, CallbackInfo ci) {
        // Fit the whole calf inside the attuner's fixed 100 x 130 preview, including worn armor.
        if (ClientUtils.isOpenInventoryScreen && MinecraftClient.getInstance().currentScreen instanceof FormUpgradeScreen
                && OrcafisBabyForm.is(player)) {
            matrices.scale(.52f, .52f, .52f);
            return;
        }
        if (LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player) && OrcafisBabyForm.is(player)) {
            // SSC rotates the feature pass 180 degrees about X after this hook.
            matrices.translate(0, 0, 1.49f);
        }
    }

    @ModifyReturnValue(method = "getPositionOffset(Lnet/minecraft/client/network/AbstractClientPlayerEntity;F)Lnet/minecraft/util/math/Vec3d;",
            at = @At("RETURN"))
    private Vec3d ssca$laidEggPosition(Vec3d original, AbstractClientPlayerEntity rider, float delta) {
        if (OrcafisIncubation.active(rider)) {
            Vec3d at = OrcafisIncubation.KEY.get(rider).laidAt();
            if (at != null) return at.subtract(rider.getLerpedPos(delta));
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
