package net.jackcooper.shapeShifterCurseAddon.network;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.mixin.networking.accessor.ServerLoginNetworkHandlerAccessor;
import net.fabricmc.fabric.mixin.networking.accessor.ServerPlayNetworkHandlerAccessor;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.compat.EasyAuthBalanceCompatibility;
import net.minecraft.entity.Entity;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Negotiate the entity layout at login, or before starting entity tracking on a proxied connection. */
public final class NetworkCompatibility {
    public static final Identifier QUERY = new Identifier("ssc_addon", "entity_wire_revision");
    public static final Identifier PLAY_QUERY = new Identifier("ssc_addon", "play_entity_wire_revision");
    public static final int ENTITY_WIRE_REVISION = 3;
    public static final String FIRST_COMPATIBLE_VERSION = "8.0.1-dev.99";
    private static final ConcurrentMap<ServerLoginNetworkHandler, CompletableFuture<Void>> PENDING = new ConcurrentHashMap<>();
    private static final Set<ClientConnection> DEFERRED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final ConcurrentMap<ServerPlayNetworkHandler, PlayQuery> PLAY_QUERIES = new ConcurrentHashMap<>();
    private static final long PLAY_RETRY_MS = 60_000L;
    private static boolean initialized;

    private static final class PlayQuery {
        final long id = ThreadLocalRandom.current().nextLong();
        long nextAttemptAt = Util.getMeasuringTimeMs();
    }

    private NetworkCompatibility() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        ServerLoginNetworking.registerGlobalReceiver(QUERY, (server, handler, understood, buffer, synchronizer, sender) -> {
            CompletableFuture<Void> validation = PENDING.remove(handler);
            if (validation != null && !understood) {
                DEFERRED.add(((ServerLoginNetworkHandlerAccessor) handler).getConnection());
                validation.complete(null);
                return;
            }
            if (validation != null && accepts(understood, buffer)) {
                validation.complete(null);
                return;
            }
            // The gate was installed before sending, so removing Fabric's outstanding query
            // cannot let a server tick enter PLAY while this Netty callback is still running.
            server.execute(() -> {
                handler.disconnect(clientUpdateRequired());
                if (validation != null) validation.complete(null);
            });
        });
        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) -> {
            var validation = new CompletableFuture<Void>();
            PENDING.put(handler, validation);
            synchronizer.waitFor(validation);
            var query = PacketByteBufs.create();
            writeRevision(query);
            sender.sendPacket(QUERY, query);
        });
        ServerLoginConnectionEvents.DISCONNECT.register((handler, server) -> {
            CompletableFuture<Void> validation = PENDING.remove(handler);
            if (validation != null) validation.cancel(false);
            DEFERRED.remove(((ServerLoginNetworkHandlerAccessor) handler).getConnection());
        });

        ServerPlayConnectionEvents.INIT.register((handler, server) -> {
            if (DEFERRED.remove(((ServerPlayNetworkHandlerAccessor) handler).getConnection())) {
                PLAY_QUERIES.put(handler, new PlayQuery());
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PLAY_QUERIES.remove(handler));
        ServerLifecycleEvents.SERVER_STOPPED.register(server ->
                PLAY_QUERIES.keySet().removeIf(handler -> handler.player.getServer() == server));
        ServerTickEvents.END_SERVER_TICK.register(NetworkCompatibility::tickPlayQueries);
        ServerPlayNetworking.registerGlobalReceiver(PLAY_QUERY, (server, player, handler, buffer, sender) -> {
            if (buffer.readableBytes() < Long.BYTES) return;
            long id = buffer.readLong();
            int revision = readRevision(buffer);
            server.execute(() -> {
                PlayQuery query = PLAY_QUERIES.get(handler);
                if (query == null || query.id != id || handler.player.isDisconnected()) return;
                if (revision != ENTITY_WIRE_REVISION) {
                    handler.disconnect(clientUpdateRequired());
                    return;
                }
                // A protocol reply does not authenticate the player's account.
                if (!EasyAuthBalanceCompatibility.canSynchronize(handler.player)
                        || needsPlayChannelRegistration(handler.player)) return;
                PLAY_QUERIES.remove(handler);
                // A stationary player must see nearby entities immediately after confirming.
                handler.player.getServerWorld().getChunkManager().updatePosition(handler.player);
            });
        });
    }

    private static void tickPlayQueries(MinecraftServer server) {
        if (PLAY_QUERIES.isEmpty()) return;
        long now = Util.getMeasuringTimeMs();
        PLAY_QUERIES.forEach((handler, query) -> {
            ServerPlayerEntity player = handler.player;
            if (now < query.nextAttemptAt || player.getServer() != server || player.isDisconnected()
                    || server.getPlayerManager().getPlayer(player.getUuid()) != player) return;
            query.nextAttemptAt = now + PLAY_RETRY_MS;
            var offer = PacketByteBufs.create();
            offer.writeLong(query.id);
            offer.writeBoolean(needsPlayChannelRegistration(player));
            writeRevision(offer);
            ServerPlayNetworking.send(player, PLAY_QUERY, offer);
        });
    }

    private static boolean needsPlayChannelRegistration(ServerPlayerEntity player) {
        return !ServerPlayNetworking.canSend(player, PLAY_QUERY)
                || !ServerPlayNetworking.canSend(player, BalanceIntegration.PACKET_BALANCE_S2C);
    }

    public static boolean awaitingEntityRevision(ServerPlayerEntity player, Entity entity) {
        return !PLAY_QUERIES.isEmpty() && player.networkHandler != null && PLAY_QUERIES.containsKey(player.networkHandler)
                && isSscaNamespace(Registries.ENTITY_TYPE.getId(entity.getType()).getNamespace());
    }

    public static void writeRevision(PacketByteBuf buffer) {
        buffer.writeVarInt(ENTITY_WIRE_REVISION);
    }

    /** A frame has exactly one positive revision and no optional/trailing data. */
    public static int readRevision(PacketByteBuf buffer) {
        if (buffer == null || buffer.readableBytes() < 1 || buffer.readableBytes() > 5) return -1;
        try {
            int revision = buffer.readVarInt();
            return revision > 0 && !buffer.isReadable() ? revision : -1;
        } catch (RuntimeException malformed) {
            return -1;
        }
    }

    public static boolean accepts(boolean understood, PacketByteBuf buffer) {
        return understood && readRevision(buffer) == ENTITY_WIRE_REVISION;
    }

    /** Missing SSCA on the remote server is distinct from an unnegotiated SSCA server. */
    public static boolean rejectUnconfirmedServer(boolean serverConfirmed, boolean serverHasSsca) {
        return serverHasSsca && !serverConfirmed;
    }

    /** Older peers advertise the previous namespaces before the unified channels existed. */
    public static boolean isSscaNamespace(String namespace) {
        return namespace.equals("ssc_addon") || namespace.equals("my_addon") || namespace.equals("ssca_neomagic");
    }

    public static Text clientUpdateRequired() {
        return Text.translatableWithFallback("message.ssc_addon.network.update_client",
                "SSCA client is incompatible. Update the client to %s or a compatible newer build (entity protocol %s). / 客户端版本不兼容，请更新 SSCA。",
                FIRST_COMPATIBLE_VERSION, ENTITY_WIRE_REVISION);
    }

    public static Text serverUpdateRequired() {
        return Text.translatableWithFallback("message.ssc_addon.network.update_server",
                "SSCA server is incompatible. Update the server to %s or a compatible newer build (entity protocol %s). / 服务器版本不兼容，请更新 SSCA。",
                FIRST_COMPATIBLE_VERSION, ENTITY_WIRE_REVISION);
    }
}
