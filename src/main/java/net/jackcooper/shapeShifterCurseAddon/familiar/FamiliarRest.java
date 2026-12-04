package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.jackcooper.shapeShifterCurseAddon.block.FamiliarNestBlockEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.TamedFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Movement;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Posture;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

final class FamiliarRest {
    private enum Phase { AWAKE, APPROACHING, ASLEEP, LINGERING, RUNNING }
    private static final ChunkTicketType<UUID> SLEEP_TICKET = ChunkTicketType.create("ssc_addon:familiar_sleep", UUID::compareTo, 60);
    private final TamedFamiliarEntity fox;
    private final FamiliarCompanion pet;
    private Phase phase = Phase.AWAKE;
    private BlockPos nest;
    private int remaining, nextCheck;
    private boolean skipThisSleep, wokeThisNight;

    FamiliarRest(TamedFamiliarEntity fox, FamiliarCompanion pet) { this.fox = fox; this.pet = pet; }
    boolean active() { return phase != Phase.AWAKE; }
    boolean ordinaryBedtime() { return !wokeThisNight; }
    private ServerWorld world() { return (ServerWorld)fox.getWorld(); }
    @Nullable private FamiliarNestBlockEntity bed() {
        return nest != null && FamiliarHome.loaded(world(), nest) && world().getBlockEntity(nest) instanceof FamiliarNestBlockEntity b ? b : null;
    }

    void observe(@Nullable ServerPlayerEntity owner) {
        boolean sleeping = owner != null && owner.getWorld() == world() && owner.isSleeping();
        if (world().isDay()) wokeThisNight = false;
        if (!sleeping) skipThisSleep = false;
        if (phase == Phase.AWAKE) {
            if (sleeping && !skipThisSleep && fox.age >= nextCheck && pet.movement() != Movement.STAY
                    && fox.getTarget() == null && fox.mouth().isEmpty() && !fox.isLeashed() && !fox.hasVehicle() && fox.hurtTime == 0) {
                nextCheck = fox.age + 30;
                chooseNest(owner);
            }
            return;
        }
        if (pet.movement() == Movement.STAY || fox.getTarget() != null || fox.hurtTime > 0 || !fox.mouth().isEmpty()
                || fox.isLeashed() || fox.hasVehicle()) { wake(); return; }
        if (phase == Phase.RUNNING) return;
        FamiliarNestBlockEntity bed = bed();
        if (bed == null || !bed.reserve(fox.getUuid())) { wake(); return; }
        if (pet.movement() == Movement.FOLLOW && owner != null && owner.getWorld() == world() && fox.age % 20 == 0) {
            // A low server simulation distance must not unload a sleeping follower just before 64 blocks.
            world().getChunkManager().addTicket(SLEEP_TICKET, new ChunkPos(nest), 2, fox.getUuid());
        }
        if (phase == Phase.APPROACHING && !sleeping) { wake(); return; }
        if (phase == Phase.ASLEEP && !sleeping && owner != null) {
            if (fox.getRandom().nextBoolean()) { wake(); return; }
            phase = Phase.LINGERING;
            remaining = 1200 + fox.getRandom().nextInt(2401);
            nextCheck = fox.age;
        }
    }

