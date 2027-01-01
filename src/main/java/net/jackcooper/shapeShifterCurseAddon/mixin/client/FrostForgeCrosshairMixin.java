/*
 * Copyright (c) 2027 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * SPDX-License-Identifier: LicenseRef-AGPLNC-1.0
 */
package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.FrostForgeReticle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class FrostForgeCrosshairMixin {
    @Inject(method = "renderCrosshair", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIIIII)V",
            ordinal = 0, shift = At.Shift.AFTER), require = 0)
    private void ssca$forgeReticle(DrawContext context, CallbackInfo ci) {
        FrostForgeReticle.draw(context);
    }
}
