package net.jackcooper.shapeShifterCurseAddon.mixin.input;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl;
import net.jackcooper.shapeShifterCurseAddon.client.BoughClient;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitCamera;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitView;
import net.jackcooper.shapeShifterCurseAddon.client.TideClient;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.BatVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandClient;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.StompVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class StunnedInputMixin {
    @Shadow public ClientPlayerEntity player;
    @Shadow public int attackCooldown;

    @Unique
    private boolean ssca$blocksHandActions() {
        return player != null && (GrudgeVines.bound(player) || TideClient.holdingShield() || SandClient.buried(player)
                || BatVisuals.active(player) || StompVisuals.locked(player) || player.hasStatusEffect(SscAddon.STUN)
                || FrozenControl.blocked(player) || player.hasStatusEffect(SscAddon.SHEEP_FORM));
    }

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void ssca$checkItemUse(CallbackInfo ci) {
        if (BrainFruitView.watching() || BrainFruitCamera.choose() || ssca$blocksHandActions()) ci.cancel();
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void ssca$checkMining(boolean breaking, CallbackInfo ci) {
        // 松键时仍要处理相机接管，普通控制锁只阻止正在挖掘的输入。
        if (BrainFruitView.watching() || BrainFruitCamera.controlling() || (breaking && ssca$blocksHandActions())) {
            ci.cancel();
        }
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void ssca$checkAttack(CallbackInfoReturnable<Boolean> cir) {
        if (BrainFruitView.watching() || BrainFruitCamera.controlling()) {
            cir.setReturnValue(false);
            return;
        }
        MinecraftClient client = (MinecraftClient) (Object) this;
        BoughClient.handAttackInput(client);
        if ((attackCooldown <= 0 && BoughClient.blocksAttack(client)) || ssca$blocksHandActions()) {
            cir.setReturnValue(false);
        }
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
