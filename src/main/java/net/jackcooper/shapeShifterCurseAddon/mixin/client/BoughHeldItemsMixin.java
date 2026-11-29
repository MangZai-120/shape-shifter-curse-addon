package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import net.onixary.shapeShifterCurseFabric.features.MouthItemFeature;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import net.onixary.shapeShifterCurseFabric.util.FeralRenderUtils;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MouthItemFeature.class, remap = false)
abstract class BoughHeldItemsMixin {
    @Shadow @Final private HeldItemRenderer heldItemRenderer;

    // SSC normally skips this feature in the local FirstPersonModel body pass.
    // Our two sockets share the body's own offset, so they can render in that pass too.
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Ldev/tr7zw/firstperson/FirstPersonModelCore;isEnabled()Z"))
    private boolean ssca$skipLocalItems(boolean enabled) {
        var player = MinecraftClient.getInstance().player;
        return enabled && (player == null || !BoughStance.isFeral(player));
    }

    @Inject(method = "renderDefaultItemOnBack", at = @At("HEAD"), cancellable = true)
    private void ssca$boughBack(MatrixStack matrices, VertexConsumerProvider buffers, int light,
                                LivingEntity entity, ItemStack item, CallbackInfo ci) {
        if (ssca$draw(entity, item, matrices, buffers, light, false)) ci.cancel();
    }

    @Inject(method = "renderShieldOnBack", at = @At("HEAD"), cancellable = true)
    private void ssca$boughShield(MatrixStack matrices, VertexConsumerProvider buffers, int light,
                                  LivingEntity entity, ItemStack item, boolean left, CallbackInfo ci) {
        if (ssca$draw(entity, item, matrices, buffers, light, false)) ci.cancel();
    }

    @Inject(method = "renderItemInMouth", at = @At("HEAD"), cancellable = true)
    private void ssca$boughMouth(MatrixStack matrices, VertexConsumerProvider buffers, int light,
                                 LivingEntity entity, ItemStack item, float yaw, float pitch, CallbackInfo ci) {
        if (!FeralRenderUtils.isFeralMouthItemBlackListed(item)
                && ssca$draw(entity, item, matrices, buffers, light, true)) ci.cancel();
    }

    @Unique
    private boolean ssca$draw(LivingEntity entity, ItemStack item, MatrixStack matrices,
                              VertexConsumerProvider buffers, int light, boolean mouth) {
        if (!(entity instanceof AbstractClientPlayerEntity player) || !BoughStance.isFeral(player)) return false;
        var form = FormRenderUtils.searchFirstRenderer(player, r -> r.realModel.AnimationSystem instanceof BoughAnimation);
        if (form == null) return false;
        var client = MinecraftClient.getInstance();
        var renderer = (PlayerEntityRenderer) client.getEntityRenderDispatcher().getRenderer(player);
        float delta = client.getTickDelta();
        form.realModel.AnimationSystem.processAnimation(form, form.realModel, renderer, player,
                player.limbAnimator.getPos(delta), player.limbAnimator.getSpeed(delta), delta, player.age + delta, 0, 0);
        var socket = form.realModel.getCachedGeoBone(mouth ? "bough_mouth_item" : "bough_back_item");
        if (socket == null) return false;
        var transform = FormRenderUtils.computeModelMatrixStack(socket).peek().getPositionMatrix();
        Vector3f offset = transform.getTranslation(new Vector3f()).div(16f);
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        matrices.translate(0, -1.5, 0);
        if (LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) BoughAnimation.offsetFirstPersonBody(matrices, player);
        matrices.translate(offset.x, offset.y, offset.z);
        matrices.multiply(transform.getUnnormalizedRotation(new Quaternionf()).normalize());
        float size = mouth ? 1.25f : 0.8f;
        matrices.scale(size, size, size);
        if (mouth) {
            matrices.translate(1 / 16f, -2 / 16f, 1 / 16f);
            // Turn the flat blade around its long axis so its edge and hilt remain readable.
            matrices.multiply(new Quaternionf().rotationAxis((float) Math.toRadians(42), 0.7071068f, 0.7071068f, 0));
        }
        var offsetSetting = net.jackcooper.shapeShifterCurseAddon.client.BoughAttachments.find(player,
                item == player.getMainHandStack() ? "mainhand" : "offhand", item);
        if (offsetSetting != null) offsetSetting.apply(matrices);
        heldItemRenderer.renderItem(player, item, mouth ? ModelTransformationMode.GROUND : ModelTransformationMode.FIXED,
                false, matrices, buffers, light);
        matrices.pop();
        return true;
    }
}
