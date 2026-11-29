package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.UUID;

@Mixin(ProjectileEntity.class)
public interface BoughProjectileAccessor {
    @Accessor("ownerUuid")
    UUID ssca$getShooterUuid();

    @Invoker("canHit")
    boolean ssca$canHit(Entity target);
}
