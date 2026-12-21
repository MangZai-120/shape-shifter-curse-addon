package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Local contact feedback. Only successful entity impacts need a server notification. */
public final class OrcafisImpact {
    private static float start = -1, lateral, forward, strength;
    private static int playerId;

    private OrcafisImpact() {}

    static void register() {
        HudRenderCallback.EVENT.register(OrcafisImpact::draw);
        ClientPlayNetworking.registerGlobalReceiver(OrcafisBabySkills.IMPACT, (client, handler, buf, sender) -> {
            if (buf.readableBytes() != 2) return;
            float yaw = buf.readByte() * (360f / 256);
            float speed = buf.readUnsignedByte() / 255f;
            client.execute(() -> {
                if (client.getNetworkHandler() == handler) pulse(client, yaw, speed);
            });
        });
    }

    static void clear() {
        start = -1;
    }

    static void wall(Vec3d contact) {
        float yaw = (float) Math.toDegrees(Math.atan2(-contact.x, contact.z));
        pulse(MinecraftClient.getInstance(), yaw, (float) contact.horizontalLength());
    }

    private static void pulse(MinecraftClient client, float yaw, float speed) {
        var player = client.player;
        if (player == null || client.getCameraEntity() != player || !player.isAlive()
                || player.isSpectator() || !OrcafisBabyForm.is(player)) return;
        float now = player.age + client.getTickDelta();
        // Collapse a crowd or an entity pinned against a wall into one kick.
        if (start >= 0 && playerId == player.getId() && now >= start && now - start < 4) return;
        playerId = player.getId();
        start = now;
        float angle = (yaw - client.gameRenderer.getCamera().getYaw()) * MathHelper.RADIANS_PER_DEGREE;
        lateral = MathHelper.sin(angle);
        forward = MathHelper.cos(angle);
        strength = .48f + .52f * Math.min(1, speed / .65f);
    }

    private static float elapsed(MinecraftClient client, float delta) {
        var player = client.player;
        if (player != null && player.getId() == playerId && player.isAlive() && client.getCameraEntity() == player) {
            float time = player.age + delta - start;
            if (time >= 0 && time < 7) return time;
        }
        clear();
        return 7;
    }

    public static void shake(MatrixStack matrices, float delta) {
        if (start < 0) return;
        var client = MinecraftClient.getInstance();
        float t = elapsed(client, delta) / 5;
        if (t >= 1) return;
        float scale = client.options.getDistortionEffectScale().getValue().floatValue();
        if (scale <= 0) return;
        float kick = scale * strength * (1 - t) * (1 - t) * MathHelper.cos(t * MathHelper.PI * 3);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(kick * (.24f + .62f * forward)));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-kick * lateral * .95f));
    }

    private static void draw(DrawContext context, float delta) {
        if (start < 0) return;
        var client = MinecraftClient.getInstance();
        float fade = 1 - elapsed(client, delta) / 7;
        if (fade <= 0 || client.options.hudHidden || client.options.getDistortionEffectScale().getValue() > 0) return;
        float width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        boolean side = Math.abs(lateral) > Math.abs(forward);
        float span = side ? height : width;
        float angle = side ? (lateral > 0 ? 90 : -90) : (forward > 0 ? 0 : 180);
        float offset = side ? (lateral > 0 ? -forward : forward) : (forward > 0 ? lateral : -lateral);
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(width / 2, height / 2, 0);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        matrices.translate(offset * span * .46f, -(side ? width : height) / 2, 0);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        VertexConsumer vertices = context.getVertexConsumers().getBuffer(RenderLayer.getGui());
        float radius = Math.min(span * .34f, height * .48f);
        float depth = height * .084f;
        float alpha = fade * fade * (3 - 2 * fade) * strength;
        float rim = Math.max(1.5f, height * .009f);
        // A short white crest and a tapered blue wash, in one GUI batch.
        for (int i = -10; i < 10; i++) {
            float a = i / 10f, b = (i + 1) / 10f;
            float left = 1 - a * a, right = 1 - b * b;
            int ca = (int) (244 * alpha * left * left), cb = (int) (244 * alpha * right * right);
            float x0 = a * radius, x1 = b * radius;
            vertices.vertex(matrix, x0, 0, 0).color(241, 255, 255, ca).next();
            vertices.vertex(matrix, x0, rim * left, 0).color(92, 224, 255, ca).next();
            vertices.vertex(matrix, x1, rim * right, 0).color(92, 224, 255, cb).next();
            vertices.vertex(matrix, x1, 0, 0).color(241, 255, 255, cb).next();
            vertices.vertex(matrix, x0, rim * left, 0).color(92, 224, 255, ca).next();
            vertices.vertex(matrix, x0, depth * left, 0).color(41, 141, 255, 0).next();
            vertices.vertex(matrix, x1, depth * right, 0).color(41, 141, 255, 0).next();
            vertices.vertex(matrix, x1, rim * right, 0).color(92, 224, 255, cb).next();
        }
        matrices.pop();
        context.draw();
    }
}
