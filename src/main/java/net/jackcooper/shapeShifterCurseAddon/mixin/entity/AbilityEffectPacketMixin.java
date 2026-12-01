package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.network.AbilityEffectPacket;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityStatusEffectS2CPacket.class)
abstract class AbilityEffectPacketMixin implements AbilityEffectPacket {
    // 1.20.1 transmits this byte unchanged; vanilla uses bits 0–2 for presentation.
    @Unique private static final int SSCA_ABILITY = 8;
    @Shadow @Final @Mutable private byte flags;

    @Inject(method = "<init>(ILnet/minecraft/entity/effect/StatusEffectInstance;)V", at = @At("RETURN"))
    private void ssca$encodeAbility(int entityId, StatusEffectInstance effect, CallbackInfo ci) {
        if (BoughEffectLayers.isAbility(effect)) flags |= SSCA_ABILITY;
    }

    @Override public boolean ssca$isAbilityEffect() { return (flags & SSCA_ABILITY) != 0; }
}
