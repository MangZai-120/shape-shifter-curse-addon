package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerWorld.class)
abstract class BoughProjectileTickMixin {
    // Cancel the concrete projectile tick before potions, pearls or fireballs can apply an impact.
    @Inject(method = "tickEntity", at = @At("HEAD"), cancellable = true)
    private void ssca$boughIntercept(Entity entity, CallbackInfo ci) {
        if (entity instanceof ProjectileEntity projectile && BoughStance.intercept((ServerWorld) (Object) this, projectile)) ci.cancel();
    }

    @Inject(method = "tickPassenger", at = @At("HEAD"), cancellable = true)
    private void ssca$boughInterceptPassenger(Entity vehicle, Entity passenger, CallbackInfo ci) {
        if (passenger.getVehicle() == vehicle && passenger instanceof ProjectileEntity projectile
                && BoughStance.intercept((ServerWorld) (Object) this, projectile)) ci.cancel();
    }
}
