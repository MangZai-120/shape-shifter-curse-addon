package net.jackcooper.shapeShifterCurseAddon.compat;

import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

/** Nova effects over the shared original ocelot purchase records. */
public final class NovaPerks {
    public static final Identifier METABOLISM_1 = addon("perk_ocelot_nova_metabolism_1");
    public static final Identifier METABOLISM_2 = addon("perk_ocelot_nova_metabolism_2");
    public static final Identifier OVERLOAD = addon("perk_ocelot_nova_metabolic_overload");
    public static final Identifier LONG_POUNCE = addon("perk_ocelot_nova_long_pounce");

    private static final OcelotPerkPowers POWERS = new OcelotPerkPowers(METABOLISM_1, METABOLISM_2, OVERLOAD, LONG_POUNCE);

    private NovaPerks() { }

    public static boolean isNova(IForm form) {
        return form != null && FormIdentifiers.OCELOT_NOVA.equals(form.getFormID());
    }

    public static Identifier effectivePower(Identifier power) {
        return POWERS.effectivePower(power);
    }

    public static boolean loadMapped(NormalPerk perk, PlayerEntity player, IForm form) {
        return isNova(form) && POWERS.loadMapped(perk, player, form);
    }

    public static int hungerDiscount(PlayerEntity player) {
        return player != null && isNova(FormUtils.getPlayerForm(player)) ? POWERS.hungerDiscount(player) : 0;
    }

    public static boolean hasLongPounce(PlayerEntity player) {
        // 上游节点已移除，用户确认暂时停用；旧存档残留也不能继续提供强化。
        return false;
    }

    public static double horizontalSpeed(double base, boolean enhanced) { return enhanced ? base * 1.25 : base; }
    public static int fullCooldown(int base, boolean enhanced) { return enhanced ? (int) Math.round(base * 0.8) : base; }
    public static int singleCooldown(int base, boolean enhanced) { return enhanced ? (int) Math.round(base * 5.0 / 6.0) : base; }

    private static Identifier addon(String path) { return new Identifier("ssc_addon", path); }
}
