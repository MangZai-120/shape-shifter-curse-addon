package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughAttunement;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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

    @ModifyReturnValue(method = "spawnEntity", at = @At("RETURN"))
    private boolean ssca$confirmShot(boolean spawned, Entity entity) {
        if (spawned && entity instanceof ProjectileEntity projectile) {
            var launch = BoughWeapons.currentLaunch();
            if (launch != null) BoughAttunement.launched(launch, projectile);
        }
        return spawned;
    }
}
