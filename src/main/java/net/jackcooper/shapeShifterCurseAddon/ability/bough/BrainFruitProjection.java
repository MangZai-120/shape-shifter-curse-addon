package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import net.jackcooper.shapeShifterCurseAddon.evolution.BoughTree;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;

public final class BrainFruitProjection {
    public static final Identifier VIEW = new Identifier("ssc_addon", "brain_fruit_view");
    public static final Identifier SELECT = new Identifier("ssc_addon", "brain_fruit_select");
    public static final double RANGE = 48;
    public static final String MOVEMENT = "ssc_addon:brain_fruit_move";
    private static final int COOLDOWN = 3 * 60 * 20;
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
                if (!confirm || !valid(player, fruit) || coolingDown(player)) { end(player); return; }
                if (!(eye.squaredDistanceTo(fruit.getPos()) <= (RANGE+2)*(RANGE+2))
                        || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return;
                var selection = BrainFruitPath.select(fruit, landing(ray(fruit, eye, yaw, pitch)));
                if (selection.path() == null) {
                    player.sendMessage(Text.translatable("brain_fruit.ssc_addon." + selection.failure()), true);
                    return;
                }
                end(player);
                fruit.migrate(selection.path());
            });
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> sessions.clear());
    }

    public static BlockHitResult ray(BrainFruitEntity fruit, Vec3d eye, float yaw, float pitch) {
        Vec3d end = eye.add(Vec3d.fromPolar(pitch, yaw).multiply(RANGE));
        var world = fruit.getWorld();
        var ray = new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, fruit);
        // A projection can look another 48 blocks beyond the owner. Don't load chunks for its ray.
        return BlockView.raycast(eye, end, ray, (context, pos) -> {
            if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4))
                return BlockHitResult.createMissed(eye, Direction.UP, pos.toImmutable());
            var state = world.getBlockState(pos);
            return world.raycastBlock(eye, end, pos, context.getBlockShape(state, world, pos), state);
        }, context -> BlockHitResult.createMissed(end, Direction.UP, BlockPos.ofFloored(end)));
    }

    public static Vec3d landing(BlockHitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK || hit.getSide() != Direction.UP) return null;
        return hit.getPos();
    }

    public static boolean controlling(ServerPlayerEntity player) {
        return sessions.containsKey(player.getUuid());
    }

    private static boolean valid(ServerPlayerEntity player, BrainFruitEntity fruit) {
        return player.isAlive() && !player.isSpectator() && !player.hasVehicle() && player.getWorld() == fruit.getWorld()
                && player.squaredDistanceTo(fruit) <= 36 && fruit.isAlive()
                && !fruit.busy() && BrainFruitLife.isCurrent(fruit) && BrainFruitLife.isBough(player)
                && EvolutionTalents.isActive(player, BoughTree.SOUL);
    }

    private static boolean coolingDown(ServerPlayerEntity player) {
        int remaining = SkillCooldowns.remaining(player, MOVEMENT);
        if (remaining <= 0) return false;
        player.sendMessage(Text.translatable("brain_fruit.ssc_addon.move_cooldown", (remaining + 19) / 20), true);
        return true;
    }

    public static void landed(BrainFruitEntity fruit) {
        if (!BrainFruitLife.isCurrent(fruit)) return;
        ServerWorld world = (ServerWorld)fruit.getWorld();
        var owner = world.getServer().getPlayerManager().getPlayer(fruit.owner());
        if (owner != null) {
            SkillCooldowns.force(owner, MOVEMENT, COOLDOWN);
        } else {
            // A chunk can resume ticking after a restart before its owner has ever joined.
            var manager = SkillCastManager.get(world);
            manager.force(fruit.owner(), MOVEMENT, COOLDOWN, world.getServer().getOverworld().getTime());
            manager.cooldown(fruit.owner(), MOVEMENT).pausedRemaining = COOLDOWN;
        }
    }

    static boolean begin(ServerPlayerEntity player, BrainFruitEntity fruit) {
        if (!valid(player, fruit) || coolingDown(player)) return false;
        if (!ServerPlayNetworking.canSend(player, VIEW)) return false;
        sessions.put(player.getUuid(), fruit);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(fruit.getId());
        ServerPlayNetworking.send(player, VIEW, buf);
        return true;
    }

    public static void end(ServerPlayerEntity player) {
        BrainFruitEntity fruit = sessions.remove(player.getUuid());
        if (fruit == null || !ServerPlayNetworking.canSend(player, VIEW)) return;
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
