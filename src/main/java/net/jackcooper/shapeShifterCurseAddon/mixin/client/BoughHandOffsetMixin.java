package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAttachments;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemFeatureRenderer.class)
abstract class BoughHandOffsetMixin {
    @Inject(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;push()V", shift = At.Shift.AFTER))
    private void ssca$alignHeldItem(LivingEntity entity, ItemStack item, ModelTransformationMode mode, Arm arm,
                                    MatrixStack matrices, VertexConsumerProvider buffers, int light, CallbackInfo ci) {
        BoughAnimation.alignStandingHeldItem(matrices, entity);
        if (ssca$usesVanillaWeaponArms(entity)) BoughAnimation.alignWeaponShoulders(matrices);
    }

    @WrapOperation(method = "renderItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void ssca$handOffset(HeldItemRenderer renderer, LivingEntity entity, ItemStack item, ModelTransformationMode mode,
                                 boolean left, MatrixStack matrices, VertexConsumerProvider buffers, int light, Operation<Void> draw) {
        if (!ssca$usesVanillaWeaponArms(entity)) {
            boolean main = (entity.getMainArm() == Arm.LEFT) == left;
            var offset = BoughAttachments.find(entity, main ? "mainhand" : "offhand", item);
            if (offset != null) offset.apply(matrices);
        }
        draw.call(renderer, entity, item, mode, left, matrices, buffers, light);
    }

    @Unique
    private boolean ssca$usesVanillaWeaponArms(LivingEntity entity) {
        var model = ((HeldItemFeatureRenderer<?, ?>) (Object) this).getContextModel();
        return BoughAnimation.usesVanillaWeaponArms(entity, model);
    }
}
