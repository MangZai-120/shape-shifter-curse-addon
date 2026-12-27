package net.jackcooper.shapeShifterCurseAddon.mixin;

import net.jackcooper.shapeShifterCurseAddon.compat.AxolotlSpPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.UpgradeAxolotlPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.FluorescentAxolotlPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.FamiliarFoxSpPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.UpgradeFamiliarFoxPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.SnowFoxSpPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.WindSpiritPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.NovaPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.AnubisWolfSpPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.GoldenSandstormPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.BatFormPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.SpiderMoonWeaverPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.SpiderSalticidaePerks;
import net.minecraft.entity.player.PlayerEntity;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NormalPerk.class)
public abstract class AxolotlSpPerkMixin {
    @Inject(method = "onLoad", at = @At("HEAD"), cancellable = true, remap = false)
    private void ssca$mapAxolotlSpPerk(PlayerEntity player, IForm form, CallbackInfo ci) {
        NormalPerk perk = (NormalPerk) (Object) this;
        if (AxolotlSpPerks.loadMapped(perk, player, form)
                || UpgradeAxolotlPerks.loadMapped(perk, player, form)
                || FluorescentAxolotlPerks.loadMapped(perk, player, form)
                || FamiliarFoxSpPerks.loadMapped(perk, player, form)
                || UpgradeFamiliarFoxPerks.loadMapped(perk, player, form)
                || SnowFoxSpPerks.loadMapped(perk, player, form)
                || WindSpiritPerks.loadMapped(perk, player, form)
                || NovaPerks.loadMapped(perk, player, form)
                || AnubisWolfSpPerks.loadMapped(perk, player, form)
                || GoldenSandstormPerks.loadMapped(perk, player, form)
                || BatFormPerks.loadMapped(perk, player, form)
                || SpiderMoonWeaverPerks.loadMapped(perk, player, form)
                || SpiderSalticidaePerks.loadMapped(perk, player, form)) ci.cancel();
    }
}
