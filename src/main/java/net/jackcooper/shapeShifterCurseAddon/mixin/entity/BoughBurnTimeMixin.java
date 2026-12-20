package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughFire;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class BoughBurnTimeMixin implements BoughFire.BurnClock {
    @Unique private boolean ssca$halfBurnTick;

    @Override public boolean ssca$heldBurnTick() { return ssca$halfBurnTick; }

    // Slow the countdown itself so fire aspect, lava and spells that set raw ticks all last twice as long.
    @ModifyArg(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setFireTicks(I)V", ordinal = 1))
    private int ssca$countBurnTick(int next) {
        if (!((Object)this instanceof PlayerEntity player) || !BoughStance.isBough(player)) return next;
        ssca$halfBurnTick = !ssca$halfBurnTick;
        return ssca$halfBurnTick ? next + 1 : next;
    }

    // Vanilla applies damage every 20 ticks. Use elapsed world ticks for this single modulo check.
    @ModifyExpressionValue(method = "baseTick", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;fireTicks:I", opcode = Opcodes.GETFIELD),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;extinguish()V", ordinal = 1),
                    to = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isInLava()Z", ordinal = 0)))
    private int ssca$burnDamageClock(int ticks) {
        return (Object)this instanceof PlayerEntity player && BoughStance.isBough(player)
                ? ticks * 2 - (ssca$halfBurnTick ? 1 : 0) : ticks;
    }

    @Inject(method = "setFireTicks", at = @At("HEAD"))
    private void ssca$resetHalfTick(int ticks, CallbackInfo ci) {
        if (ticks <= 0) ssca$halfBurnTick = false;
    }
}
