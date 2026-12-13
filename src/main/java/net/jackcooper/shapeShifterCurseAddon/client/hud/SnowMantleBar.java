package net.jackcooper.shapeShifterCurseAddon.client.hud;

import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMeleeSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.client.screen.BarPositionEditorScreen;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonConfig;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class SnowMantleBar {
    private static final int STEP = 7;
    public static final int WIDTH = SnowMeleeSkills.MANTLE_STRENGTH * STEP - 1;
    public static final int HEIGHT = 5;

    private SnowMantleBar() {}

    public static void render(DrawContext context, float tickDelta) {
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.currentScreen instanceof BarPositionEditorScreen
                || !SSCAddonConfig.client().showSnowMantleBar || !FormUtils.isSnowFoxSP(client.player)) return;
        int points = SnowMemorySkills.mantlePoints(client.player);
        if (points > 0) HudScaling.render(context, HudScaling.MANTLE, () -> draw(context, points));
    }

    public static void draw(DrawContext context, int points) {
        var box = HudScaling.raw(HudScaling.MANTLE);
        int top = box.y();
        for (int i = 0; i < SnowMeleeSkills.MANTLE_STRENGTH; i++) {
            int left = box.x() + i * STEP;
            context.fill(left, top, left + STEP - 1, top + HEIGHT, 0xe5173149);
            if (i < points) {
                context.fill(left + 1, top + 1, left + STEP - 2, top + HEIGHT - 1, 0xff70d8ef);
                context.fill(left + 1, top + 1, left + STEP - 2, top + 2, 0xffe1ffff);
            }
        }
    }
}
