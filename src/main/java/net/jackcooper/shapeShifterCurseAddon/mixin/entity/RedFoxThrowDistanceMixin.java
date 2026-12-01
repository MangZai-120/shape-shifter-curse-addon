package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import io.github.apace100.apoli.component.PowerHolderComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.item.ThrowablePotionItem;
import net.minecraft.util.Identifier;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;

@Mixin(ThrowablePotionItem.class)
public class RedFoxThrowDistanceMixin {

	@Unique
	private static final Identifier RED_FOX_MANA_POWER = FormIdentifiers.FAMILIAR_FOX_MANA;

	@WrapOperation(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/thrown/PotionEntity;setVelocity(Lnet/minecraft/entity/Entity;FFFFF)V"), require = 0)
	private void modifyThrowVelocity(PotionEntity instance, Entity entity, float pitch, float yaw, float roll, float speed, float divergence, Operation<Void> original) {
		if (entity instanceof PlayerEntity player) {
			// Check if player has the specific power indicating Red Fox form
			boolean isRedFox = PowerHolderComponent.KEY.get(player).getPowers().stream()
					.anyMatch(power -> power.getType().getIdentifier().equals(RED_FOX_MANA_POWER));

			if (isRedFox) {
				speed *= 1.5F; // Increase by 50%
			}
		}
		original.call(instance, entity, pitch, yaw, roll, speed, divergence);
	}
}
