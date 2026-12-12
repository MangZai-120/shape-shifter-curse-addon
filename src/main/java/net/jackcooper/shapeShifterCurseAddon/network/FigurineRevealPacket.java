package net.jackcooper.shapeShifterCurseAddon.network;

import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.jackcooper.shapeShifterCurseAddon.state.PendingFigurine;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/** The server owns the reward. The client only acknowledges the opening it finished showing. */
public record FigurineRevealPacket(Figurine form, Hand hand, UUID openingId) {
    public static final Identifier ID = new Identifier("ssc_addon", "figurine_reveal_v2");
    public static final Identifier CLOSED = new Identifier("ssc_addon", "figurine_reveal_closed_v2");
    private static final int UUID_BYTES = 2 * Long.BYTES;
    private static final int MAX_PATH_BYTES = 64;

    public static void registerServerReceiver() {
        ServerPlayNetworking.registerGlobalReceiver(CLOSED, (server, player, handler, buf, sender) -> {
            if (buf.readableBytes() != UUID_BYTES) return;
            UUID openingId = buf.readUuid();
            ServerPacketExecutor.execute(server, player, handler, false,
                    () -> PendingFigurine.get(player).finish(openingId));
        });
    }

    public static boolean supportedBy(ServerPlayerEntity player) {
        return player.networkHandler != null && ServerPlayNetworking.canSend(player, ID);
    }

    public void send(ServerPlayerEntity player) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(hand == Hand.OFF_HAND);
        buf.writeString(form.asString(), MAX_PATH_BYTES);
        buf.writeUuid(openingId);
        ServerPlayNetworking.send(player, ID, buf);
    }

    @Nullable public static FigurineRevealPacket read(PacketByteBuf buf) {
        // For these ASCII paths the string length is a single VarInt byte.
        int pathBytes = buf.readableBytes() - UUID_BYTES - 2;
        if (pathBytes < 1 || pathBytes > MAX_PATH_BYTES) return null;
        int offHand = buf.readUnsignedByte();
        if (offHand > 1 || buf.getUnsignedByte(buf.readerIndex()) != pathBytes) return null;
        Figurine form = Figurine.byName(buf.readString(MAX_PATH_BYTES)).orElse(null);
        if (form == null) return null;
        return new FigurineRevealPacket(form, offHand == 1 ? Hand.OFF_HAND : Hand.MAIN_HAND, buf.readUuid());
    }
}
