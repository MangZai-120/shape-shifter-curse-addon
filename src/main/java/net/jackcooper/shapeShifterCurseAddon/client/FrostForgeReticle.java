/*
 * Copyright (c) 2027 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * SPDX-License-Identifier: LicenseRef-AGPLNC-1.0
 */
package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity.AimSample;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** 把凝棘射线投到当前视野。采用实际视场角，和原版十字一样不随走路晃动。 */
@Environment(EnvType.CLIENT)
public final class FrostForgeReticle {
    private static final Identifier FRAME = new Identifier("ssc_addon", "textures/gui/frost_forge_reticle.png");
    private static final int SIZE = 13;
    private static final Vector3f LOCAL = new Vector3f();
    private static int arrayId = -1;
    private static float x, y, depth;
    private static AimSample projected;
    private static AimSample displayed;

    private FrostForgeReticle() {}

    static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(FrostForgeReticle::project);
    }

    static void clear() {
        arrayId = -1;
        projected = displayed = null;
    }

    static AimSample displayedSample() {
        return displayed;
    }

    private static void project(WorldRenderContext context) {
        projected = displayed = null;
        if (!FrostSpikeClient.isForging()) return;
        var client = MinecraftClient.getInstance();
        var player = client.player;
        if (player == null || context.camera().getFocusedEntity() != player || client.options.hudHidden) return;
        var world = context.world();
        FrostArrayEntity array;
        if (world.getEntityById(arrayId) instanceof FrostArrayEntity cached && !cached.isRemoved()
                && cached.getTrackedOwnerId() == player.getId()) {
            array = cached;
        } else {
            var nearby = world.getEntitiesByClass(FrostArrayEntity.class, player.getBoundingBox().expand(6),
                    a -> a.getTrackedOwnerId() == player.getId() && !a.isRemoved());
            if (nearby.isEmpty()) return;
            array = nearby.get(0);
            arrayId = array.getId();
        }

        Vec3d offset = array.aimOffset(context.tickDelta());
        if (offset.lengthSquared() < 1.0e-8) return;
        LOCAL.set((float)offset.x, (float)offset.y, (float)offset.z);
        context.camera().getRotation().transformInverse(LOCAL);
        // 1.20.1 的 Camera 以 +Z 为前、+X 为左，屏幕的横坐标向右递增。
        x = -LOCAL.x * context.projectionMatrix().m00();
        y = -LOCAL.y * context.projectionMatrix().m11();
        depth = LOCAL.z;
        projected = array.displayedSample(context.tickDelta());
    }

    /** 在原版十字使用的反色混合状态内绘制，保留原准星及攻击冷却指示器。 */
    public static void draw(DrawContext context) {
        if (projected == null || !FrostSpikeClient.isForging()) return;
        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        int left = (width - 15) / 2 + 1, top = (height - 15) / 2 + 1;
        if (left <= 0 || top <= 0) return;
        float dx = x * width * .5f, dy = y * height * .5f;
        // 甩出视野时沿原方位停在屏幕边缘，避免背后的方向被透视除法翻转。
        if (depth <= 0 && Math.abs(dx) + Math.abs(dy) < 1.0e-3f) dx = 1;
        float divisor = Math.max(depth, Math.max(Math.abs(dx) / left, Math.abs(dy) / top));
        int px = left + Math.round(dx / divisor);
        int py = top + Math.round(dy / divisor);
        context.drawTexture(FRAME, px, py, 0, 0, SIZE, SIZE, SIZE, SIZE);
        displayed = projected;
    }
}
