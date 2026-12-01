package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectMap;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughPotions;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStoredEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.AttributeContainer;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.HashMap;
import java.util.Set;

@Mixin(LivingEntity.class)
abstract class BoughStoredEffectsMixin implements BoughStoredEffects {
    @Shadow private boolean effectsChanged;
    @Shadow protected abstract void onStatusEffectUpgraded(StatusEffectInstance effect, boolean reapply, Entity source);
    @Unique private Set<StatusEffect> ssca$dormant;
    @Unique private boolean ssca$hadStorageRules;

    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Maps;newHashMap()Ljava/util/HashMap;", remap = false))
    private HashMap<StatusEffect, StatusEffectInstance> ssca$observePlayerEffects(HashMap<StatusEffect, StatusEffectInstance> original) {
        return (Object)this instanceof ServerPlayerEntity && original.getClass() == HashMap.class && original.isEmpty()
                ? new BoughEffectMap() : original;
    }

    // HUD, packets, milk, stacking and expiry all use the original active effect instances.
    @ModifyReturnValue(method = "hasStatusEffect", at = @At("RETURN"))
    private boolean ssca$activeForGameplay(boolean present, StatusEffect type) {
        if (!present || !((Object)this instanceof PlayerEntity player)) return present;
        return !BoughPotions.dormant(player, player.getActiveStatusEffects().get(type));
    }

    @ModifyReturnValue(method = "getStatusEffect", at = @At("RETURN"))
    private StatusEffectInstance ssca$activeInstance(StatusEffectInstance instance, StatusEffect type) {
        return BoughPotions.dormant((LivingEntity)(Object)this, instance) ? null : instance;
    }

    // A saved effect or a forced replacement can already contain weaker hidden doses.
    @ModifyVariable(method = {"addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z",
            "setStatusEffect"}, at = @At("HEAD"), argsOnly = true)
    private StatusEffectInstance ssca$orderIncomingChain(StatusEffectInstance effect) {
        if (((BoughEffectInstanceAccessor)(Object)effect).ssca$hiddenEffect() != null
                && BoughPotions.canStore((LivingEntity)(Object)this, effect.getEffectType())) {
            BoughEffectLayers.reconcile(effect, true);
        }
        return effect;
    }

    @WrapOperation(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/effect/StatusEffectInstance;upgrade(Lnet/minecraft/entity/effect/StatusEffectInstance;)Z"))
    private boolean ssca$mergeStoredDose(StatusEffectInstance active, StatusEffectInstance incoming, Operation<Boolean> original) {
        if (BoughPotions.canStore((LivingEntity)(Object)this, incoming.getEffectType())) {
            return BoughEffectLayers.upgrade(active, incoming);
        }
        return original.call(active, incoming);
    }

    @WrapWithCondition(method = {"onStatusEffectApplied", "onStatusEffectUpgraded"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/effect/StatusEffect;onApplied(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/attribute/AttributeContainer;I)V"))
    private boolean ssca$apply(StatusEffect type, LivingEntity bearer, AttributeContainer attributes, int amplifier) {
        if (!BoughPotions.dormant(bearer, bearer.getActiveStatusEffects().get(type))) return true;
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
        if (active.isEmpty()) {
            if (ssca$dormant != null && !ssca$dormant.isEmpty()) ssca$dormant.clear();
            return;
        }
        Set<StatusEffect> wanted = BoughStance.isBough(player) ? BoughPotions.familiarList(player) : null;
        // Reloads replace the immunity set. Use the original full reconciliation for
        // foreign effect maps whose changes cannot be observed.
        if (active instanceof BoughEffectMap tracked) {
            if (!tracked.needsReconciliation(wanted)) return;
        } else if (wanted == null && !ssca$hadStorageRules && (ssca$dormant == null || ssca$dormant.isEmpty())) {
            return;
        }
        ssca$hadStorageRules = wanted != null;
        if (ssca$dormant != null) ssca$dormant.retainAll(active.keySet());
        for (StatusEffectInstance effect : active.values()) {
            StatusEffect type = effect.getEffectType();
            boolean storedType = wanted != null && wanted.contains(type);
            if (BoughEffectLayers.reconcile(effect, storedType)) {
                onStatusEffectUpgraded(effect, true, null);
                continue;
            }
            if (storedType && !BoughEffectLayers.isAbility(effect)) {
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
        if (((PlayerEntity)(Object)this).getActiveStatusEffects() instanceof BoughEffectMap tracked) tracked.invalidate();
        for (NbtElement entry : nbt.getList("SSCA.BoughDormant", NbtElement.STRING_TYPE)) {
            Identifier id = Identifier.tryParse(entry.asString());
            if (id == null || !Registries.STATUS_EFFECT.containsId(id)) continue;
            if (ssca$dormant == null) ssca$dormant = new HashSet<>();
            ssca$dormant.add(Registries.STATUS_EFFECT.get(id));
        }
    }
}
