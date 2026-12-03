package net.jackcooper.shapeShifterCurseAddon.client;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.mixin.networking.client.accessor.ClientLoginNetworkHandlerAccessor;
import net.jackcooper.shapeShifterCurseAddon.network.NetworkCompatibility;
import net.minecraft.client.network.ClientLoginNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.network.ClientConnection;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Direct login confirmation is consumed by the first GameJoin. A proxy can reuse the connection for another backend. */
@Environment(EnvType.CLIENT)
public final class NetworkCompatibilityClient {
    private static final Identifier REGISTER_CHANNEL = new Identifier("minecraft", "register");
    private static final Set<ClientConnection> CONFIRMED =
            Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static final Set<ClientConnection> LOGIN_CONFIRMED =
            Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static boolean initialized;

    private NetworkCompatibilityClient() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        ClientLoginConnectionEvents.INIT.register((handler, client) -> LOGIN_CONFIRMED.remove(connection(handler)));
        ClientLoginConnectionEvents.DISCONNECT.register((handler, client) -> LOGIN_CONFIRMED.remove(connection(handler)));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ClientConnection connection = handler.getConnection();
            if (LOGIN_CONFIRMED.remove(connection)) CONFIRMED.add(connection);
            else CONFIRMED.remove(connection);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CONFIRMED.remove(handler.getConnection()));
        ClientLoginNetworking.registerGlobalReceiver(NetworkCompatibility.QUERY, (client, handler, buffer, listeners) -> {
            ClientConnection connection = connection(handler);
            if (NetworkCompatibility.readRevision(buffer) != NetworkCompatibility.ENTITY_WIRE_REVISION) {
                LOGIN_CONFIRMED.remove(connection);
                connection.disconnect(NetworkCompatibility.serverUpdateRequired());
                return CompletableFuture.completedFuture(null);
            }
            LOGIN_CONFIRMED.add(connection);
            var response = PacketByteBufs.create();
            NetworkCompatibility.writeRevision(response);
            return CompletableFuture.completedFuture(response);
        });
        ClientPlayNetworking.registerGlobalReceiver(NetworkCompatibility.PLAY_QUERY, (client, handler, buffer, sender) -> {
            boolean hasHeader = buffer.readableBytes() > Long.BYTES;
            long id = hasHeader ? buffer.readLong() : 0;
            boolean registerChannels = hasHeader && buffer.readBoolean();
            int revision = NetworkCompatibility.readRevision(buffer);
            client.execute(() -> {
                if (client.getNetworkHandler() != handler) return;
                ClientConnection connection = handler.getConnection();
                if (!hasHeader || revision != NetworkCompatibility.ENTITY_WIRE_REVISION) {
                    CONFIRMED.remove(connection);
                    connection.disconnect(NetworkCompatibility.serverUpdateRequired());
                    return;
                }
                CONFIRMED.add(connection);
                if (registerChannels) {
                    // The login mod may have discarded Fabric's initial minecraft:register before authentication.
                    String channels = ClientPlayNetworking.getReceived().stream()
                            .filter(channel -> NetworkCompatibility.isSscaNamespace(channel.getNamespace()))
                            .map(Identifier::toString).collect(Collectors.joining("\0"));
                    var registration = PacketByteBufs.create();
                    registration.writeBytes(channels.getBytes(StandardCharsets.US_ASCII));
                    sender.sendPacket(REGISTER_CHANNEL, registration);
                }
                var reply = PacketByteBufs.create();
                reply.writeLong(id);
                NetworkCompatibility.writeRevision(reply);
                sender.sendPacket(NetworkCompatibility.PLAY_QUERY, reply);
            });
        });
    }

    /**
     * Called on the client thread before applying an SSCA entity's metadata. This closes the
     * ordering gap if an old server sends metadata before its channel registration packet.
     * Vanilla/other-mod entities and servers without SSCA remain unrestricted.
     */
    public static boolean allowEntityMetadata(ClientConnection connection, Entity entity) {
        return entity == null || allowEntityType(connection, entity.getType());
    }

    /** The same check before constructing a remote SSCA entity, without consulting mutable world state. */
    public static boolean allowEntityType(ClientConnection connection, EntityType<?> type) {
        if (!NetworkCompatibility.isSscaNamespace(Registries.ENTITY_TYPE.getId(type).getNamespace())) return true;
        if (!NetworkCompatibility.rejectUnconfirmedServer(CONFIRMED.contains(connection), true)) return true;
        connection.disconnect(NetworkCompatibility.serverUpdateRequired());
        return false;
    }

    public static boolean isConfirmed(ClientConnection connection) {
        return CONFIRMED.contains(connection);
    }

    private static ClientConnection connection(ClientLoginNetworkHandler handler) {
        return ((ClientLoginNetworkHandlerAccessor) handler).getConnection();
    }
}
