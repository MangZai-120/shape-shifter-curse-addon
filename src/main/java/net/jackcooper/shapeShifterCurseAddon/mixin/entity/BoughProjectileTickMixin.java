package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(ServerWorld.class)
abstract class BoughProjectileTickMixin implements BoughStance.GuardWorld {
    @Unique private final List<ServerPlayerEntity> ssca$boughDefenders = new ArrayList<>();

    @Override public List<ServerPlayerEntity> ssca$boughDefenders() { return ssca$boughDefenders; }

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
