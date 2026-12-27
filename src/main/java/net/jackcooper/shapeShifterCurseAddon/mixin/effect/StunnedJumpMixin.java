package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellChannelManager;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class StunnedJumpMixin {

	@Inject(method = "jump", at = @At("HEAD"), cancellable = true)
	private void onJump(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (SpellChannelManager.isImmobile(self) || FrozenControl.blocked(self)
				|| GrudgeVines.bound(self) || self.hasStatusEffect(RegAddonEffects.SAND_BOUND)
				|| self instanceof PlayerEntity player && (player.hasStatusEffect(SscAddon.STUN) || AbilityUseGuard.jumpLocked(player))) {
			ci.cancel();
		}
	}
}
