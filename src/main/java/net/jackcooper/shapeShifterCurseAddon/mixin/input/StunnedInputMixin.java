package net.jackcooper.shapeShifterCurseAddon.mixin.input;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.BatVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.StompVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandClient;
import net.jackcooper.shapeShifterCurseAddon.client.TideClient;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class StunnedInputMixin {

	@Shadow public ClientPlayerEntity player;

	@Unique
	private boolean ssca$blocksHandActions() {
		return player != null && (GrudgeVines.bound(player) || TideClient.holdingShield() || SandClient.buried(player) || BatVisuals.active(player)
				|| StompVisuals.locked(player) || player.hasStatusEffect(SscAddon.STUN)
				|| FrozenControl.blocked(player) || player.hasStatusEffect(SscAddon.SHEEP_FORM));
	}

	@Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
	private void onDoAttack(CallbackInfoReturnable<Boolean> cir) {
		if (ssca$blocksHandActions()) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
	private void onDoItemUse(CallbackInfo ci) {
		if (ssca$blocksHandActions()) {
			ci.cancel();
		}
	}

	@Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
	private void onHandleBlockBreaking(boolean breaking, CallbackInfo ci) {
		if (breaking && ssca$blocksHandActions()) {
			ci.cancel();
		}
	}
}
