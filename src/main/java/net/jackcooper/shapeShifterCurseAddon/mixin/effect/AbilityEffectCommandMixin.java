package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import net.jackcooper.shapeShifterCurseAddon.ability.PowerEffectCommands;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.command.EffectCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EffectCommand.class)
abstract class AbilityEffectCommandMixin {
    @ModifyArg(method = "executeGive", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z"))
    private static StatusEffectInstance ssca$markCommandDose(StatusEffectInstance dose) {
        return PowerEffectCommands.markDose(dose);
    }
}
