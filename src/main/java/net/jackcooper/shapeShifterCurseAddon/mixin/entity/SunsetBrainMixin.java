package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaSunset;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.Memory;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Piglins and other Brain users acquire attack targets without calling MobEntity.setTarget. */
@Mixin(Brain.class)
abstract class SunsetBrainMixin implements MancianimaSunset.BlindedBrain {
    @Unique private boolean ssca$sunset;

    @Override
    public void ssca$setSunset(boolean active) {
        ssca$sunset = active;
    }

    @ModifyVariable(method = "setMemory", at = @At("HEAD"), argsOnly = true)
    private Optional<? extends Memory<?>> ssca$blockSunsetAggro(Optional<? extends Memory<?>> value,
            @Local(argsOnly = true) MemoryModuleType<?> type) {
        return ssca$sunset && value.isPresent() && MancianimaSunset.blocksMemory(type) ? Optional.empty() : value;
    }
}
