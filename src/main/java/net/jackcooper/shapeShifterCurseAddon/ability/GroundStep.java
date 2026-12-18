package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Use the existing paired step/confirmation packets so local camera interpolation survives a server move. */
final class GroundStep {
    private GroundStep() {}

    static void sync(ServerPlayerEntity player, Vec3d position) {
        sync(player, position, Vec3d.ZERO);
    }

    static void sync(ServerPlayerEntity player, Vec3d position, Vec3d momentum) {
        if (GrudgeVines.bound(player)) return;
        if (ServerPlayNetworking.canSend(player, BoughStance.POUNCE_STEP)) {
            var stepPacket = PacketByteBufs.create();
            stepPacket.writeDouble(position.x).writeDouble(position.y).writeDouble(position.z);
            if (momentum.lengthSquared() > 0) {
                stepPacket.writeDouble(momentum.x).writeDouble(momentum.y).writeDouble(momentum.z);
            }
            ServerPlayNetworking.send(player, BoughStance.POUNCE_STEP, stepPacket);
        } else if (momentum.lengthSquared() > 0) {
            player.velocityModified = true;
        }
        player.networkHandler.requestTeleport(position.x, position.y, position.z, player.getYaw(), player.getPitch(),
                Set.of(PositionFlag.X_ROT, PositionFlag.Y_ROT));
    }
}
