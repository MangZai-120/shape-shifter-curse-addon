package net.jackcooper.shapeShifterCurseAddon.network;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareDreamManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class DeerSignals {
    public static final Identifier MARK = new Identifier("ssc_addon", "deer_mark");

    public enum Kind { ECHO, OBSTRUCTED, MOON, HERD }

    private DeerSignals() {}

    public static void mark(ServerPlayerEntity viewer, ServerPlayerEntity owner, Entity target, Kind kind, int ticks) {
        if (!ServerPlayNetworking.canSend(viewer, MARK)) return;
        if (ticks > 0 && target instanceof LivingEntity living && NightmareDreamManager.isBlocked(viewer, living)) return;
        var buf = PacketByteBufs.create();
        buf.writeIdentifier(owner.getWorld().getRegistryKey().getValue());
        buf.writeVarInt(viewer.getId());
        buf.writeUuid(owner.getUuid());
        buf.writeEnumConstant(kind);
        buf.writeVarInt(target.getId());
        buf.writeUuid(target.getUuid());
        buf.writeVarInt(ticks);
        ServerPlayNetworking.send(viewer, MARK, buf);
    }
}
