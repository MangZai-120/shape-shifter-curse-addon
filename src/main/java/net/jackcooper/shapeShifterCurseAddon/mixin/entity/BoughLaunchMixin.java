package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerWorld.class)
abstract class BoughLaunchMixin {
    @Inject(method = "spawnEntity", at = @At("HEAD"))
    private void ssca$rememberShot(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        var launch = BoughWeapons.currentLaunch();
        if (launch != null && entity instanceof ProjectileEntity projectile && projectile.getOwner() == launch.shooter()) {
            ((BoughWeapons.Shot)projectile).ssca$setWeaponHandling(launch.handling());
        }
    }
}
