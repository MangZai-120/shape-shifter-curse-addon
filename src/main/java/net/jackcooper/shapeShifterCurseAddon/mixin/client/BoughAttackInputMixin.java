package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.BoughClient;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitCamera;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.util.hit.HitResult;

@Mixin(MinecraftClient.class)
abstract class BoughAttackInputMixin {
    @Shadow private int attackCooldown;

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void ssca$chooseFruitLanding(CallbackInfo ci) {
        if (BrainFruitEntity.locksControls(MinecraftClient.getInstance().player) || BrainFruitCamera.choose()) ci.cancel();
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void ssca$blockCameraMining(boolean breaking, CallbackInfo ci) {
        if (BrainFruitEntity.locksControls(MinecraftClient.getInstance().player) || BrainFruitCamera.controlling()) ci.cancel();
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void ssca$boughAttack(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (BrainFruitEntity.locksControls(MinecraftClient.getInstance().player) || BrainFruitCamera.controlling()) { cir.setReturnValue(false); return; }
        BoughClient.handAttackInput(client);
        if (attackCooldown <= 0 && BoughClient.blocksAttack(client)) cir.setReturnValue(false);
    }
    @Inject(method = "doAttack", at = @At("RETURN"))
    private void ssca$boughMissRecovery(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (client.player != null && BoughStance.hasTailAttack(client.player)
                && client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.MISS) {
            attackCooldown = 0;
        }
    }
}
