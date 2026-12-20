/*
 * Copyright (c) 2026 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * Licensed under the GNU Affero General Public License v3.0 (AGPL-3.0).
 */
package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.minecraft.client.network.ClientPlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.jackcooper.shapeShifterCurseAddon.client.WrathMarkClient;
import net.jackcooper.shapeShifterCurseAddon.item.MagicScrollItem;
import net.jackcooper.shapeShifterCurseAddon.spell.OcelotSpellLink;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellChannelManager;

/**
 * 朔望「舍身爆炸」蓄力期间严格禁止疾跑（客户端）。
 * <p>
 * 读取同步到客户端的 apoli 资源 form_ocelot_nova_charging：为 1 时表示正在蓄力，
 * 此时阻止开始疾跑，并每 tick 强制取消当前疾跑——实现严格禁疾跑，而非仅靠减速近似。
 */
@Mixin(ClientPlayerEntity.class)
public abstract class NovaSprintLockMixin {

    @Unique
    private boolean ssca$novaCharging() {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        return PowerUtils.getClientResourceValue(self, FormIdentifiers.OCELOT_NOVA_CHARGING) > 0;
    }

    // 禁止开始疾跑
    @Inject(method = "canStartSprinting", at = @At("HEAD"), cancellable = true, require = 0)
    private void ssca$novaBlockSprintStart(CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity player = (ClientPlayerEntity)(Object)this;
        if (ssca$novaCharging() || OcelotSpellLink.windLocked(player)
                || WrathMarkClient.addonBlindnessStrength(player) > 0) {
            cir.setReturnValue(false);
        }
    }

    // 每 tick 强制取消当前疾跑（覆盖蓄力开始前已在疾跑的情况）
    @Inject(method = "tickMovement", at = @At("HEAD"), require = 0)
    private void ssca$novaStopSprint(CallbackInfo ci) {
        if (ssca$novaCharging()||OcelotSpellLink.windLocked((ClientPlayerEntity)(Object)this)) {
            ((ClientPlayerEntity) (Object) this).setSprinting(false);
        }
    }

    @Inject(method = "tickMovement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;canStartSprinting()Z"))
    private void ssca$spellCastingInput(CallbackInfo ci) {
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
        if (player.isUsingItem() && !player.hasVehicle()
                && player.getActiveItem().getItem() instanceof MagicScrollItem) {
            player.input.movementForward *= 5.0F;
            player.input.movementSideways *= 5.0F;
        }
        if(OcelotSpellLink.windLocked(player)) {
            player.input.sneaking=false;player.setSneaking(false);player.setSprinting(false);
        }
        if (!SpellChannelManager.isImmobile(player)) return;
        // 特殊档（归途/口袋）：完全禁止移动与跳跃（0% 移速由服务端属性压死，用户 2026-09-18 定稿）；
        // 相机/转身从不受限。保留移动输入不清零——避免 prediction 拉扯，速度属性已为 0 无实际位移。
        player.input.jumping = false;
        player.input.sneaking = false;
        player.setSprinting(false);
    }
}
