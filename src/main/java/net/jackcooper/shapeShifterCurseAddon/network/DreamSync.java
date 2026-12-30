package net.jackcooper.shapeShifterCurseAddon.network;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Send changes to one target at a time. Entity tracking supplies its movement between updates. */
public final class DreamSync {
    public static final Identifier ID = new Identifier("ssc_addon", "dream_spirit_v3");
    public static final int STATUS = 0, MARK = 1, VIOLET = 2, GOLD = 3, CLEAR = 4;

    private DreamSync() {}

    public static void status(ServerPlayerEntity owner, @Nullable ServerPlayerEntity viewer,
                              int star, int available, long[] bar) {
        send(owner, viewer, STATUS, buf -> {
            buf.writeVarInt(star);
            buf.writeByte(available);
            for (long expires : bar) buf.writeLong(expires);
        });
    }

    public static void mark(ServerPlayerEntity owner, @Nullable ServerPlayerEntity viewer,
                            LivingEntity target, long expiresAt) {
        send(owner, viewer, MARK, buf -> {
            buf.writeVarInt(target.getId());
            buf.writeUuid(target.getUuid());
            buf.writeLong(expiresAt);
        });
    }

    public static void flight(ServerPlayerEntity owner, Vec3d from, LivingEntity target, boolean gold) {
        send(owner, null, gold ? GOLD : VIOLET, buf -> {
            buf.writeVarInt(target.getId());
            buf.writeUuid(target.getUuid());
            vector(buf, from);
            vector(buf, target.getBoundingBox().getCenter());
        });
    }

    public static void clear(ServerPlayerEntity owner) {
        send(owner, null, CLEAR, buf -> {});
    }

    private static void send(ServerPlayerEntity owner, @Nullable ServerPlayerEntity viewer,
                             int type, Consumer<PacketByteBuf> payload) {
        if (viewer != null) {
            if (viewer.networkHandler == null || !viewer.networkHandler.isConnectionOpen()
                    || !ServerPlayNetworking.canSend(viewer, ID)) return;
            var buf = PacketByteBufs.create();
            buf.writeIdentifier(owner.getWorld().getRegistryKey().getValue());
            buf.writeVarInt(owner.getId());
            buf.writeUuid(owner.getUuid());
            buf.writeByte(type);
            payload.accept(buf);
            ServerPlayNetworking.send(viewer, ID, buf);
            return;
        }
        send(owner, owner, type, payload);
        for (var other : PlayerLookup.tracking(owner)) {
            if (other != owner) send(owner, other, type, payload);
        }
    }

    private static void vector(PacketByteBuf buf, Vec3d p) {
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
    }
}
