package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class BrainFruitProjection {
    public static final Identifier VIEW = new Identifier("ssc_addon", "brain_fruit_view");
    public static final Identifier SELECT = new Identifier("ssc_addon", "brain_fruit_select");
    public static final double RANGE = 48;
    private static final Map<UUID, BrainFruitEntity> sessions = new HashMap<>();

    private BrainFruitProjection() {}

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SELECT, (server, player, handler, buf, sender) -> {
            int id = buf.readVarInt();
            boolean confirm = buf.readBoolean();
            Vec3d eye = confirm ? new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()) : Vec3d.ZERO;
            float yaw = confirm ? buf.readFloat() : 0;
            float pitch = confirm ? buf.readFloat() : 0;
            server.execute(() -> {
                BrainFruitEntity fruit = sessions.get(player.getUuid());
                if (fruit == null || fruit.getId() != id) return;
                if (!confirm || !valid(player, fruit)) { end(player); return; }
                if (!(eye.squaredDistanceTo(fruit.getPos()) <= (RANGE+2)*(RANGE+2))
                        || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return;
                BlockHitResult hit = ray(fruit, eye, yaw, pitch);
                Vec3d point = landing(hit);
                if (point == null || !fruit.canMigrateTo(point)) {
                    player.sendMessage(Text.translatable("brain_fruit.ssc_addon.blocked"), true);
                    return;
                }
                end(player);
                fruit.migrate(point);
            });
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> sessions.clear());
    }

    public static BlockHitResult ray(BrainFruitEntity fruit, Vec3d eye, float yaw, float pitch) {
        Vec3d end = eye.add(Vec3d.fromPolar(pitch, yaw).multiply(RANGE));
        return fruit.getWorld().raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, fruit));
    }

    public static Vec3d landing(BlockHitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK || hit.getSide() != Direction.UP) return null;
        return new Vec3d(hit.getPos().x, hit.getPos().y, hit.getPos().z);
    }

    public static boolean controlling(ServerPlayerEntity player) {
        return sessions.containsKey(player.getUuid());
    }

    private static boolean valid(ServerPlayerEntity player, BrainFruitEntity fruit) {
        return player.isAlive() && !player.isSpectator() && !player.hasVehicle() && player.getWorld() == fruit.getWorld()
                && player.squaredDistanceTo(fruit) <= 36 && fruit.isAlive()
                && !fruit.busy() && BrainFruitLife.isCurrent(fruit) && BrainFruitLife.isBough(player);
    }

    static void begin(ServerPlayerEntity player, BrainFruitEntity fruit) {
        if (!valid(player, fruit)) return;
        sessions.put(player.getUuid(), fruit);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(fruit.getId());
        ServerPlayNetworking.send(player, VIEW, buf);
    }

    public static void end(ServerPlayerEntity player) {
        BrainFruitEntity fruit = sessions.remove(player.getUuid());
        if (fruit == null) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(-1);
        ServerPlayNetworking.send(player, VIEW, buf);
    }

    static void tick(MinecraftServer server) {
        if (sessions.isEmpty()) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            BrainFruitEntity fruit = sessions.get(player.getUuid());
            if (fruit != null && !valid(player, fruit)) end(player);
        }
    }
}
