package net.jackcooper.shapeShifterCurseAddon.compat;

import net.minecraft.entity.player.PlayerEntity;

/** The same moisture-bar visibility rule for the vanilla and Forge HUDs. */
public final class MoistureHudRules {
    private MoistureHudRules() {}

    public static boolean requiresBar(PlayerEntity player) {
        return MoistureWaterRecovery.hasActiveWaterBreathing(player);
    }
}
