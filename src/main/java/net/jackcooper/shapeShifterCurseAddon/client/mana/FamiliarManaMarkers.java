package net.jackcooper.shapeShifterCurseAddon.client.mana;

import net.jackcooper.shapeShifterCurseAddon.power.FamiliarManaShieldPower;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;
import net.onixary.shapeShifterCurseFabric.util.UIPositionUtils;

/** Draw within SSC's 80×5 mana bar and SSCA's two-pixel HUD margins. */
public final class FamiliarManaMarkers {
    private static final int WIDTH = 80;

    private FamiliarManaMarkers() {}

    public static void draw(DrawContext context, PlayerEntity player) {
        double max = ManaUtils.getPlayerMaxMana(player);
        if (max <= 0) return;
        var pos = UIPositionUtils.getManaBarPosition();
        int x = pos.getLeft();
        int y = pos.getRight();
        marker(context, x, y, FamiliarManaShieldPower.START_MANA / max, 0xFFFFFFFF);
        marker(context, x, y, FamiliarManaShieldPower.FULL_MANA / max, 0xFF70F7FF);
        marker(context, x, y, 0.8, 0xFFFFD460);
    }

    private static void marker(DrawContext context, int x, int y, double fraction, int color) {
        if (fraction > 1) return;
        int center = x + (int) Math.ceil(WIDTH * fraction);
        context.fill(center - 2, y - 2, center + 2, y + 1, 0xEB151A28);
        context.fill(center - 1, y - 1, center + 1, y + 2, color);
        context.fill(center - 2, y + 4, center + 2, y + 7, 0xEB151A28);
        context.fill(center - 1, y + 3, center + 1, y + 6, color);
    }
}
