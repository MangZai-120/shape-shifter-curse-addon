package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons.Handling;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons.Shot;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProjectileEntity.class)
abstract class BoughShotMixin implements Shot {
    @Unique private Handling ssca$handling = Handling.ORDINARY;

    public void ssca$setWeaponHandling(Handling handling) { ssca$handling = handling; }
    public Handling ssca$weaponHandling() { return ssca$handling; }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void ssca$save(NbtCompound data, CallbackInfo ci) {
        if (ssca$handling == Handling.FERAL) data.putBoolean("SSCA.BoughFeralShot", true);
        if (ssca$handling == Handling.UPRIGHT) data.putBoolean("SSCA.BoughBlessedShot", true);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void ssca$load(NbtCompound data, CallbackInfo ci) {
        if (data.getBoolean("SSCA.BoughFeralShot")) ssca$handling = Handling.FERAL;
        else if (data.getBoolean("SSCA.BoughBlessedShot")) ssca$handling = Handling.UPRIGHT;
        else ssca$handling = Handling.ORDINARY;
    }
}
