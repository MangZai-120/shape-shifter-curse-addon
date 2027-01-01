/*
 * Copyright (c) 2027 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * SPDX-License-Identifier: LicenseRef-AGPLNC-1.0
 */
package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.client.hud.HudScaling;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.util.UIPositionUtils;

/** 沿用魔力条的 80×5 布局。每格独立选帧，五格共用一次绘制。 */
@Environment(EnvType.CLIENT)
final class FrostThornBar {
    private static final Identifier TEXTURE = new Identifier("ssc_addon", "textures/gui/frost_thorn_slot.png");
    private static final int COLUMNS = 12, ROWS = 14;
    private static final int SLOT_WIDTH = 16, SLOT_HEIGHT = 5;

    private FrostThornBar() {}

    static void render(DrawContext context, float tickDelta) {
        var client = MinecraftClient.getInstance();
        if (client.options.hudHidden || client.player == null || client.world == null
                || !FormUtils.isForm(client.player, FormIdentifiers.SNOW_FOX_FROSTSPINE)) return;
        HudScaling.render(context, 1, () -> {
            var position = UIPositionUtils.getManaBarPosition();
            drawSlots(context, position.getLeft(), position.getRight(), client.world.getTime(), tickDelta);
        });
    }

    private static void drawSlots(DrawContext context, int left, int y, long now, float tickDelta) {
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        var matrix = context.getMatrices().peek().getPositionMatrix();
        var buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        float phase = (now % 25 + tickDelta) / 25.0f;
        for (int i = 0; i < FrostSpikeManager.MAX_THORNS; i++) {
            // 第零列前两格为空槽、满槽。其余列按恢复宽度排列，第零行不带波纹。
            boolean ready = FrostSpikeClient.ready(i);
            int column = ready ? 0 : Math.min(11, (int)Math.ceil(FrostSpikeClient.recovery(i, now, tickDelta) * 12));
            int row = ready ? 1 : 0;
            if (column > 0 && !FrostSpikeClient.isForging()) {
                int front = (int)(phase * (column + 3));
                if (front < column + 2) row = front + 1;
            }
            int x = left + i * SLOT_WIDTH;
            float u0 = (float)column / COLUMNS, u1 = (float)(column + 1) / COLUMNS;
            float v0 = (float)row / ROWS, v1 = (float)(row + 1) / ROWS;
            buffer.vertex(matrix, x, y, 0).texture(u0, v0).next();
            buffer.vertex(matrix, x, y + SLOT_HEIGHT, 0).texture(u0, v1).next();
            buffer.vertex(matrix, x + SLOT_WIDTH, y + SLOT_HEIGHT, 0).texture(u1, v1).next();
            buffer.vertex(matrix, x + SLOT_WIDTH, y, 0).texture(u1, v0).next();
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }
}
