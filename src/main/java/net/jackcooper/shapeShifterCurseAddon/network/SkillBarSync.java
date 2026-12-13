package net.jackcooper.shapeShifterCurseAddon.network;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** 只在技能阶段变化时通知施术者，主冷却仍由 SkillCooldownSync 结算。 */
public final class SkillBarSync {
    public static final Identifier ID = new Identifier("ssc_addon", "skill_bar_time");

    private SkillBarSync() {}

    public static void charge(ServerPlayerEntity player, String skill, int ticks) {
        send(player, skill, ticks, ticks);
    }

    public static void countdown(ServerPlayerEntity player, String skill, int ticks) {
        send(player, skill, ticks, 0);
    }

    public static void clear(ServerPlayerEntity player, String skill) {
        send(player, skill, 0, 0);
    }

    public static void send(ServerPlayerEntity player, String skill, int duration, int warmup) {
        if (player.networkHandler == null || !player.networkHandler.isConnectionOpen()
                || !ServerPlayNetworking.canSend(player, ID)) return;
        var buf = PacketByteBufs.create();
        buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
        buf.writeVarInt(player.getId());
        buf.writeIdentifier(new Identifier(skill));
        buf.writeVarInt(duration);
        buf.writeVarInt(warmup);
        ServerPlayNetworking.send(player, ID, buf);
    }
}
