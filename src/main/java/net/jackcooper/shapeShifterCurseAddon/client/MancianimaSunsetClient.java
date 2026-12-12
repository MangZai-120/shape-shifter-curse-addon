package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaSunset;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;

public final class MancianimaSunsetClient {
    private static ClientPlayerEntity recipient;
    private static long expiresAt;

    private MancianimaSunsetClient() {}

    public static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> recipient = null);
        ClientPlayNetworking.registerGlobalReceiver(MancianimaSunset.BLINDNESS, (client, handler, buf, sender) -> {
            var dimension = buf.readIdentifier();
            var victim = buf.readUuid();
            int duration = buf.readVarInt();
            client.execute(() -> {
                if (client.getNetworkHandler() != handler || client.world == null || client.player == null
                        || !client.world.getRegistryKey().getValue().equals(dimension)
                        || !client.player.getUuid().equals(victim)) return;
                recipient = duration > 0 ? client.player : null;
                expiresAt = client.world.getTime() + duration;
            });
        });
    }

    static float blindnessStrength(Entity viewer) {
        if (recipient == null) return 0;
        var client = MinecraftClient.getInstance();
        if (recipient != client.player || recipient.getWorld() != client.world || !recipient.isAlive()
                || client.world.getTime() >= expiresAt) {
            recipient = null;
            return 0;
        }
        return viewer == recipient ? Math.min(1f, (expiresAt - client.world.getTime()) / 20f) : 0f;
    }
}
