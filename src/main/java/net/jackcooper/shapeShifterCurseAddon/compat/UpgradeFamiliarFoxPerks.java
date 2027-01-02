package net.jackcooper.shapeShifterCurseAddon.compat;

import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

/** 进化使魔共用 SSC 购买记录；每项效果仍由对应进化天赋动态控制。 */
public final class UpgradeFamiliarFoxPerks {
    public static final Identifier SIPHON_1 = mapped("familiar_fox_siphon_1");
    public static final Identifier SIPHON_2 = mapped("familiar_fox_siphon_2");
    public static final Identifier FIELD_1 = mapped("familiar_fox_permeable_field_1");
    public static final Identifier FIELD_2 = mapped("familiar_fox_permeable_field_2");
    public static final Identifier BASE_EFFECT_IMMUNITY = new Identifier("ssc_addon", "form_upgrade_familiar_fox_buff_immunity_effect_immunity");

    private UpgradeFamiliarFoxPerks() { }

    public static boolean isSupported(IForm form) {
        return form != null && FormIdentifiers.UPGRADE_FAMILIAR_FOX.equals(form.getFormID());
    }

    static boolean loadMapped(PerkPowers perk, IForm form) {
        if (!isSupported(form) || !RegPerks.getPerkTree(RegPerks.T_FamiliarFox3PerkTree).getAllPerks().contains(perk.id)) return false;
        if (FamiliarFoxSpPerks.superseded(perk)) return true;
        // 只移除原免疫子 power：保留同组的火焰免疫、火中耗魔和天赋容量加成。
        if (RegPerks.P_FamiliarFoxPermeableField_1.equals(perk.id) || RegPerks.P_FamiliarFoxPermeableField_2.equals(perk.id)) {
            perk.remove(BASE_EFFECT_IMMUNITY);
        }
        // 容量两级共用 modifier ID，必须先移除低级再添加高级。
        perk.removeMapped(removed -> removed.equals(new Identifier("shape-shifter-curse", "form_familiar_fox_3_no_buff_effect"))
                ? null : effectivePower(removed));
        perk.addMapped(UpgradeFamiliarFoxPerks::effectivePower);
        return true;
    }

    public static boolean enabled(PlayerEntity player, Identifier id) {
        return player != null && isSupported(FormUtils.getPlayerForm(player)) && PowerUtils.isActive(player, id);
    }

    public static boolean preservesEffectDuration(PlayerEntity player, StatusEffect effect) {
        boolean second = enabled(player, FIELD_2);
        if (!second && !enabled(player, FIELD_1)) return false;
        return effect == StatusEffects.SPEED || effect == StatusEffects.HASTE || effect == StatusEffects.INVISIBILITY
                || second && (effect == StatusEffects.STRENGTH || effect == StatusEffects.WATER_BREATHING || effect == StatusEffects.NIGHT_VISION);
    }

    public static boolean canUsePotionCharm(PlayerEntity player) {
        return isSupported(FormUtils.getPlayerForm(player)) && EvolutionTalents.isActive(player, "alchemy");
    }

    public static Identifier mapped(String nativePerkPath) {
        return new Identifier("ssc_addon", "perk_upgrade_" + nativePerkPath);
    }

    private static Identifier effectivePower(Identifier nativePower) {
        return nativePower.getNamespace().equals("shape-shifter-curse") && nativePower.getPath().startsWith("perks/familiar_fox_")
                ? mapped(nativePower.getPath().substring("perks/".length())) : nativePower;
    }
}
