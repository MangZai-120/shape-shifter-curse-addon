package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisPlacement;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import net.onixary.shapeShifterCurseFabric.features.MouthItemFeature;
import net.onixary.shapeShifterCurseFabric.util.FeralRenderUtils;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MouthItemFeature.class, remap = false)
abstract class OrcafisBabyHeldItemsMixin {
    @Shadow @Final private HeldItemRenderer heldItemRenderer;

    @Inject(method = "renderItemInMouth", at = @At("HEAD"), cancellable = true)
    private void ssca$orcaJaw(MatrixStack matrices, VertexConsumerProvider buffers, int light, LivingEntity entity,
                              ItemStack stack, float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity player) || !OrcafisBabyForm.is(player)) return;
        if (player.isSleeping() || OrcafisBabyAnimation.placement(player, Hand.MAIN_HAND) != null) {
            ci.cancel();
            return;
        }
        if (FeralRenderUtils.isFeralMouthItemBlackListed(stack)) return;
        float delta = MinecraftClient.getInstance().getTickDelta();
        Matrix4f head = OrcafisBabyAnimation.attachment(player, delta, "Head");
        Matrix4f jaw = OrcafisBabyAnimation.attachment(player, delta, "mouth");
        if (head == null || jaw == null) return;
        ssca$mount(matrices, head, OrcafisBabyAnimation.muzzle(head, jaw));
        OrcafisBabyAnimation.orientMouthItem(player, matrices);
        heldItemRenderer.renderItem(player, stack, ModelTransformationMode.GROUND, false, matrices, buffers, light);
        matrices.pop();
        ci.cancel();
    }

    @Inject(method = "renderDefaultItemOnBack", at = @At("HEAD"), cancellable = true)
    private void ssca$orcaBack(MatrixStack matrices, VertexConsumerProvider buffers, int light, LivingEntity entity,
                               ItemStack stack, CallbackInfo ci) {
        OrcafisPlacement place = entity instanceof PlayerEntity player ? OrcafisBabyAnimation.placement(player, Hand.OFF_HAND) : null;
        if (place != null && place.delivering()) {
            ci.cancel();
            return;
        }
        ssca$orcaFlank(matrices, buffers, light, entity, stack, false, ci);
    }

    @Inject(method = "renderShieldOnBack", at = @At("HEAD"), cancellable = true)
    private void ssca$orcaShield(MatrixStack matrices, VertexConsumerProvider buffers, int light, LivingEntity entity,
                                 ItemStack stack, boolean left, CallbackInfo ci) {
        ssca$orcaFlank(matrices, buffers, light, entity, stack, left, ci);
    }

    @Unique
    private void ssca$orcaFlank(MatrixStack matrices, VertexConsumerProvider buffers, int light, LivingEntity entity,
                                ItemStack stack, boolean main, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity player) || !OrcafisBabyForm.is(player)) return;
        if (player.isSleeping()) {
            ci.cancel();
            return;
        }
        Matrix4f back = OrcafisBabyAnimation.attachment(player, MinecraftClient.getInstance().getTickDelta(), "upbody");
        if (back == null) return;
        // 贴在背鳍两侧，给骑乘者留出中央位置。双持盾时两侧分开。
        float side = main ? 1 : -1;
        boolean shield = stack.getItem() instanceof ShieldItem;
        float offset = shield ? 9.65f : 10.75f;
        ssca$mount(matrices, back, back.transformPosition(1 + side * offset, 3, -6, new Vector3f()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90 * side));
        if (shield) {
            // 原版盾牌的 FIXED 变换将板面放在负 Z 侧，转向外侧使把手贴身。
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
            matrices.scale(1.15f, 1.15f, 1.15f);
        } else {
            matrices.scale(1.5f, 1.5f, 1.5f);
            matrices.translate(0, -.1875f, 0);
        }
        heldItemRenderer.renderItem(player, stack, shield ? ModelTransformationMode.FIXED : ModelTransformationMode.GROUND,
                false, matrices, buffers, light);
        matrices.pop();
        ci.cancel();
    }

    @Unique
    private static void ssca$mount(MatrixStack matrices, Matrix4f frame, Vector3f anchor) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        matrices.translate(anchor.x / 16f, anchor.y / 16f - 1.5, anchor.z / 16f);
        matrices.multiply(frame.getUnnormalizedRotation(new Quaternionf()).normalize());
    }
}
