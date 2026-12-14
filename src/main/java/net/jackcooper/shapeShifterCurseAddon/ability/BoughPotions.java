package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.evolution.BoughTree;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import io.github.apace100.apoli.power.EffectImmunityPower;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughEffectInstanceAccessor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class BoughPotions {
    private static final Identifier VANILLA = new Identifier("shape-shifter-curse", "form_familiar_fox_3_no_buff_effect");
    private static final Identifier OPTIONAL = new Identifier("shape-shifter-curse", "form_familiar_fox_3_no_buff_effect_other");
    private static final int TRANSFER_TICKS = 15 * 20;
    private record Immunities(PowerType<?> vanilla, PowerType<?> optional, Set<StatusEffect> effects) {}
    private static volatile Immunities cached;

    private BoughPotions() {}

    public static Set<StatusEffect> familiarList(PlayerEntity player) {
        var vanilla = PowerTypeRegistry.contains(VANILLA) ? PowerTypeRegistry.get(VANILLA) : null;
        var optional = PowerTypeRegistry.contains(OPTIONAL) ? PowerTypeRegistry.get(OPTIONAL) : null;
        Immunities list = cached;
        if (list == null || list.vanilla != vanilla || list.optional != optional) {
            Set<StatusEffect> effects = new HashSet<>();
            collect(vanilla, player, effects);
            collect(optional, player, effects);
            cached = list = new Immunities(vanilla, optional, Set.copyOf(effects));
        }
        return list.effects;
    }

    private static void collect(PowerType<?> type, PlayerEntity player, Set<StatusEffect> effects) {
        if (type != null && type.create(player) instanceof EffectImmunityPower immunity) {
            for (StatusEffect effect : Registries.STATUS_EFFECT) {
                if (effect.getCategory() == StatusEffectCategory.HARMFUL && immunity.doesApply(effect)) {
                    effects.add(effect);
                }
            }
        }
    }

    public static boolean canStore(LivingEntity bearer, StatusEffect type) {
        return type.getCategory() == StatusEffectCategory.HARMFUL && bearer instanceof PlayerEntity player
                && BoughStance.isBough(player) && familiarList(player).contains(type);
    }

    public static boolean dormant(LivingEntity bearer, StatusEffectInstance effect) {
        return effect != null && !BoughEffectLayers.isAbility(effect) && canStore(bearer, effect.getEffectType());
    }

    static void transfer(ServerPlayerEntity player, List<LivingEntity> hits) {
        if (hits.isEmpty() || !EvolutionTalents.isActive(player, BoughTree.VENOM)) return;
        Set<StatusEffect> allowed = familiarList(player);
        for (StatusEffectInstance head : List.copyOf(player.getStatusEffects())) {
            if (!allowed.contains(head.getEffectType())) continue;
            StatusEffectInstance effect = BoughEffectLayers.firstStored(head);
            if (effect == null) continue;
            int budget = effect.isInfinite() ? TRANSFER_TICKS : Math.min(TRANSFER_TICKS, effect.getDuration());
            int spent = 0;
            for (int i = 0; i < hits.size(); i++) {
                int share = budget / hits.size() + (i < budget % hits.size() ? 1 : 0);
                if (share <= 0) break;
                spent += addDose(player, hits.get(i), effect, share);
            }
            if (spent == 0 || effect.isInfinite()) continue;
            var access = (BoughEffectInstanceAccessor)(Object)effect;
            if (effect.getDuration() > spent) {
                access.ssca$setDuration(effect.getDuration() - spent);
                if (effect == head) player.setStatusEffect(effect, player);
            } else if (effect != head) {
                BoughEffectLayers.replaceStored(head, access.ssca$hiddenEffect());
            } else if (access.ssca$hiddenEffect() != null) {
                player.setStatusEffect(access.ssca$hiddenEffect(), player);
            } else {
                player.removeStatusEffect(effect.getEffectType());
            }
        }
    }

    private static int addDose(ServerPlayerEntity source, LivingEntity target, StatusEffectInstance effect, int share) {
        StatusEffect type = effect.getEffectType();
        StatusEffectInstance active = target.getActiveStatusEffects().get(type);
        StatusEffectInstance layer = active;
        boolean storing = canStore(target, type);
        while (layer != null && layer.getAmplifier() != effect.getAmplifier()
                && (!storing || BoughEffectLayers.isAbility(layer)))
            layer = ((BoughEffectInstanceAccessor)(Object)layer).ssca$hiddenEffect();
        if (storing && layer != null && !BoughEffectLayers.isAbility(layer)) layer = null;
        int duration = share;
        if (layer != null) {
            if (layer.isInfinite()) return 0;
            share = Math.min(share, Integer.MAX_VALUE - layer.getDuration());
            if (share == 0) return 0;
            duration = layer.getDuration() + share;
        }
        var dose = BoughEffectLayers.fromAbility(new StatusEffectInstance(type, duration, effect.getAmplifier(),
                effect.isAmbient(), effect.shouldShowParticles(), effect.shouldShowIcon()));
        if (!target.canHaveStatusEffect(dose)) return 0;
        if (layer != null && layer != active) {
            BoughEffectLayers.fromAbility(layer);
            ((BoughEffectInstanceAccessor)(Object)layer).ssca$setDuration(duration);
            return share;
        }
        if (target.addStatusEffect(dose, source)) return share;
        if (layer != null) return 0;
        // Vanilla can queue a weaker dose underneath a stronger effect while returning false.
        for (var pending = active; pending != null; pending = ((BoughEffectInstanceAccessor)(Object)pending).ssca$hiddenEffect())
            if (BoughEffectLayers.isAbility(pending) && pending.getAmplifier() == dose.getAmplifier()) return share;
        return 0;
    }
}
