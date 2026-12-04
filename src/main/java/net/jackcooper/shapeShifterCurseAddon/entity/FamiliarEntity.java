package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Posture;
import net.minecraft.item.ItemStack;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;

/** Appearance shared by the hostile witch familiar and its domesticated form. */
public interface FamiliarEntity extends GeoEntity {
    FamiliarBody<?> body();

    default boolean isPlayerOwned() { return false; }
    default boolean hasWitchCollar() { return false; }
    default boolean isConverting() { return false; }
    default Posture posture() { return Posture.STANDING; }
    default ItemStack mouth() { return ItemStack.EMPTY; }

    @Override
    default void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        body().registerControllers(controllers);
    }

    @Override
    default AnimatableInstanceCache getAnimatableInstanceCache() {
        return body().animations();
    }
}
