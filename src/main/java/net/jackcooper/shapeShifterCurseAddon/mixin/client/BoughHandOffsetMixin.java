package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandBody;
import net.minecraft.entity.player.PlayerEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAttachments;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.ModelWithArms;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HeldItemFeatureRenderer.class)
abstract class BoughHandOffsetMixin {
    @WrapOperation(method = "renderItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/model/ModelWithArms;setArmAngle(Lnet/minecraft/util/Arm;Lnet/minecraft/client/util/math/MatrixStack;)V"))
    private void ssca$alignGrip(ModelWithArms model, Arm arm, MatrixStack matrices, Operation<Void> original,
                                @Local(argsOnly = true) LivingEntity entity) {
        if (!BoughAnimation.alignStandingGrip(matrices, entity, arm)) original.call(model, arm, matrices);
    }

    @WrapOperation(method = "renderItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void ssca$handOffset(HeldItemRenderer renderer, LivingEntity entity, ItemStack item, ModelTransformationMode mode,
                                 boolean left, MatrixStack matrices, VertexConsumerProvider buffers, int light, Operation<Void> draw) {
        if (entity.getVehicle() instanceof BrainFruitEntity
                || entity instanceof PlayerEntity player && SandBody.transitioning(player)) return;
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
