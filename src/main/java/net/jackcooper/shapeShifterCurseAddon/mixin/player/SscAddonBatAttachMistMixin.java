package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import net.jackcooper.shapeShifterCurseAddon.ability.BatSkills;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.onixary.shapeShifterCurseFabric.additional_power.BatBlockAttachPower;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 贴墙与化雾、猎坠、血蚀弹的位置控制互斥。 */
@Mixin(BatBlockAttachPower.class)
public class SscAddonBatAttachMistMixin {

    // require = 0：目标是主包类，主包更新改 tryAttach 签名时静默失效（血雾期可贴墙）而非崩游戏。
    @Inject(method = "tryAttach", at = @At("HEAD"), cancellable = true, require = 0)
    private void sscAddon$disableAttachInMist(PlayerEntity player, BlockHitResult hitResult, CallbackInfoReturnable<Boolean> cir) {
        if (player.hasStatusEffect(SscAddon.MIST_FORM) || BatSkills.active(player)) {
            cir.setReturnValue(false);
        }
    }
}
