package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.ItemEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

/** ItemEntity.getOwner() returns the thrower, not the player allowed to pick up the stack. */
@Mixin(ItemEntity.class)
public interface ItemPickupOwnerAccessor {
    @Nullable
    @Accessor("owner")
    UUID ssca$getPickupOwner();
}
