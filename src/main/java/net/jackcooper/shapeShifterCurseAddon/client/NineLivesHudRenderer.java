/*
 * Copyright (c) 2026 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * Licensed under the GNU Affero General Public License v3.0 (AGPL-3.0).
 */
package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.client.mana.SimpleResourceBarRenderer;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;

/**
 * 朔望「九命」剩余命数 HUD 渲染（9 格圆点条，仿寄生果蝠种子条分层贴图）。
 * 素材由种子条裁剪得到。横纵坐标均复用主模组魔力条布局，支持锚点和 X/Y 偏移。
 */
@Environment(EnvType.CLIENT)
public final class NineLivesHudRenderer extends SimpleResourceBarRenderer {
    private static final Identifier TEX_EMPTY = new Identifier("ssc_addon", "textures/gui/form_ocelot_nova_nine_lives_empty.png");
    private static final Identifier TEX_FULL = new Identifier("ssc_addon", "textures/gui/form_ocelot_nova_nine_lives_full.png");
    /** 命数条尺寸：76 像素宽 × 5 像素高，与实际贴图一致。 */
    private static final int TEX_WIDTH = 76;
    private static final Identifier PAWS = new Identifier("ssc_addon", "textures/gui/nova_paws.png");

    @Override
    protected void drawDetails(DrawContext context, int x, int y, int w, double fraction) {
        if (fraction >= 1) return;
        var client = MinecraftClient.getInstance();
        int progress = PowerUtils.getClientResourceValue(client.player, FormIdentifiers.OCELOT_NOVA_PAWS);
        int left = x + w + 3;
        if (left + 29 > client.getWindow().getScaledWidth()) left = x - 32;
        for (int i = 0; i < 3; i++) {
            context.drawTexture(PAWS, left + i * 10, Math.max(0, y - 2), 0, i < progress ? 9 : 0, 9, 9, 9, 18);
        }
    }

    public static void register() {
        HudRenderCallback.EVENT.register(new NineLivesHudRenderer());
    }

    @Override
    protected Identifier resourceId() {
        return FormIdentifiers.OCELOT_NOVA_NINE_LIVES;
    }

    @Override
    protected Identifier texFull() {
        return TEX_FULL;
    }

    @Override
    protected Identifier texEmpty() {
        return TEX_EMPTY;
    }

    @Override
    protected int width() {
        return TEX_WIDTH;
    }

    /** 必须真正拥有该 power 才渲染。 */
    @Override
    protected boolean requirePower() {
        return true;
    }

}
