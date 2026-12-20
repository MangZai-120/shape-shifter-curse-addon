package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabyTargets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

final class OrcafisBabyDebugRenderer {
    private OrcafisBabyDebugRenderer() {}

    static void render(WorldRenderContext context) {
        var client = MinecraftClient.getInstance();
        if (!client.getEntityRenderDispatcher().shouldRenderHitboxes() || client.hasReducedDebugInfo()
                || context.consumers() == null) return;
        Vec3d camera = context.camera().getPos();
        for (var player : context.world().getPlayers()) {
            if (player.isInvisible() || player == context.camera().getFocusedEntity() && !context.camera().isThirdPerson()) continue;
            Box[] parts = OrcafisBabyTargets.parts(player);
            if (parts == null) continue;
            var lines = context.consumers().getBuffer(RenderLayer.getLines());
            Vec3d offset = player.getLerpedPos(context.tickDelta()).subtract(player.getPos()).subtract(camera);
            for (Box part : parts) {
                WorldRenderer.drawBox(context.matrixStack(), lines, part.offset(offset), .25f, .9f, 1f, 1f);
            }
        }
    }
}
