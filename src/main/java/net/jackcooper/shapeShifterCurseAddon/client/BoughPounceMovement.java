package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;

public final class BoughPounceMovement {
    private record Step(PlayerPositionLookS2CPacket packet, Vec3d momentum) {}

    private static final ArrayDeque<Step> steps = new ArrayDeque<>();
    private static ClientPlayerEntity owner;
    private static Vec3d nextDestination;
    private static Vec3d nextMomentum;
    private static PlayerPositionLookS2CPacket applying;

    private BoughPounceMovement() {}

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(BoughStance.POUNCE_STEP, (client, handler, buf, sender) -> {
            Vec3d destination = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Vec3d momentum = buf.readableBytes() >= 3 * Double.BYTES
                    ? new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()) : Vec3d.ZERO;
            client.execute(() -> {
                if (client.getNetworkHandler() != handler || client.player == null) return;
                if (owner != client.player) clear();
                owner = client.player;
                nextDestination = destination;
                nextMomentum = momentum;
            });
        });
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            if (owner == null) return;
            if (owner != MinecraftClient.getInstance().player || owner.getWorld() != world) clear();
            else if (!steps.isEmpty()) applyStep(owner);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
    }

    public static boolean deferStep(ClientPlayerEntity player, PlayerPositionLookS2CPacket packet) {
        if (owner == null || packet == applying) return false;
        // Any ordinary teleport supersedes pounce steps still in transit.
        if (player != owner || nextDestination == null || packet.getX() != nextDestination.x
                || packet.getY() != nextDestination.y || packet.getZ() != nextDestination.z) {
            clear();
            return false;
        }
        nextDestination = null;
        steps.addLast(new Step(packet, nextMomentum));
        return true;
    }

    private static void applyStep(ClientPlayerEntity player) {
        double x = player.prevX, y = player.prevY, z = player.prevZ;
        double renderX = player.lastRenderX, renderY = player.lastRenderY, renderZ = player.lastRenderZ;
        Step step = steps.removeFirst();
        applying = step.packet;
        try {
            player.networkHandler.onPlayerPositionLook(applying);
        } finally {
            applying = null;
        }
        // Absolute teleports reset velocity. Restore the release only after its queued step is applied.
        if (step.momentum.lengthSquared() > 0) player.setVelocity(step.momentum);
        // Vanilla confirmed the actual position. Keep the start of this tick for the camera and body.
        player.prevX = x;
        player.prevY = y;
        player.prevZ = z;
        player.lastRenderX = renderX;
        player.lastRenderY = renderY;
        player.lastRenderZ = renderZ;
        if (steps.isEmpty() && nextDestination == null) owner = null;
    }

    private static void clear() {
        steps.clear();
        nextDestination = null;
        nextMomentum = null;
        owner = null;
    }
}
