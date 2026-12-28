package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisPartEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPlayNetworkHandler.class)
abstract class OrcafisEggRideHintMixin {
    // Vanilla uses the previous passenger check solely to show and narrate the Shift hint on boarding.
    @WrapOperation(method = "onEntityPassengersSet", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;hasPassengerDeep(Lnet/minecraft/entity/Entity;)Z"))
    private boolean ssca$skipEggDismountHint(Entity vehicle, Entity rider, Operation<Boolean> original) {
        return vehicle instanceof OrcafisPartEntity && rider instanceof PlayerEntity player && OrcafisIncubation.active(player)
                || original.call(vehicle, rider);
    }
}
