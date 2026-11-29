package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProjectileEntity.class)
abstract class BoughShotMixin implements BoughWeapons.Shot {
    @Unique private boolean ssca$feralShot;
    public void ssca$markFeralShot() { ssca$feralShot = true; }
    public boolean ssca$isFeralShot() { return ssca$feralShot; }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void ssca$save(NbtCompound data, CallbackInfo ci) {
        if (ssca$feralShot) data.putBoolean("SSCA.BoughFeralShot", true);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void ssca$load(NbtCompound data, CallbackInfo ci) { ssca$feralShot = data.getBoolean("SSCA.BoughFeralShot"); }
}
