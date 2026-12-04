package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.BanishmentShellRenderer;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentArena;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class BanishmentClient {
    private static final int BLUE = 0x428DFF;
    private static final int RED = 0xFF414A;
    private static final int GREEN = 0x42ED80;
    private static Map<UUID, BanishmentArena> participants = Map.of();
    private static Identifier dimension;

    private BanishmentClient() {}

    static void register() {
        Banishment.clientArena = entity -> entity.getWorld().getRegistryKey().getValue().equals(dimension)
                ? participants.get(entity.getUuid()) : null;
        Banishment.clientActive = () -> !participants.isEmpty();
        ClientPlayNetworking.registerGlobalReceiver(Banishment.STATE, (client, handler, buffer, sender) -> {
            Identifier world = buffer.readIdentifier();
            int count = buffer.readVarInt();
            // Each entry contains two UUIDs and three doubles.
            if (count < 0 || count > buffer.readableBytes() / 56) return;
            Map<UUID, BanishmentArena> snapshot = new HashMap<>();
            for (int i = 0; i < count; i++) {
                BanishmentArena arena = BanishmentArena.read(buffer);
                snapshot.put(arena.caster, arena);
                snapshot.put(arena.target, arena);
            }
            client.execute(() -> {
                if (client.getNetworkHandler() == handler) {
                    dimension = world;
                    participants = snapshot;
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            participants = Map.of();
            dimension = null;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(BanishmentClient::render);
        WorldRenderEvents.LAST.register(BanishmentShellRenderer::render);
    }

    public static boolean hideModel(Entity entity) {
        return !participants.isEmpty() && Banishment.separated(MinecraftClient.getInstance().player, entity);
    }

    private static void render(WorldRenderContext context) {
        if (participants.isEmpty() || context.consumers() == null || !context.world().getRegistryKey().getValue().equals(dimension)) return;
        PlayerEntity viewer = MinecraftClient.getInstance().player;
        if (viewer == null) return;
        BanishmentArena own = Banishment.arena(viewer);
        Vec3d camera = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        VertexConsumer vertices = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        for (PlayerEntity player : context.world().getPlayers()) {
            BanishmentArena other = Banishment.arena(player);
            if (own == other) continue;
            int color = own != null ? GREEN : player.getUuid().equals(other.caster) ? BLUE : RED;
            Vec3d pos = player.getLerpedPos(context.tickDelta()).subtract(camera);
            matrices.push();
            matrices.translate(pos.x, pos.y + player.getHeight() * 0.65, pos.z);
            matrices.multiply(context.camera().getRotation());
            drawOrb(vertices, matrices.peek().getPositionMatrix(), color, player.age + context.tickDelta());
            matrices.pop();
        }
    }

    // The motes share the interpolated chest position every frame, even while sprinting or falling.
    private static void drawOrb(VertexConsumer vertices, Matrix4f matrix, int color, float age) {
        int red = color >> 16, green = (color >> 8) & 255, blue = color & 255;
        for (int i = 0; i < 36; i++) {
            double height = 1 - (2 * i + 1) / 36.0;
            double ring = Math.sqrt(1 - height * height);
            double angle = i * 2.39996323 + age * 0.045;
            float x = (float) (0.23 * ring * Math.cos(angle));
            float y = (float) (0.23 * height);
            float z = (float) (0.23 * ring * Math.sin(angle));
            float size = 0.022f + 0.012f * (1 + z / 0.23f);
            vertices.vertex(matrix, x - size, y, z).color(red, green, blue, 215).next();
            vertices.vertex(matrix, x, y - size, z).color(red, green, blue, 215).next();
            vertices.vertex(matrix, x + size, y, z).color(red, green, blue, 215).next();
            vertices.vertex(matrix, x, y + size, z).color(red, green, blue, 215).next();
        }
    }
}
