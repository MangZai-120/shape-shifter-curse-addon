package net.jackcooper.shapeShifterCurseAddon.compat;

import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;

/** 风灵与新星共用豹猫购买记录，各自替换成当前形态的能力。 */
record OcelotPerkPowers(Identifier metabolism1, Identifier metabolism2, Identifier overload, Identifier longPounce) {
    private static final Identifier ORIGINAL_METABOLISM_1 = new Identifier("shape-shifter-curse", "perks/ocelot_metabolism_1");
    private static final Identifier ORIGINAL_METABOLISM_2 = new Identifier("shape-shifter-curse", "perks/ocelot_metabolism_2");
    private static final Identifier ORIGINAL_OVERLOAD = new Identifier("shape-shifter-curse", "perks/ocelot_metabolic_overload");
    private static final Identifier ORIGINAL_LONG_POUNCE = new Identifier("shape-shifter-curse", "perks/ocelot_long_pounce");

    Identifier effectivePower(Identifier power) {
        if (ORIGINAL_METABOLISM_1.equals(power)) return metabolism1;
        if (ORIGINAL_METABOLISM_2.equals(power)) return metabolism2;
        if (ORIGINAL_OVERLOAD.equals(power)) return overload;
        if (ORIGINAL_LONG_POUNCE.equals(power)) return longPounce;
        return power;
    }

    boolean loadMapped(NormalPerk perk, PlayerEntity player, IForm form) {
        Identifier id = perk.getID();
        if (SscPerkIds.OCELOT_LONG_POUNCE.equals(id)) {
            FormUtils.removePower(player, longPounce, form.getFormLayer().getRight());
            return true;
        }
        if (!(RegPerks.P_OcelotArmor_1.equals(id) || RegPerks.P_OcelotArmor_2.equals(id)
                || RegPerks.P_OcelotMetabolism_1.equals(id) || RegPerks.P_OcelotMetabolism_2.equals(id)
                || RegPerks.P_OcelotMetabolicOverload.equals(id))) return false;
        var purchased = RegPlayerFormComponent.PLAYER_FORM.get(player).formPerkMap.get(RegPerks.T_Ocelot3PerkTree);
        if (purchased != null && (RegPerks.P_OcelotArmor_1.equals(id) && purchased.contains(RegPerks.P_OcelotArmor_2)
                || RegPerks.P_OcelotMetabolism_1.equals(id) && purchased.contains(RegPerks.P_OcelotMetabolism_2))) return true;
        Identifier source = form.getFormLayer().getRight();
        for (Identifier power : perk.powerRemove) FormUtils.removePower(player, effectivePower(power), source);
        if (RegPerks.P_OcelotMetabolism_2.equals(id)) FormUtils.removePower(player, metabolism1, source);
        for (Identifier power : perk.powerAdd) FormUtils.applyPower(player, effectivePower(power), source);
        ((WindSpiritHungerState) player.getHungerManager()).ssca$setOwner(player);
        return true;
    }

    int hungerDiscount(PlayerEntity player) {
        if (PowerUtils.isActive(player, metabolism2)) return 25;
        return PowerUtils.isActive(player, metabolism1) ? 15 : 0;
    }
}
