package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitLife;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class BrainFruitVoidMixin {
    // Void removal discards an item without calling Item.onItemEntityDestroyed.
    @Inject(method = "tickInVoid", at = @At("HEAD"))
    private void ssca$lostBrainFruit(CallbackInfo ci) {
        if ((Object)this instanceof ItemEntity item) BrainFruitLife.lostItem(item);
    }
}
