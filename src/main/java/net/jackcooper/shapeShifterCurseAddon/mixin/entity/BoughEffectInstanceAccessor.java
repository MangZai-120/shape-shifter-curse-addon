package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.effect.StatusEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StatusEffectInstance.class)
public interface BoughEffectInstanceAccessor {
    @Accessor("duration") void ssca$setDuration(int duration);
    @Accessor("hiddenEffect") StatusEffectInstance ssca$hiddenEffect();
}
