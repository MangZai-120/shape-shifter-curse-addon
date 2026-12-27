package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughPotions;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowRangedSkills;
import net.jackcooper.shapeShifterCurseAddon.effect.BoughBindingRootsEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.SpellPoison;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.NbtCompound;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StatusEffectInstance.class)
abstract class StatusEffectSourceMixin implements BoughEffectLayers.Origin, SpellPoison, SnowRangedSkills.FrostOwner {
    @Shadow private int duration;
    @Shadow private StatusEffectInstance hiddenEffect;
    @Unique private boolean ssca$abilityEffect;
    @Unique private boolean ssca$boughPriority;
    @Unique private UUID ssca$poisonCaster;
    @Unique private UUID ssca$frostOwner;

    @Override public boolean ssca$isAbilityEffect() { return ssca$abilityEffect; }
    @Override public void ssca$setAbilityEffect(boolean ability) { ssca$abilityEffect = ability; }
    @Override public boolean ssca$usesBoughPriority() { return ssca$boughPriority; }
    @Override public void ssca$setBoughPriority(boolean priority) { ssca$boughPriority = priority; }

    @Override public UUID ssca$getPoisonCaster() { return ssca$poisonCaster; }
    @Override public void ssca$setPoisonCaster(UUID caster) { ssca$poisonCaster = caster; }
    @Override public UUID ssca$frostOwner() { return ssca$frostOwner; }
    @Override public void ssca$setFrostOwner(UUID owner) { ssca$frostOwner = owner; }

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void ssca$releaseDistantRoots(LivingEntity target, Runnable overwrite, CallbackInfoReturnable<Boolean> cir) {
        if (((StatusEffectInstance)(Object)this).getEffectType() instanceof BoughBindingRootsEffect
                && !target.getWorld().isClient && !Double.isFinite(BoughBindingRootsEffect.groundYInReach(target))) {
            // Let the normal expiry path remove the speed modifier and notify tracking clients.
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "applyUpdateEffect", at = @At("HEAD"), cancellable = true)
    private void ssca$storePulse(LivingEntity bearer, CallbackInfo ci) {
        if (BoughPotions.dormant(bearer, (StatusEffectInstance)(Object)this)) ci.cancel();
    }

    // Used by the copy constructor and when vanilla promotes a hidden layer.
    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void ssca$copyOrigin(StatusEffectInstance other, CallbackInfo ci) {
        ssca$copyLayerSource(other);
    }

    @Unique
    private void ssca$copyLayerSource(StatusEffectInstance source) {
        // 优先级由承载层维护，替换来源时保留已有的树妖优先标记。
        ssca$abilityEffect = BoughEffectLayers.isAbility(source);
        ssca$poisonCaster = ((SpellPoison) source).ssca$getPoisonCaster();
        ssca$frostOwner = ((SnowRangedSkills.FrostOwner) source).ssca$frostOwner();
    }

    // Upgrade can return true for a particle or icon change alone. Only a winning dose owns the layer.
    @Inject(method = "upgrade", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/entity/effect/StatusEffectInstance;duration:I"))
    private void ssca$adoptWinningOrigin(StatusEffectInstance incoming, CallbackInfoReturnable<Boolean> cir) {
        ssca$copyLayerSource(incoming);
    }

    @Inject(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/effect/StatusEffectInstance;updateDuration()I", shift = At.Shift.AFTER))
    private void ssca$skipExpiredStoredLayers(LivingEntity entity, Runnable overwrite, CallbackInfoReturnable<Boolean> cir) {
        if (!ssca$boughPriority || duration != 0) return;
        // A short stored potion may have expired behind a long-running ability.
        while (hiddenEffect != null && hiddenEffect.isDurationBelow(0))
            hiddenEffect = ((BoughEffectInstanceAccessor)(Object)hiddenEffect).ssca$hiddenEffect();
        if (!BoughEffectLayers.isAbility(hiddenEffect)) ssca$boughPriority = false;
    }

    @Inject(method = "writeTypelessNbt", at = @At("TAIL"))
    private void ssca$writeOrigin(NbtCompound nbt, CallbackInfo ci) {
        if (ssca$abilityEffect) nbt.putBoolean("SSCA.AbilityEffect", true);
        if (ssca$boughPriority) nbt.putBoolean("SSCA.BoughPriority", true);
        if (ssca$poisonCaster != null) nbt.putUuid("SscaSpellPoisonCaster", ssca$poisonCaster);
        if (ssca$frostOwner != null) nbt.putUuid("SscaFrostOwner", ssca$frostOwner);
    }

    @Inject(method = "fromNbt(Lnet/minecraft/entity/effect/StatusEffect;Lnet/minecraft/nbt/NbtCompound;)Lnet/minecraft/entity/effect/StatusEffectInstance;",
            at = @At("RETURN"))
    private static void ssca$readOrigin(StatusEffect type, NbtCompound nbt, CallbackInfoReturnable<StatusEffectInstance> cir) {
        StatusEffectInstance effect = cir.getReturnValue();
        BoughEffectLayers.Origin origin = (BoughEffectLayers.Origin) effect;
        boolean spellPoison = type == StatusEffects.POISON && nbt.containsUuid("SscaSpellPoisonCaster");
        origin.ssca$setAbilityEffect(nbt.getBoolean("SSCA.AbilityEffect") || spellPoison);
        origin.ssca$setBoughPriority(nbt.getBoolean("SSCA.BoughPriority"));
        if (spellPoison) {
            ((SpellPoison) effect).ssca$setPoisonCaster(nbt.getUuid("SscaSpellPoisonCaster"));
        }
        if ((type == SscAddon.FROST_FALL || type == SscAddon.FROST_FREEZE) && nbt.containsUuid("SscaFrostOwner")) {
            ((SnowRangedSkills.FrostOwner) effect).ssca$setFrostOwner(nbt.getUuid("SscaFrostOwner"));
        }
    }
}
