package net.jackcooper.shapeShifterCurseAddon.client.tutorial;

import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.jackcooper.shapeShifterCurseAddon.tutorial.SpellTutorialManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;

/** 只有当前连接中玩家点击研究台的教程按钮后，才允许打开浏览器。 */
public final class SpellTutorialClient {
    private static ClientPlayNetworkHandler requested;

    private SpellTutorialClient() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(SpellTutorialManager.OFFER, (client, handler, buf, sender) -> {
            if (buf.readableBytes() != 36) return;
            UUID nonce = buf.readUuid();
            buf.readUuid(); // 旧协议的世界标识。
            if (buf.readBoolean()) return; // 忽略旧服务端在登录时主动发送的提示。
            for (int i = 0; i < 3; i++) {
                if (buf.readUnsignedByte() >= 18) return;
            }
            client.execute(() -> {
                if (requested != handler) return;
                requested = null;
                if (!valid(client, handler) || client.currentScreen != null || client.getOverlay() != null) return;
                SpellTutorialWeb.open(client, () -> {
                    if (!valid(client, handler) || !ClientPlayNetworking.canSend(SpellTutorialManager.ACTION)) return;
                    var ack = PacketByteBufs.create();
                    ack.writeByte(1);
                    ack.writeUuid(nonce);
                    ClientPlayNetworking.send(SpellTutorialManager.ACTION, ack);
                });
            });
        });
        AbilityVisualLifecycle.onDisconnect((handler, client) -> {
            if (requested == handler) requested = null;
        });
    }

    private static boolean valid(MinecraftClient client, ClientPlayNetworkHandler handler) {
        return client.getNetworkHandler() == handler && client.world != null
                && client.player != null && client.player.isAlive();
    }

    public static void replay() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !ClientPlayNetworking.canSend(SpellTutorialManager.ACTION)) return;
        requested = client.getNetworkHandler();
        client.player.closeHandledScreen();
        var packet = PacketByteBufs.create();
        packet.writeByte(0);
        ClientPlayNetworking.send(SpellTutorialManager.ACTION, packet);
    }
}
