package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import io.github.apace100.apoli.power.StatusEffectPower;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.minecraft.entity.effect.StatusEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Consumer;

@Mixin(value = StatusEffectPower.class, remap = false)
abstract class ApoliStatusEffectPowerMixin {
    @ModifyArg(method = "applyEffects", at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;forEach(Ljava/util/function/Consumer;)V"))
    private Consumer<StatusEffectInstance> ssca$markPowerDose(Consumer<StatusEffectInstance> apply) {
        return dose -> apply.accept(BoughEffectLayers.fromAbility(dose));
    }
}
