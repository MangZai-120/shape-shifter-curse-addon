package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class PlayerMountMixin {
    // Vanilla sends passenger changes to trackers. A player does not track their own entity.
    @Inject(method = {"addPassenger", "removePassenger"}, at = @At("RETURN"))
    private void ssca$syncRider(Entity passenger, CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayerEntity mount && passenger instanceof PlayerEntity
                && (OrcafisBabyForm.is(mount) || FormUtils.isAdultDeer(FormUtils.getCurrentFormId(mount)))) {
            mount.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(mount));
        }
    }

    @Inject(method = "getMountedHeightOffset", at = @At("HEAD"), cancellable = true)
    private void ssca$backSeat(CallbackInfoReturnable<Double> cir) {
        if ((Object)this instanceof PlayerEntity mount && mount.getFirstPassenger() instanceof PlayerEntity
                && OrcafisBabyForm.is(mount)) {
            // Vanilla players sit at -0.35. Pehkui reads this method while calculating that offset.
            cir.setReturnValue(1.13);
        }
    }
}
