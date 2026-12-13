package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.TideInterception;
import net.jackcooper.shapeShifterCurseAddon.ability.WindFields;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerWorld.class)
abstract class BoughWorldGuardsMixin implements BoughStance.GuardWorld {
    @Unique private final BoughStance.Guards ssca$boughGuards = new BoughStance.Guards();

    @Override public BoughStance.Guards ssca$boughGuards() {
        return ssca$boughGuards;
    }

    @Inject(method = "tickEntity", at = @At("HEAD"), cancellable = true)
    private void ssca$cutCrossingProjectile(Entity entity, CallbackInfo ci) {
        if (!(entity instanceof ProjectileEntity shot)) return;
        ServerWorld world = (ServerWorld) (Object) this;
        if (TideInterception.intercept(world, shot) || WindFields.reflect(world, shot)
                || BoughStance.cutCrossingProjectile(world, ssca$boughGuards, shot)) ci.cancel();
    }
}
