package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughFoodAccess;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWoodFood;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticAbsorptionAccess;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostArmorAccess;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostArmorState;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
abstract class PlayerAbsorptionMixin implements BoughFoodAccess, FrostArmorAccess {
    @Unique private static final TrackedData<Float> SSCA_WOOD_HEARTS =
            DataTracker.registerData(PlayerEntity.class, TrackedDataHandlerRegistry.FLOAT);
    @Unique private double ssca$woodRemainder;

    @Unique private PlayerEntity ssca$self() { return (PlayerEntity)(Object)this; }
    @Override public float ssca$woodHearts() { return ssca$self().getDataTracker().get(SSCA_WOOD_HEARTS); }
    @Override public void ssca$setWoodHearts(float value) { ssca$self().getDataTracker().set(SSCA_WOOD_HEARTS, value); }
    @Override public double ssca$woodRemainder() { return ssca$woodRemainder; }
    @Override public void ssca$setWoodRemainder(double value) { ssca$woodRemainder = value; }

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void ssca$track(CallbackInfo ci) { ssca$self().getDataTracker().startTracking(SSCA_WOOD_HEARTS, 0f); }

    // Timed and otherwise external absorption is spent first. Only the slice that
    // actually dips into the wooden reserve is debited from that reserve.
    @Inject(method = "setAbsorptionAmount", at = @At("TAIL"))
    private void ssca$consumeWood(float amount, CallbackInfo ci) {
        float total = ssca$self().getAbsorptionAmount();
        if (total < ssca$woodHearts()) ssca$setWoodHearts(total);
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void ssca$save(NbtCompound data, CallbackInfo ci) {
        if (ssca$woodHearts() > 0) data.putFloat("SSCA.WoodAbsorption", ssca$woodHearts());
        if (ssca$woodRemainder > 0) data.putDouble("SSCA.WoodFoodRemainder", ssca$woodRemainder);
        if (ssca$frostArmorState != null) ssca$frostArmorState.write(data);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void ssca$load(NbtCompound data, CallbackInfo ci) {
        PlayerEntity self = ssca$self();
        float saved = data.getFloat("SSCA.WoodAbsorption");
        ssca$setWoodHearts(Float.isFinite(saved) ? Math.max(0, Math.min(saved,
                Math.min(BoughWoodFood.MAX_WOOD_HEARTS, self.getAbsorptionAmount()))) : 0);
        double fraction = data.getDouble("SSCA.WoodFoodRemainder");
        ssca$woodRemainder = fraction >= 0 && fraction < 1 && self.getHungerManager().isNotFull() ? fraction : 0;
        ssca$frostArmor().read(data, self, self.hasStatusEffect(SscAddon.FROST_ARMOR));
        if (self instanceof ParasiticAbsorptionAccess access) access.ssca$parasiticAbsorption().read(data, self);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void ssca$discardOverflow(CallbackInfo ci) {
        if (ssca$woodRemainder > 0 && !ssca$self().getHungerManager().isNotFull()) ssca$woodRemainder = 0;
    }

    @Unique private FrostArmorState ssca$frostArmorState;

    @Override
    public FrostArmorState ssca$frostArmor() {
        if (ssca$frostArmorState == null) ssca$frostArmorState = new FrostArmorState();
        return ssca$frostArmorState;
    }

    @Inject(method = "setAbsorptionAmount", at = @At("HEAD"))
    private void ssca$consumeFrostArmor(float amount, CallbackInfo ci) {
        PlayerEntity self = ssca$self();
        if (self instanceof ParasiticAbsorptionAccess access)
            access.ssca$parasiticAbsorption().onChanged(self, self.getAbsorptionAmount(), Math.max(0, amount));
        if (ssca$frostArmorState != null) ssca$frostArmorState.onAbsorptionChanged(
                self.getAbsorptionAmount(), Math.max(0, amount));
    }
}
