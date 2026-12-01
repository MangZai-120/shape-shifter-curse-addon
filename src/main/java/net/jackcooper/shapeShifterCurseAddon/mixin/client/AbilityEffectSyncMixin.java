package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.network.AbilityEffectPacket;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ClientPlayNetworkHandler.class)
abstract class AbilityEffectSyncMixin {
    @ModifyArg(method = "onEntityStatusEffect", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;setStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)V"))
    private StatusEffectInstance ssca$decodeAbility(StatusEffectInstance effect,
            @Local(argsOnly = true) EntityStatusEffectS2CPacket packet) {
        return ((AbilityEffectPacket) packet).ssca$isAbilityEffect() ? BoughEffectLayers.fromAbility(effect) : effect;
    }
}
