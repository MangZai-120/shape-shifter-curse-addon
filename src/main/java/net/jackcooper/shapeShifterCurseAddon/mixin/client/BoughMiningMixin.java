package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientWorld.class)
abstract class BoughMiningMixin {
    // Hand swings also represent attacks and item use. Remote players have vanilla crack updates.
    @Inject(method = "setBlockBreakingInfo", at = @At("HEAD"))
    private void ssca$observeMining(int id, BlockPos pos, int progress, CallbackInfo ci) {
        if (((ClientWorld) (Object) this).getEntityById(id) instanceof OtherClientPlayerEntity player) {
            boolean mining = progress >= 0 && progress < 10;
            if (!OrcafisBabyAnimation.observeMining(player, mining, true))
                BoughAnimation.observeMining(player, mining);
        }
    }
}
