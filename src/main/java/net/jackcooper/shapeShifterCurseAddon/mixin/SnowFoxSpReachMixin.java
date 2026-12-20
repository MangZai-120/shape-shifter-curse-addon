package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.jamieswhiteshirt.reachentityattributes.ReachEntityAttributes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.compat.SnowFoxSpPerks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ReachEntityAttributes.class)
public abstract class SnowFoxSpReachMixin {
    // The library's reach attribute is an additive bonus, normally zero. Scale its complete
    // result once on both sides, rather than multiplying only that zero-valued attribute.
    @ModifyReturnValue(method = "getReachDistance", at = @At("RETURN"), remap = false)
    private static double ssca$elusivePaws(double original, LivingEntity entity, double baseReachDistance) {
        if (entity instanceof PlayerEntity player && SnowFoxSpPerks.hasElusivePaws(player)) {
            return original * 1.5;
        }
        return original;
    }
}
