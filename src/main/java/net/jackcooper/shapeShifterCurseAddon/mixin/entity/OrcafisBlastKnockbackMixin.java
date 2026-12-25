package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.util.Knockback;
import net.minecraft.enchantment.ProtectionEnchantment;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProtectionEnchantment.class)
abstract class OrcafisBlastKnockbackMixin {
    // Vanilla and SSC calculate the blast impulse separately from damage and takeKnockback.
    @ModifyReturnValue(method = "transformExplosionKnockback", at = @At("RETURN"))
    private static double ssca$blastKnockback(double original, LivingEntity target, double strength) {
        return Knockback.immune(target) ? 0 : original;
    }
}
