package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.BoughClient;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
abstract class BoughAttackInputMixin {
    @Shadow private int attackCooldown;

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void ssca$boughAttack(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        BoughClient.handAttackInput(client);
        if (attackCooldown <= 0 && BoughClient.blocksAttack(client)) cir.setReturnValue(false);
    }
    @Inject(method = "doAttack", at = @At("RETURN"))
    private void ssca$boughMissRecovery(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (client.player != null && net.jackcooper.shapeShifterCurseAddon.ability.BoughStance.hasTailAttack(client.player)
                && client.crosshairTarget != null && client.crosshairTarget.getType() == net.minecraft.util.hit.HitResult.Type.MISS) {
            attackCooldown = 0;
        }
    }
}