    private void chooseNest(ServerPlayerEntity owner) {
        BlockPos near = owner.getBlockPos();
        List<FamiliarNestBlockEntity> beds = new ArrayList<>();
        for (int x = (near.getX() - 16) >> 4; x <= (near.getX() + 16) >> 4; x++) {
            for (int z = (near.getZ() - 16) >> 4; z <= (near.getZ() + 16) >> 4; z++) {
                WorldChunk chunk = world().getChunkManager().getWorldChunk(x, z);
                if (chunk == null) continue;
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    if (block instanceof FamiliarNestBlockEntity bed && bed.available(fox.getUuid())
                            && block.getPos().isWithinDistance(owner.getPos(), 16)
                            && (pet.movement() != Movement.HOME || pet.atHome(block.getPos()))) beds.add(bed);
                }
            }
        }
        beds.sort(Comparator.comparingDouble(b -> b.getPos().getSquaredDistance(owner.getPos())));
        for (FamiliarNestBlockEntity bed : beds) {
            Path path = fox.getNavigation().findPathTo(bed.getPos(), 0, 48);
            if (path == null || !path.reachesTarget() || !pet.allowedPath(path) || !bed.reserve(fox.getUuid())) continue;
            nest = bed.getPos();
            phase = Phase.APPROACHING;
            nextCheck = 0;
            return;
        }
    }

    boolean tick(@Nullable ServerPlayerEntity owner) {
        if (!active()) return false;
        if (phase == Phase.RUNNING) {
            if (owner == null || owner.getWorld() != world() || fox.squaredDistanceTo(owner) <= 4) { wake(); return false; }
            fox.setPosture(Posture.STANDING);
            fox.getLookControl().lookAt(owner, 10, fox.getMaxLookPitchChange());
            if (fox.age >= nextCheck) {
                nextCheck = fox.age + 10;
                Path path = FamiliarRecall.route(fox, owner);
                if (path != null) fox.getNavigation().startMovingAlong(path, 1.28);
                else if (fox.getNavigation().isIdle()) {
                    if (fox.squaredDistanceTo(owner) > 64 * 64) FamiliarRecall.start(fox, owner);
                    else { wake(); return false; }
                }
            }
            return true;
        }
        if (phase == Phase.APPROACHING) {
            Vec3d center = Vec3d.ofBottomCenter(nest).add(0, 0.1875, 0);
            if (fox.getPos().squaredDistanceTo(center) <= 1.05 && world().isSpaceEmpty(fox, fox.getBoundingBox().offset(center.subtract(fox.getPos())))) {
                fox.getNavigation().stop();
                fox.setPosition(center);
                fox.setVelocity(Vec3d.ZERO);
                fox.setPosture(Posture.SLEEPING);
                phase = Phase.ASLEEP;
            } else if (fox.age >= nextCheck) {
                nextCheck = fox.age + 12;
                Path path = fox.getNavigation().findPathTo(nest, 0, 48);
                if (path == null || !path.reachesTarget() || !pet.allowedPath(path)) { wake(); return false; }
                fox.setPosture(Posture.STANDING);
                fox.getNavigation().startMovingAlong(path, 1.12);
            }
            return true;
        }
        fox.getNavigation().stop();
        Vec3d cushion = Vec3d.ofBottomCenter(nest).add(0, 0.1875, 0);
        if (!world().isSpaceEmpty(fox, fox.getBoundingBox().offset(cushion.subtract(fox.getPos())))) { wake(); return false; }
        fox.setPosition(cushion);
        fox.setVelocity(Vec3d.ZERO);
        fox.setPosture(Posture.SLEEPING);
        if (phase == Phase.LINGERING) {
            if (pet.movement() == Movement.FOLLOW && owner != null && owner.getWorld() == world() && fox.squaredDistanceTo(owner) > 64 * 64) {
                if (fox.age >= nextCheck && !fox.hasVehicle() && !fox.isLeashed()) {
                    nextCheck = fox.age + 25;
                    if (FamiliarRecall.start(fox, owner)) {
                        release();
                        phase = Phase.RUNNING;
                        nextCheck = fox.age + 10;
                        fox.setPosture(Posture.STANDING);
                    }
                }
            } else if (--remaining <= 0) { wake(); return false; }
        }
        return true;
    }

    private void release() {
        FamiliarNestBlockEntity bed = bed();
        if (bed != null) bed.release(fox.getUuid());
        if (nest != null) world().getChunkManager().removeTicket(SLEEP_TICKET, new ChunkPos(nest), 2, fox.getUuid());
        nest = null;
    }
    boolean wake() {
        if (!active()) return false;
        release();
        phase = Phase.AWAKE;
        skipThisSleep = true;
        wokeThisNight = world().isNight();
        remaining = 0;
        nextCheck = fox.age + 20;
        fox.getNavigation().stop();
        fox.setPosture(Posture.STANDING);
        return true;
    }

    void write(NbtCompound parent) {
        if (!active()) return;
        NbtCompound data = new NbtCompound();
        data.putString("Phase", phase.name());
        if (nest != null) data.putLong("Pos", nest.asLong());
        data.putInt("Remaining", remaining);
        parent.put("NestRest", data);
    }
    void read(NbtCompound data) {
        if (!data.contains("Phase")) return;
        try { phase = Phase.valueOf(data.getString("Phase")); }
        catch (IllegalArgumentException ignored) { return; }
        nest = data.contains("Pos", NbtElement.LONG_TYPE) ? BlockPos.fromLong(data.getLong("Pos")) : null;
        if (phase != Phase.RUNNING && nest == null) phase = Phase.AWAKE;
        remaining = Math.min(3600, Math.max(0, data.getInt("Remaining")));
    }
}
