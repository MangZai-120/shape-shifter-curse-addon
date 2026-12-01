package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.projectile.thrown.ThrownEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ThrownEntity.class)
public interface ThrownEntityGravityAccessor {
    @Invoker("getGravity")
    float ssca$gravity();
}
