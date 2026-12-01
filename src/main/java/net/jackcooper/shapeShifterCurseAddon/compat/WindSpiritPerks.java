package net.jackcooper.shapeShifterCurseAddon.compat;

import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

/** Wind Spirit effects over the original ocelot purchase records. */
public final class WindSpiritPerks {
    public static final Identifier METABOLISM_1 = addon("perk_wind_spirit_metabolism_1");
    public static final Identifier METABOLISM_2 = addon("perk_wind_spirit_metabolism_2");
    public static final Identifier OVERLOAD = addon("perk_wind_spirit_metabolic_overload");
    public static final Identifier LONG_POUNCE = addon("perk_wind_spirit_long_pounce");

    private static final OcelotPerkPowers POWERS = new OcelotPerkPowers(METABOLISM_1, METABOLISM_2, OVERLOAD, LONG_POUNCE);

    private WindSpiritPerks() { }

    public static boolean isWindSpirit(IForm form) {
        return form != null && FormIdentifiers.OCELOT_SP.equals(form.getFormID());
    }

    public static Identifier effectivePower(Identifier power) {
        return POWERS.effectivePower(power);
    }

    public static boolean loadMapped(NormalPerk perk, PlayerEntity player, IForm form) {
        return isWindSpirit(form) && POWERS.loadMapped(perk, player, form);
    }

    public static int hungerDiscount(PlayerEntity player) {
        return player != null && isWindSpirit(FormUtils.getPlayerForm(player)) ? POWERS.hungerDiscount(player) : 0;
    }

    public static boolean hasLongPounce(PlayerEntity player) {
        // 上游节点已移除，用户确认暂时停用；旧存档残留也不能继续提供强化。
        return false;
    }

    public static double dashRange(double base, boolean enhanced) { return enhanced ? base * 1.5 : base; }
    public static double landingRadius(double base, boolean enhanced) { return enhanced ? base * 4.0 / 3.0 : base; }
    public static float landingDamage(float base, boolean enhanced) { return enhanced ? base * 4.0f / 3.0f : base; }

    private static Identifier addon(String path) { return new Identifier("ssc_addon", path); }
}
