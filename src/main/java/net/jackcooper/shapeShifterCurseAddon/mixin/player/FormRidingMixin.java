package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(ServerPlayerEntity.class)
abstract class FormRidingMixin {
    @Unique private UUID ssca$savedVehicle;

    @Inject(method = "readCustomDataFromNbt", at = @At("RETURN"))
    private void ssca$rememberSavedVehicle(NbtCompound nbt, CallbackInfo ci) {
        NbtCompound vehicle = nbt.getCompound("RootVehicle");
        ssca$savedVehicle = vehicle.containsUuid("Attach") ? vehicle.getUuid("Attach") : null;
    }

    @Inject(method = "startRiding(Lnet/minecraft/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void ssca$checkRider(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        // PlayerManager discards the entire saved vehicle if reattachment fails. Dismount on world tick instead.
        boolean restoring = force && vehicle.getUuid().equals(ssca$savedVehicle);
        ssca$savedVehicle = null;
        if (!restoring && FormUtils.cannotRide((ServerPlayerEntity) (Object) this)) cir.setReturnValue(false);
    }
}
