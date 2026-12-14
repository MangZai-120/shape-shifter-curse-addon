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
        if (GrudgeVines.bound(player)) return;
        if (ServerPlayNetworking.canSend(player, BoughStance.POUNCE_STEP)) {
            var stepPacket = PacketByteBufs.create();
            stepPacket.writeDouble(position.x).writeDouble(position.y).writeDouble(position.z);
            ServerPlayNetworking.send(player, BoughStance.POUNCE_STEP, stepPacket);
        }
        player.networkHandler.requestTeleport(position.x, position.y, position.z, player.getYaw(), player.getPitch(),
                Set.of(PositionFlag.X_ROT, PositionFlag.Y_ROT));
    }
}
