package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.BoughAttachments;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.RotationAxis;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ElytraFeatureRenderer.class)
abstract class BoughElytraOffsetMixin {
    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;push()V", shift = At.Shift.AFTER))
    private void ssca$wearable(MatrixStack matrices, VertexConsumerProvider buffers, int light, LivingEntity entity,
                               float angle, float distance, float delta, float progress, float yaw, float pitch, CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayerEntity player && BoughStance.isBough(player)) {
            if (!ssca$positionOnBack(matrices, player, distance, delta)) {
                BoughAttachments.applyWearable(matrices, player, EquipmentSlot.CHEST);
            }
        }
    }

    @Unique
    private static boolean ssca$positionOnBack(MatrixStack matrices, AbstractClientPlayerEntity player,
                                              float distance, float delta) {
        var form = FormRenderUtils.searchFirstRenderer(player, r -> r.realModel.AnimationSystem instanceof BoughAnimation);
        if (form == null) return false;
        var renderer = (PlayerEntityRenderer)MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(player);
        // The elytra feature can run before SSC draws this player, and the baked rig is shared.
        var frame = ((BoughAnimation)form.realModel.AnimationSystem).attachmentTransform(form, renderer, player,
                distance, delta, "UpBody");
        if (frame == null) return false;
        boolean feral = BoughStance.isFeral(player);
        boolean flying = player.isFallFlying();
        var anchor = frame.transformPosition(new Vector3f(0, 9, 7)).div(16);
        if (feral && !flying) anchor.y -= 1.25f / 16f;
        // Place the center between the two hinges on the bark, in SSC's model coordinates.
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        matrices.translate(0, -1.5, 0);
        if (LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) BoughAnimation.offsetFirstPersonBody(matrices, player);
        matrices.translate(anchor.x, anchor.y, anchor.z);
        var offset = BoughAttachments.find(player, EquipmentSlot.CHEST.getName(), player.getEquippedStack(EquipmentSlot.CHEST));
        if (offset != null) offset.apply(matrices);
        // Follow the upper back as the upright walk and sprint lean forward. Its resting dorsal angle is -23°.
        float dorsal = (float)Math.atan2(frame.m22(), frame.m21());
        float mountPitch = feral ? dorsal : dorsal + (float)Math.toRadians(23);
        // SSC's feral wings already sweep back when open. Lower their shared mount into the flight plane.
        if (feral && flying) mountPitch -= (float)Math.toRadians(45);
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(mountPitch));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        // The feature still adds two pixels behind the player, and its crouching wing pivot adds three down.
        float crouch = player.isInSneakingPose() && !player.isFallFlying() ? 3 / 16f : 0;
        matrices.translate(0, -crouch, -2 / 16f);
        return true;
    }
}
