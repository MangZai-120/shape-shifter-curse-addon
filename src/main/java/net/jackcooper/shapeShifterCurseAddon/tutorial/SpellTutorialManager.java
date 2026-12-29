package net.jackcooper.shapeShifterCurseAddon.tutorial;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.network.ServerPacketExecutor;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoState;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneRole;
import net.jackcooper.shapeShifterCurseAddon.spell.research.WorldRuneState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** 仅响应研究台的手动请求，保留旧客户端使用的请求和回执格式。 */
public final class SpellTutorialManager {
    public static final Identifier OFFER = new Identifier("ssc_addon", "spell_tutorial_offer");
    public static final Identifier ACTION = new Identifier("ssc_addon", "spell_tutorial_action");
    private record Pending(ServerPlayerEntity player, UUID nonce) {}
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Integer> REQUESTED = new HashMap<>();
    private static boolean registered;

    private SpellTutorialManager() {}

    public static void register() {
        if (registered) return;
        registered = true;
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            PENDING.clear();
            REQUESTED.clear();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            Pending pending = PENDING.get(id);
            if (pending != null && pending.player() == handler.player) PENDING.remove(id);
            var current = server.getPlayerManager().getPlayer(id);
            if (current == null || current == handler.player) REQUESTED.remove(id);
        });
        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buf, sender) -> {
            if (!buf.isReadable()) return;
            int action = buf.readUnsignedByte();
            if (action == 0 && !buf.isReadable()) {
                ServerPacketExecutor.execute(server, player, handler, () -> replay(player));
            } else if (action == 1 && buf.readableBytes() == 16) {
                UUID nonce = buf.readUuid();
                ServerPacketExecutor.execute(server, player, handler, () -> acknowledge(player, nonce));
            }
        });
    }

    private static void replay(ServerPlayerEntity player) {
        var server = player.getServer();
        if (server == null || !ServerPlayNetworking.canSend(player, OFFER)) return;
        UUID id = player.getUuid();
        int now = server.getTicks();
        Integer last = REQUESTED.get(id);
        if (last != null && now >= last && now - last < 20) return;
        REQUESTED.put(id, now);
        UUID nonce = UUID.randomUUID();
        PENDING.put(id, new Pending(player, nonce));

        var language = WorldRuneState.get(server);
        var packet = PacketByteBufs.create();
        packet.writeUuid(nonce);
        packet.writeUuid(language.worldId());
        packet.writeBoolean(false); // 旧协议的自动提示位，手动重看始终为 false。
        for (RuneRole role : new RuneRole[]{RuneRole.SOURCE, RuneRole.GAIN, RuneRole.STABLE}) {
            packet.writeByte(language.language().glyph(role));
        }
        ServerPlayNetworking.send(player, OFFER, packet);
    }

    private static void acknowledge(ServerPlayerEntity player, UUID nonce) {
        UUID id = player.getUuid();
        Pending pending = PENDING.get(id);
        if (pending == null || pending.player() != player || !pending.nonce().equals(nonce)) return;
        PENDING.remove(id);
        NeoState state = NeoState.get(player.getServer());
        state.player(id).spellTutorialSeen = true;
        state.markDirty();
    }
}
