package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerType;
import net.jackcooper.shapeShifterCurseAddon.ability.DeerSkills;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.onixary.shapeShifterCurseFabric.additional_power.VirtualShieldPower;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = VirtualShieldPower.class, remap = false)
public abstract class CrownGuardBlockMixin extends Power {
    protected CrownGuardBlockMixin(PowerType<?> type, LivingEntity entity) {
        super(type, entity);
    }

    @Inject(method = "blockDamage", at = @At("RETURN"))
    private void ssca$antlerBlock(CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && entity instanceof ServerPlayerEntity player)
            DeerSkills.blocked(player, getType().getIdentifier());
    }
}
