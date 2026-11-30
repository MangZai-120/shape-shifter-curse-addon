package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughPotions;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStoredEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.AttributeContainer;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

@Mixin(LivingEntity.class)
abstract class BoughStoredEffectsMixin implements BoughStoredEffects {
    @Shadow private boolean effectsChanged;
    @Unique private Set<StatusEffect> ssca$dormant;

    // HUD, packets, milk, stacking and expiry all use the original active effect instances.
    @ModifyReturnValue(method = "hasStatusEffect", at = @At("RETURN"))
    private boolean ssca$activeForGameplay(boolean present, StatusEffect type) {
        return present && !BoughPotions.dormant((LivingEntity)(Object)this, type);
    }

    @ModifyReturnValue(method = "getStatusEffect", at = @At("RETURN"))
    private StatusEffectInstance ssca$activeInstance(StatusEffectInstance instance, StatusEffect type) {
        return instance != null && BoughPotions.dormant((LivingEntity)(Object)this, type) ? null : instance;
    }

    @WrapWithCondition(method = {"onStatusEffectApplied", "onStatusEffectUpgraded"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/effect/StatusEffect;onApplied(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/attribute/AttributeContainer;I)V"))
    private boolean ssca$apply(StatusEffect type, LivingEntity bearer, AttributeContainer attributes, int amplifier) {
        if (!BoughPotions.dormant(bearer, type)) return true;
        if (ssca$dormant == null) ssca$dormant = new HashSet<>();
        ssca$dormant.add(type);
        return false;
    }

    @WrapWithCondition(method = {"onStatusEffectRemoved", "onStatusEffectUpgraded"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/effect/StatusEffect;onRemoved(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/attribute/AttributeContainer;I)V"))
    private boolean ssca$remove(StatusEffect type, LivingEntity bearer, AttributeContainer attributes, int amplifier) {
        return ssca$dormant == null || !ssca$dormant.remove(type);
    }

    @Inject(method = "tickStatusEffects", at = @At("HEAD"))
    private void ssca$refreshOnLoadOrReload(CallbackInfo ci) { ssca$reconcileStoredEffects(); }

    @Override public void ssca$reconcileStoredEffects() {
        if (!((Object)this instanceof PlayerEntity player) || player.getWorld().isClient) return;
        var active = player.getActiveStatusEffects();
        if (ssca$dormant != null) ssca$dormant.retainAll(active.keySet());
        if (active.isEmpty()) return;
        boolean bough = BoughStance.isBough(player);
        if (!bough && (ssca$dormant == null || ssca$dormant.isEmpty())) return;
        Set<StatusEffect> wanted = bough ? BoughPotions.familiarList(player) : Set.of();
        for (StatusEffectInstance effect : active.values()) {
            StatusEffect type = effect.getEffectType();
            if (wanted.contains(type)) {
                if (ssca$dormant == null) ssca$dormant = new HashSet<>();
                if (ssca$dormant.add(type)) {
                    type.onRemoved(player, player.getAttributes(), effect.getAmplifier());
                    effectsChanged = true;
                }
            } else if (ssca$dormant != null && ssca$dormant.remove(type)) {
                type.onApplied(player, player.getAttributes(), effect.getAmplifier());
                effectsChanged = true;
            }
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void ssca$saveDormancy(NbtCompound nbt, CallbackInfo ci) {
        if (ssca$dormant == null || ssca$dormant.isEmpty()) return;
        NbtList ids = new NbtList();
        for (StatusEffect type : ssca$dormant) ids.add(NbtString.of(Registries.STATUS_EFFECT.getId(type).toString()));
        nbt.put("SSCA.BoughDormant", ids);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void ssca$readDormancy(NbtCompound nbt, CallbackInfo ci) {
        if (ssca$dormant != null) ssca$dormant.clear();
        if (!((Object)this instanceof PlayerEntity)) return;
        for (NbtElement entry : nbt.getList("SSCA.BoughDormant", NbtElement.STRING_TYPE)) {
            Identifier id = Identifier.tryParse(entry.asString());
            if (id == null || !Registries.STATUS_EFFECT.containsId(id)) continue;
            if (ssca$dormant == null) ssca$dormant = new HashSet<>();
            ssca$dormant.add(Registries.STATUS_EFFECT.get(id));
        }
    }
}
