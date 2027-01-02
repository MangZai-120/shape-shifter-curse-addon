package net.jackcooper.shapeShifterCurseAddon.compat;

import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

/** 进化美西螈共享原购买记录；强化现有能力，原进化天赋继续决定技能是否开放。 */
public final class UpgradeAxolotlPerks {
    public static final Identifier VEGETATION = addon("perk_upgrade_axolotl_vegetation");
    public static final Identifier DRY_TOLERANCE = addon("perk_upgrade_axolotl_dry_tolerance");
    public static final Identifier PROPULSION = addon("perk_upgrade_axolotl_propulsion_efficiency");
    public static final Identifier WAVE = addon("perk_upgrade_axolotl_wave_efficiency");
    public static final Identifier WATER_MAGIC = addon("perk_upgrade_axolotl_water_magic_efficiency");
    public static final Identifier TIDAL_PULL = addon("perk_upgrade_axolotl_tidal_pull");
    private static final Identifier BASE_DRAIN = addon("form_upgrade_axolotl_moisture_drain");
    private static final Identifier BASE_PROPULSION = addon("form_upgrade_axolotl_sprint_jump");
    private static final int SPEAR_AIR_REDUCTION = 8;
    private static final double LAND_AIR_MULTIPLIER = 0.5;
    private static final BalanceReader BAL = new BalanceReader("abilities.upgrade_axolotl_perks");

    private UpgradeAxolotlPerks() { }

    public static boolean isSupported(IForm form) {
        return form != null && FormIdentifiers.UPGRADE_AXOLOTL.equals(form.getFormID());
    }

    static boolean loadMapped(PerkPowers perk, IForm form) {
        if (!isSupported(form) || !RegPerks.getPerkTree(RegPerks.T_Axolotl3PerkTree).getAllPerks().contains(perk.id)) return false;
        if (perk.superseded(RegPerks.P_AxolotlMoistureReturn_1, RegPerks.P_AxolotlMoistureReturn_2)) return true;
        perk.removeAll();
        if (RegPerks.P_AxolotlVegetation.equals(perk.id)) perk.remove(BASE_DRAIN);
        if (RegPerks.P_AxolotlPropulsionEfficiency.equals(perk.id)) perk.remove(BASE_PROPULSION);
        perk.addMapped(added -> switch (added.toString()) {
            case "shape-shifter-curse:perks/axolotl_vegetation" -> VEGETATION;
            case "shape-shifter-curse:perks/axolotl_dry_tolerance" -> DRY_TOLERANCE;
            case "shape-shifter-curse:perks/axolotl_propulsion_efficiency" -> PROPULSION;
            case "shape-shifter-curse:perks/axolotl_wave_efficiency" -> WAVE;
            case "shape-shifter-curse:perks/axolotl_water_magic_efficiency" -> WATER_MAGIC;
            case "shape-shifter-curse:perks/axolotl_tidal_pull" -> TIDAL_PULL;
            default -> added;
        });
        return true;
    }

    public static boolean enabled(PlayerEntity player, Identifier id) {
        return player != null && isSupported(FormUtils.getPlayerForm(player)) && PowerUtils.isActive(player, id);
    }

    /** 与服务端扣费及客户端可用性判定共用，配置下限为零。 */
    public static int spearAirCost(PlayerEntity player, int base) {
        return Math.max(0, base - (enabled(player, WATER_MAGIC) ? BAL.i("spear_air_reduction", SPEAR_AIR_REDUCTION) : 0));
    }

    public static int landDashAirCost(PlayerEntity player, int base) {
        return enabled(player, WAVE) ? Math.max(0, (int) Math.ceil(base * BAL.d("land_air_multiplier", LAND_AIR_MULTIPLIER))) : Math.max(0, base);
    }

    private static Identifier addon(String path) { return new Identifier("ssc_addon", path); }
}
