package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughFire;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractFireBlock.class)
abstract class BoughFireContactMixin {
    // Fire blocks replenish the tick normally lost to the countdown. A held tick needs no refill.
    @WrapWithCondition(method = "onEntityCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setFireTicks(I)V"))
    private boolean ssca$replenishFire(Entity entity, int ticks) {
        return entity.getFireTicks() <= 0 || !(entity instanceof PlayerEntity player && BoughStance.isBough(player)
                && ((BoughFire.BurnClock)player).ssca$heldBurnTick());
    }
}
