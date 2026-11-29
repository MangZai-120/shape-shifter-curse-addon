package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughWoodFood;
import net.minecraft.block.BlockState;
import net.minecraft.block.CakeBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CakeBlock.class)
abstract class BoughCakeMixin {
    @Inject(method = "tryEat", at = @At("HEAD"), cancellable = true)
    private static void ssca$diet(WorldAccess world, BlockPos pos, BlockState state, PlayerEntity player,
                                  CallbackInfoReturnable<ActionResult> cir) {
        if (BoughWoodFood.appliesTo(player)) cir.setReturnValue(ActionResult.PASS);
    }
}
