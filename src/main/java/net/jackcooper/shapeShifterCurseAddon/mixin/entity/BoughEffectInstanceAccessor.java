package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.effect.StatusEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(StatusEffectInstance.class)
public interface BoughEffectInstanceAccessor {
    @Accessor("duration") void ssca$setDuration(int duration);
    @Accessor("hiddenEffect") StatusEffectInstance ssca$hiddenEffect();
    @Accessor("hiddenEffect") void ssca$setHiddenEffect(StatusEffectInstance effect);
    @Invoker("copyFrom") void ssca$copyFrom(StatusEffectInstance effect);
}
