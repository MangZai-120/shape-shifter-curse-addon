package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.projectile.PersistentProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PersistentProjectileEntity.class)
public interface PersistentProjectileGroundAccessor {
    @Accessor("inGround")
    boolean ssca$isEmbedded();

    @Invoker("getDragInWater")
    float ssca$dragInWater();
}
