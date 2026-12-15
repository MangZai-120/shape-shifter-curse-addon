package net.jackcooper.shapeShifterCurseAddon.network;

import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** 跳蛛动作同步给本人和追踪者，可踩目标仅通知本人。 */
public final class StompSync {
    public static final Identifier ID = new Identifier("ssc_addon", "salticidae_motion");
    public static final int PREVIEW_RANGE = 24;
    public static final int FANG = -1;
    public static final int TARGET = -2;

    public enum Phase { LEAP, BRAKE, DROP, END }

    private StompSync() {}

    public static void send(ServerPlayerEntity player, Phase phase) {
        broadcast(player, phase.ordinal(), 0);
    }

    public static void send(ServerPlayerEntity player, Phase phase, ServerPlayerEntity viewer) {
        // 新追踪者只接续当前姿势，不重播蹬腿。
        send(player, viewer, phase.ordinal(), 1);
    }

    public static void throwFang(ServerPlayerEntity player, int index) {
        broadcast(player, FANG, index);
    }

    public static void preview(ServerPlayerEntity player, @Nullable LivingEntity target) {
        send(player, player, TARGET, target == null ? -1 : target.getId());
    }

    private static void broadcast(ServerPlayerEntity player, int action, int value) {
        send(player, player, action, value);
        for (var viewer : PlayerLookup.tracking(player)) {
            if (viewer != player) send(player, viewer, action, value);
        }
    }

    private static void send(ServerPlayerEntity player, ServerPlayerEntity viewer, int action, int value) {
        if (viewer.networkHandler == null || !viewer.networkHandler.isConnectionOpen()
                || !ServerPlayNetworking.canSend(viewer, ID)) return;
        var buf = PacketByteBufs.create();
        buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
        buf.writeVarInt(player.getId());
        buf.writeUuid(player.getUuid());
        buf.writeByte(action);
        buf.writeVarInt(value);
        ServerPlayNetworking.send(viewer, ID, buf);
    }

    public static @Nullable Vec3d ground(PlayerEntity player) {
        return ground(player, PREVIEW_RANGE);
    }

    /** 按脚底完整碰撞箱找支撑面，先查近地段，避免普通起跳时遍历整列方块。 */
    public static @Nullable Vec3d ground(PlayerEntity player, double depth) {
        var box = player.getBoundingBox();
        for (double offset = 0; offset < depth; offset += 8) {
            double step = Math.min(depth - offset, 8);
            Vec3d fall = new Vec3d(0, -step - 1e-5, 0);
            Vec3d moved = Entity.adjustMovementForCollisions(player, fall, box.offset(0, -offset, 0),
                    player.getWorld(), List.of());
            if (moved.y > fall.y) return player.getPos().add(0, moved.y - offset, 0);
        }
        return null;
    }
}
