package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.TrackedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The native particle renderer reads these trackers. LivingEntity has no public visual-only effect setter. */
@Mixin(LivingEntity.class)
public interface PotionSwirlAccessor {
    @Accessor("POTION_SWIRLS_COLOR")
    static TrackedData<Integer> ssca$swirlColor() { throw new AssertionError(); }

    @Accessor("POTION_SWIRLS_AMBIENT")
    static TrackedData<Boolean> ssca$ambientSwirls() { throw new AssertionError(); }
}
