package net.jackcooper.shapeShifterCurseAddon.mixin;

import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.ability.SoulFall;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.apace100.apoli.networking.ModPacketsC2S;
import io.github.apace100.apoli.power.Active;
import io.github.apace100.apoli.power.CooldownPower;
import net.minecraft.server.network.ServerPlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ModPacketsC2S.class)
public abstract class ControlledApoliUseMixin {
    /** Includes the queued server lambda, without depending on its compiler-generated name. */
    @WrapOperation(method = "*", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lio/github/apace100/apoli/power/Active;onUse()V"))
    private static void ssca$guardActiveDispatch(Active active, Operation<Void> original) {
        if (active instanceof AbilityUseGuard.PowerOwner owner) {
            var entity = owner.ssca$abilityOwner();
            if (AbilityUseGuard.blocked(entity)) return;
            if (entity instanceof ServerPlayerEntity player && SoulFall.silenced(player)
                    && (!(active instanceof CooldownPower power)
                    || !SkillCooldowns.isCasting(player, power.getType().getIdentifier().toString()))) return;
            if (entity instanceof ServerPlayerEntity player && TideSkills.guarding(player)
                    && active instanceof CooldownPower power && TideSkills.WATER_SPURT.equals(power.getType().getIdentifier())
                    && power.canUse()) TideSkills.lower(player);
        }
        original.call(active);
    }
}
