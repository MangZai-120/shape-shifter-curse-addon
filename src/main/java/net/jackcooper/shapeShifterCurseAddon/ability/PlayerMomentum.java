package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;

/** 玩家移动包更新位置，未必更新速度。血蚀弹、踏跃和雾跃从相邻两刻的位置还原惯性。 */
public final class PlayerMomentum {
    private static final Map<ServerPlayerEntity, PlayerMomentum> SAMPLES = new IdentityHashMap<>();
    private Vec3d last, previous;

    private PlayerMomentum() {}

    public static void sample(ServerPlayerEntity player) {
        var form = FormUtils.getCurrentFormId(player);
        if (!player.isAlive() || !(FormIdentifiers.BAT_DESMODUS.equals(form)
                || FormIdentifiers.SPIDER_SALTICIDAE.equals(form) || FormIdentifiers.MISTVEIL.equals(form))) {
            if (!SAMPLES.isEmpty()) SAMPLES.remove(player);
            return;
        }
        var sample = SAMPLES.computeIfAbsent(player, ignored -> new PlayerMomentum());
        sample.previous = sample.last;
        sample.last = player.getPos();
    }

    static void clear(ServerPlayerEntity player) { SAMPLES.remove(player); }
    static void clearAll() { SAMPLES.clear(); }

    static Vec3d current(ServerPlayerEntity player) {
        PlayerMomentum sample = SAMPLES.get(player);
        Vec3d v = player.getVelocity();
        if (sample != null) {
            Vec3d from = sample.last;
            if (player.getPos().squaredDistanceTo(from) < 1e-8 && sample.previous != null) from = sample.previous;
            Vec3d delta = player.getPos().subtract(from);
            if (delta.lengthSquared() <= 9 && delta.lengthSquared() > 1e-8) v = delta;
        }
        if (player.isOnGround()) v = v.multiply(1, 0, 1);
        return v.lengthSquared() > 9 ? v.normalize().multiply(3) : v;
    }

    static boolean safe(ServerPlayerEntity player, Vec3d pos) {
        var world = player.getServerWorld();
        var box = player.getBoundingBox().offset(pos.subtract(player.getPos()));
        return world.getChunkManager().isChunkLoaded(ChunkSectionPos.getSectionCoord(pos.x), ChunkSectionPos.getSectionCoord(pos.z))
                && world.getWorldBorder().contains(box)
                && box.minY >= world.getBottomY() && box.maxY < world.getTopY()
                && !DomainManager.blocksTeleport(player, world, pos) && world.isSpaceEmpty(player, box);
    }

    static Vec3d advance(ServerPlayerEntity player, Vec3d feet, Vec3d movement) {
        Vec3d step = Entity.adjustMovementForCollisions(player, movement,
                player.getBoundingBox().offset(feet.subtract(player.getPos())), player.getWorld(), List.of());
        return safe(player, feet.add(step)) ? step : Vec3d.ZERO;
    }

    record BrakeStep(Vec3d displacement, Vec3d momentum) {}

    /** 按该刻首尾速度的平均值移动，只清除碰撞截停的轴。 */
    static BrakeStep brake(ServerPlayerEntity player, Vec3d feet, Vec3d momentum, int age, int duration, Vec3d steering) {
        Vec3d v = momentum.multiply((duration - age + .5) / duration).add(steering);
        Vec3d step = advance(player, feet, v);
        Vec3d remaining = momentum.multiply(Math.abs(step.x - v.x) < 1e-6 ? 1 : 0,
                Math.abs(step.y - v.y) < 1e-6 ? 1 : 0, Math.abs(step.z - v.z) < 1e-6 ? 1 : 0);
        return new BrakeStep(step, remaining);
    }
}
