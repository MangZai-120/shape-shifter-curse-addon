package net.jackcooper.shapeShifterCurseAddon.mixin;

import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class BanishmentEntityMixin {
    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void ssca$phasePush(Entity other, CallbackInfo ci) {
        if (Banishment.separated((Entity) (Object) this, other)) ci.cancel();
    }

    @Inject(method = "startRiding(Lnet/minecraft/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void ssca$phaseMount(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (Banishment.separated((Entity) (Object) this, vehicle)) cir.setReturnValue(false);
    }
}
