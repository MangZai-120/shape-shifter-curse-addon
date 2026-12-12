package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.FigurineBoxModels;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemRenderer.class)
abstract class FigurineBoxHandMixin {
    // Select the model before vanilla applies its display transform, including on Sodium without Indium.
    @ModifyVariable(method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/render/model/BakedModel;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private BakedModel ssca$heldBox(BakedModel original, ItemStack stack, ModelTransformationMode mode,
                                    boolean leftHanded, MatrixStack matrices) {
        if (!stack.isOf(RegAddonItems.FIGURINE_BLIND_BOX)) return original;
        if (mode.isFirstPerson()) return FigurineBoxModels.inHand(mode, leftHanded, matrices);
        return mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND || mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND
                ? FigurineBoxModels.held() : original;
    }
}
