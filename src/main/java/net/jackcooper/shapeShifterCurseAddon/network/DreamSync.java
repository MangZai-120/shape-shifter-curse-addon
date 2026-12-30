package net.jackcooper.shapeShifterCurseAddon.network;

import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.DreamSpirit.Moth;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Moths and the echo are server-owned. Only changes and short visual flights cross the wire. */
public final class DreamSync {
    public static final Identifier ID = new Identifier("ssc_addon", "dream_spirit");
    public static final int STATE = 0, GOLD = 1, VIOLET = 2;

    private DreamSync() {}

    public record Echo(Vec3d from, Vec3d to, long departure) {
        public int ticks() { return MathHelper.clamp(MathHelper.ceil(from.distanceTo(to) - 1e-6), 1, 7); }
        public Vec3d at(double elapsed) {
            return from.lerp(to, MathHelper.clamp(elapsed / from.distanceTo(to), 0, 1));
        }
    }

    public static void state(ServerPlayerEntity owner, @Nullable ServerPlayerEntity viewer, List<Moth> moths,
                             int star, int aimed, @Nullable Echo echo) {
        send(owner, viewer, STATE, buf -> {
            buf.writeVarInt(star);
            buf.writeByte(aimed);
            buf.writeByte(moths.size());
            for (Moth m : moths) {
                vector(buf, m.pos());
                buf.writeLong(m.born());
                buf.writeFloat(m.lift());
            }
            buf.writeBoolean(echo != null);
            if (echo != null) {
                vector(buf, echo.from());
                vector(buf, echo.to());
                buf.writeLong(echo.departure());
            }
        });
    }

    public static void flight(ServerPlayerEntity owner, Vec3d from, Vec3d to, boolean gold) {
        send(owner, null, gold ? GOLD : VIOLET, buf -> {
            vector(buf, from);
            vector(buf, to);
        });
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
