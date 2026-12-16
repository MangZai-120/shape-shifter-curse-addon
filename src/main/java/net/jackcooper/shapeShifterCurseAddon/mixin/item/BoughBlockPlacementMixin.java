package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class BoughBlockPlacementMixin {
    // UseBlockCallback precedes both container interaction and placement checks. The game
    // event is emitted after placement succeeds, before decrementing even the last block.
    @Inject(method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;emitGameEvent(Lnet/minecraft/world/event/GameEvent;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/event/GameEvent$Emitter;)V"))
    private void ssca$placeWithTail(ItemPlacementContext context, CallbackInfoReturnable<ActionResult> cir) {
        if (context.getHand() == Hand.MAIN_HAND && context.getPlayer() instanceof ServerPlayerEntity player
                && context.getStack() == player.getMainHandStack()) {
            BoughStance.sendBlockWork(player);
        }
    }
}
