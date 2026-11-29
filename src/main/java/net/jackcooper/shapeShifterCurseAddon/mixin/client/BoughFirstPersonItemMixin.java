package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import net.onixary.shapeShifterCurseFabric.util.FeralRenderUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
abstract class BoughFirstPersonItemMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void ssca$showAttachedItem(AbstractClientPlayerEntity player, float delta, float pitch, Hand hand,
                                       float swing, ItemStack stack, float equip, MatrixStack matrices,
                                       VertexConsumerProvider buffers, int light, CallbackInfo ci) {
        if (BoughStance.isFeral(player) && LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)
                && !FeralRenderUtils.isFeralMouthItemBlackListed(stack)) ci.cancel();
    }
}
