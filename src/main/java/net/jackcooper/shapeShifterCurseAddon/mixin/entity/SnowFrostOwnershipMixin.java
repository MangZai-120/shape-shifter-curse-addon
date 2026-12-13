package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowRangedSkills;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.nbt.NbtCompound;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Keep attribution on each effect layer, including when vanilla hides and later restores it. */
@Mixin(StatusEffectInstance.class)
abstract class SnowFrostOwnershipMixin implements SnowRangedSkills.FrostOwner {
    @Unique private UUID ssca$frostOwner;

    @Override public UUID ssca$frostOwner() { return ssca$frostOwner; }
    @Override public void ssca$setFrostOwner(UUID owner) { ssca$frostOwner = owner; }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void ssca$copyFrostOwner(StatusEffectInstance original, CallbackInfo ci) {
        ssca$frostOwner = ((SnowRangedSkills.FrostOwner) original).ssca$frostOwner();
    }

    // A rejected application or a particle-only update cannot take ownership.
    @Inject(method = "upgrade", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/entity/effect/StatusEffectInstance;duration:I"))
    private void ssca$refreshFrostOwner(StatusEffectInstance incoming, CallbackInfoReturnable<Boolean> cir) {
        ssca$frostOwner = ((SnowRangedSkills.FrostOwner) incoming).ssca$frostOwner();
    }

    @Inject(method = "writeTypelessNbt", at = @At("TAIL"))
    private void ssca$saveFrostOwner(NbtCompound tag, CallbackInfo ci) {
        if (ssca$frostOwner != null) tag.putUuid("SscaFrostOwner", ssca$frostOwner);
    }

    @Inject(method = "fromNbt(Lnet/minecraft/entity/effect/StatusEffect;Lnet/minecraft/nbt/NbtCompound;)Lnet/minecraft/entity/effect/StatusEffectInstance;",
            at = @At("RETURN"))
    private static void ssca$loadFrostOwner(StatusEffect type, NbtCompound tag, CallbackInfoReturnable<StatusEffectInstance> cir) {
        if ((type == SscAddon.FROST_FALL || type == SscAddon.FROST_FREEZE) && tag.containsUuid("SscaFrostOwner")) {
            ((SnowRangedSkills.FrostOwner) cir.getReturnValue()).ssca$setFrostOwner(tag.getUuid("SscaFrostOwner"));
        }
    }
}
