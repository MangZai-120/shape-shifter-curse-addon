package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitKillSelection;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.command.EntitySelectorOptions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntitySelectorOptions.class)
abstract class BrainFruitSelectorMixin {
    // Apply the parsed type predicate before vanilla sorting, limit and result feedback.
    @ModifyReturnValue(method = "method_9919", at = @At("RETURN"), remap = false)
    private static boolean ssca$excludeBrainFruit(boolean matches, EntityType<?> type, boolean negated, Entity entity) {
        return matches && !(negated && type == EntityType.PLAYER && entity instanceof BrainFruitEntity
                && BrainFruitKillSelection.active());
    }
}
