package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAttachments;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ArmorFeatureRenderer.class)
abstract class BoughArmorOffsetMixin {
    @WrapOperation(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/feature/ArmorFeatureRenderer;renderArmor(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/EquipmentSlot;ILnet/minecraft/client/render/entity/model/BipedEntityModel;)V"))
    private void ssca$armorOffset(ArmorFeatureRenderer<?, ?, ?> renderer, MatrixStack matrices, VertexConsumerProvider buffers,
                                  LivingEntity entity, EquipmentSlot slot, int light, BipedEntityModel<?> model, Operation<Void> draw) {
        var offset = BoughAttachments.find(entity, slot.getName(), entity.getEquippedStack(slot));
        if (offset == null) {
            draw.call(renderer, matrices, buffers, entity, slot, light, model);
            return;
        }
        matrices.push();
        try {
            offset.applyToWearable(matrices, slot);
            draw.call(renderer, matrices, buffers, entity, slot, light, model);
        } finally {
            matrices.pop();
        }
    }
}
