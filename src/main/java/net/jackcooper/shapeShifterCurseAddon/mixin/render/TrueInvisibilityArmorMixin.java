package net.jackcooper.shapeShifterCurseAddon.mixin.render;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorFeatureRenderer.class)
public class TrueInvisibilityArmorMixin {

	@Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
	private void ssca$hideWornArmor(MatrixStack matrixStack, VertexConsumerProvider vertexConsumerProvider, int i, LivingEntity livingEntity, float f, float g, float h, float j, float k, float l, CallbackInfo ci) {
		if (livingEntity.hasStatusEffect(SscAddon.TRUE_INVISIBILITY)
				|| livingEntity.hasStatusEffect(SscAddon.MIST_FORM)
				|| (livingEntity instanceof PlayerEntity player && BoughStance.isBough(player))) {
			ci.cancel();
		}
	}
}
