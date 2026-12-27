package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.IdentityHashMap;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Dismounting;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

public final class OrcafisEscort {
    private record Cover(ServerPlayerEntity owner, long expires) {}

    private static final Map<ServerPlayerEntity, Cover> COVER = new IdentityHashMap<>();

    private OrcafisEscort() {}

    private static boolean eligible(ServerPlayerEntity owner, ServerPlayerEntity rider) {
        return rider.isAlive() && !rider.isSpectator() && !rider.isDisconnected() && !rider.isSleeping()
                && owner.getWorld() == rider.getWorld() && WhitelistUtils.isBuffTarget(owner, rider)
                && !DomainManager.blocksTargeting(owner, rider);
    }

    // 水中起步时固定受益人。两人各消耗自己的记录，换乘不会转移或叠加次数。
    static void start(ServerPlayerEntity owner) {
        if (!FormPerks.has(owner, FormPerks.ESCORT)) return;
        Cover cover = new Cover(owner, owner.getWorld().getTime() + 60);
        COVER.put(owner, cover);
        if (owner.getFirstPassenger() instanceof ServerPlayerEntity rider && eligible(owner, rider)) {
            COVER.put(rider, cover);
        }
    }

    public static float protect(ServerPlayerEntity player, DamageSource source, float damage) {
        Cover cover = COVER.get(player);
        if (cover == null) return damage;
        if (player.getWorld().getTime() >= cover.expires) {
            COVER.remove(player);
            return damage;
        }
        if (damage <= 0 || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.isIn(DamageTypeTags.BYPASSES_RESISTANCE)) return damage;
        float remaining = Math.max(0, damage - 4);
        if (remaining < damage) COVER.remove(player);
        return remaining;
    }

    static void dock(ServerPlayerEntity owner) {
        if (!FormPerks.has(owner, FormPerks.SLOW_FALL)) return;
        slowFall(owner, owner, !owner.hasPassengers() && FormPerks.has(owner, FormPerks.LANDFALL) ? 120 : 80);
        if (owner.getFirstPassenger() instanceof ServerPlayerEntity rider && eligible(owner, rider)) {
            slowFall(owner, rider, 80);
        }
    }

    private static void slowFall(ServerPlayerEntity owner, ServerPlayerEntity player, int ticks) {
        StatusEffectInstance current = player.getStatusEffect(StatusEffects.SLOW_FALLING);
        if (current != null && !current.isDurationBelow(ticks)) return;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, ticks, 0,
                current == null || current.isAmbient(), current != null && current.shouldShowParticles(),
                current == null || current.shouldShowIcon()), owner);
    }

    /** 在原版改变位置之前，从乘客自己的脚下量距离、眼睛处查视线。 */
    public static @Nullable Vec3d shore(ServerPlayerEntity rider) {
        if (!(rider.getVehicle() instanceof ServerPlayerEntity mount) || !rider.isSneaking()
                || !mount.isAlive() || mount.isSpectator() || mount.isDisconnected() || !OrcafisBabyForm.is(mount)
                || !FormPerks.has(mount, FormPerks.LANDFALL) || !eligible(mount, rider)
                || AnomalyEffects.teleportBlocked(rider)) return null;
        ServerWorld world = rider.getServerWorld();
        if (world.getBlockState(mount.getBlockPos()).isIn(BlockTags.PORTALS)) return null;
        Box standing = rider.getBoundingBox(EntityPose.STANDING);
        Vec3d nearest = null;
        double best = 4;
        for (BlockPos column : BlockPos.iterateOutwards(rider.getBlockPos(), 2, 0, 2)) {
            Vec3d center = Vec3d.ofBottomCenter(column);
            if (center.subtract(rider.getPos()).horizontalLengthSquared() > best) continue;
            // 原版碰撞遍历还会检查相邻格。先检查整段路径，避免探测落点时加载新区块。
            if (!loaded(world, standing.offset(center).union(rider.getBoundingBox()).expand(1.5))) continue;
            for (int y = -2; y <= 2; y++) {
                double height = world.getDismountHeight(column.up(y));
                if (!Dismounting.canDismountInBlock(height)) continue;
                Vec3d feet = center.add(0, y + height, 0);
                // 普通玩家和幼龙并排需要 1.05 格。只在同一落脚格内稍微让开坐骑。
                if (standing.offset(feet).intersects(mount.getBoundingBox())) {
                    double gap = (standing.getXLength() + mount.getWidth()) * .5 + .001;
                    double dx = feet.x - mount.getX(), dz = feet.z - mount.getZ();
                    double shift = gap - Math.max(Math.abs(dx), Math.abs(dz));
                    if (shift >= .5) continue;
                    feet = Math.abs(dx) >= Math.abs(dz) ? feet.add(Math.copySign(shift, dx), 0, 0)
                            : feet.add(0, 0, Math.copySign(shift, dz));
                }
                double distance = rider.squaredDistanceTo(feet);
                if (distance > best || !safe(rider, feet, standing.offset(feet))) continue;
                nearest = feet;
                best = distance;
            }
        }
        return nearest;
    }

    private static boolean loaded(ServerWorld world, Box path) {
        for (int x = ChunkSectionPos.getSectionCoord(path.minX); x <= ChunkSectionPos.getSectionCoord(path.maxX); x++) {
            for (int z = ChunkSectionPos.getSectionCoord(path.minZ); z <= ChunkSectionPos.getSectionCoord(path.maxZ); z++) {
                if (!world.getChunkManager().isChunkLoaded(x, z)) return false;
            }
        }
        return true;
    }

    private static boolean safe(ServerPlayerEntity rider, Vec3d feet, Box body) {
        ServerWorld world = rider.getServerWorld();
        var border = world.getWorldBorder();
        if (body.minX < border.getBoundWest() || body.maxX > border.getBoundEast()
                || body.minZ < border.getBoundNorth() || body.maxZ > border.getBoundSouth()
                || DomainManager.blocksTeleport(rider, world, feet)) return false;
        BlockState floor = world.getBlockState(BlockPos.ofFloored(feet.subtract(0, .001, 0)));
        if (floor.isAir() || !floor.getFluidState().isEmpty() || floor.isOf(Blocks.POINTED_DRIPSTONE)
                || floor.isIn(BlockTags.FENCES) || floor.isIn(BlockTags.WALLS)) return false;
        if (!TeleportLanding.dry(world, rider, body, true)
                || world.getStatesInBox(body).anyMatch(state -> state.isIn(BlockTags.PORTALS))) return false;
        return world.raycast(new RaycastContext(rider.getEyePos(), feet.add(0, .05, 0),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, rider))
                .getType() == HitResult.Type.MISS;
    }

    public static void clear(ServerPlayerEntity player) {
        COVER.remove(player);
        COVER.values().removeIf(cover -> cover.owner == player);
    }

    public static void disconnect(ServerPlayerEntity player) {
        // PlayerManager 会随唯一乘客卸载根坐骑。保存前只拆关系，断线者保留原座位坐标。
        if (player.getVehicle() instanceof ServerPlayerEntity mount && OrcafisBabyForm.is(mount)) {
            player.dismountVehicle();
        }
    }
}
