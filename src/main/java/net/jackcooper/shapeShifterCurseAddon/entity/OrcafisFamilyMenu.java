package net.jackcooper.shapeShifterCurseAddon.entity;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** The client receives a snapshot for presentation. The family checks every request against live state. */
public final class OrcafisFamilyMenu {
    public enum Action { ADOPT, FOOD, PROTECT, HOME, FEED, RESCUE, TOGETHER }
    private static final Action[] ACTIONS = Action.values();
    public static final Identifier MENU = new Identifier("ssc_addon", "orcafis_family_menu");
    public static final Identifier ACTION = new Identifier("ssc_addon", "orcafis_family_action");
    public static final Identifier HOMEWARD = new Identifier("ssc_addon", "orcafis_homeward");

    public static final int ADOPTION = 1, RESCUE = 2, FATHER = 4, GROWN = 8, AWAY = 16,
            BUSY = 32, BROODING = 64, FED_TODAY = 128, FULL_HEALTH = 256, AT_SEA = 512;

    private OrcafisFamilyMenu() {}

    public static void register() {
        // The only request on this channel is to release the sender. No client-supplied destination.
        ServerPlayNetworking.registerGlobalReceiver(HOMEWARD, (server, player, handler, buf, sender) -> {
            if (!buf.isReadable()) server.execute(() -> OrcafisFamily.leaveReturnTrip(player));
        });
        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buf, sender) -> {
            if (buf.readableBytes() != 5) return;
            int id = buf.readInt();
            int index = buf.readUnsignedByte();
            if (index >= ACTIONS.length) return;
            server.execute(() -> {
                if (player.getWorld().getEntityById(id) instanceof OrcafisEntity adult && near(player, adult)) {
                    adult.family.choose(player, ACTIONS[index]);
                }
            });
        });
    }

    static void startReturn(ServerPlayerEntity child, OrcafisEntity mother, BlockPos home) {
        var buf = PacketByteBufs.create();
        buf.writeInt(mother.getId());
        buf.writeBlockPos(home);
        ServerPlayNetworking.send(child, HOMEWARD, buf);
    }

    static void stopReturn(ServerPlayerEntity child) {
        if (child != null && !child.isDisconnected() && ServerPlayNetworking.canSend(child, HOMEWARD))
            ServerPlayNetworking.send(child, HOMEWARD, PacketByteBufs.empty());
    }

    // A calf can be right next to the head or fluke and still be far from the adult's origin.
    public static boolean near(ServerPlayerEntity player, OrcafisEntity adult) {
        if (player.getWorld() != adult.getWorld() || player.isDisconnected() || player.isSpectator()
                || !player.isAlive() || !adult.isAlive() || adult.belowGround()) return false;
        Vec3d eyes = player.getEyePos();
        if (adult.getBoundingBox().squaredMagnitude(eyes) <= 36) return true;
        for (Box box : adult.bodyPose().boxes()) {
            if (box != null && box.squaredMagnitude(eyes) <= 36) return true;
        }
        return false;
    }

    public static void open(ServerPlayerEntity player, OrcafisEntity adult, Action action) {
        int flags = switch (action) {
            case ADOPT -> ADOPTION;
            case RESCUE -> RESCUE | (adult.isFather() ? FATHER : 0);
            default -> throw new IllegalArgumentException("Unexpected one-button family action " + action);
        };
        send(player, adult, flags);
    }

    public static void open(ServerPlayerEntity player, OrcafisEntity mother, boolean grown, boolean away,
                            boolean busy, boolean brooding, boolean fedToday, boolean atSea) {
        int flags = (grown ? GROWN : 0) | (away ? AWAY : 0) | (busy ? BUSY : 0)
                | (brooding ? BROODING : 0) | (fedToday ? FED_TODAY : 0)
                | (mother.getHealth() >= mother.getMaxHealth() ? FULL_HEALTH : 0) | (atSea ? AT_SEA : 0);
        send(player, mother, flags);
    }

    private static void send(ServerPlayerEntity player, OrcafisEntity adult, int flags) {
        if (!ServerPlayNetworking.canSend(player, MENU)) return;
        var buf = PacketByteBufs.create();
        buf.writeInt(adult.getId());
        buf.writeShort(flags);
        buf.writeInt(OrcafisProvisions.countFish(player));
        ServerPlayNetworking.send(player, MENU, buf);
    }
}
