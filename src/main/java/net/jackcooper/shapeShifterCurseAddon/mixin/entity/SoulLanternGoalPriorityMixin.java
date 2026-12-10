package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.ability.SoulLanternTaunt;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PrioritizedGoal.class)
abstract class SoulLanternGoalPriorityMixin implements SoulLanternTaunt.GoalPriority {
    @Unique private int ssca$lanternOffset;

    @Override public void ssca$lanternPriority(int offset) { ssca$lanternOffset = offset; }

    @ModifyReturnValue(method = "getPriority", at = @At("RETURN"))
    private int ssca$applyLanternPriority(int original) { return original + ssca$lanternOffset; }
}
