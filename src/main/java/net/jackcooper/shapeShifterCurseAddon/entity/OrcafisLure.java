package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public final class OrcafisLure {
    private static final int RANGE = 128;
    private static final String MESSAGE = "block.ssc_addon.orcafis_bait.";
    private static final int[] DISTANCES = {24, 32, 40, 16};
    // At the start of SWIM the head reaches 6.35 blocks up and the flukes extend 6.47 behind.
    private static final int BODY_DEPTH = 8, BODY_RADIUS = 7;

    private OrcafisLure() {}

    @Nullable public static Text attract(ServerWorld world, BlockPos pos, PlayerEntity player) {
        BlockPos water = pos.down();
        if (!coastalWater(world, water)) return Text.translatable(MESSAGE + "ocean");
        Vec3d bait = Vec3d.ofBottomCenter(pos);
        var nearby = world.getEntitiesByClass(OrcafisEntity.class, new Box(pos).expand(RANGE),
                boss -> boss.isAlive() && boss.nest() == null && boss.squaredDistanceTo(bait) <= RANGE * RANGE);
        OrcafisEntity boss = null;
        for (OrcafisEntity candidate : nearby) {
            if (candidate.idleForBait() && (boss == null || candidate.squaredDistanceTo(bait) < boss.squaredDistanceTo(bait)))
                boss = candidate;
        }
        if (boss == null) {
            if (!nearby.isEmpty()) return Text.translatable(MESSAGE + "busy");
            Vec3d site = ambushSite(world, water, player);
            if (site == null) return Text.translatable(MESSAGE + "hidden");
            boss = RegAddonEntities.ORCAFIS.create(world);
            if (boss == null) return Text.translatable(MESSAGE + "failed");
            boss.refreshPositionAndAngles(site.x, site.y, site.z, 0, 0);
            boss.face(bait.subtract(site), 180);
            boss.initialize(world, world.getLocalDifficulty(boss.getBlockPos()), SpawnReason.EVENT, null, null);
        }
        if (!boss.followBait(player, bait)) return Text.translatable(MESSAGE + "ignored");
        if (nearby.isEmpty() && !world.spawnEntity(boss)) return Text.translatable(MESSAGE + "failed");
        AddonSoundRange.play(world, null, boss.getX(), boss.getY(), boss.getZ(),
                OrcafisSounds.ROAR, boss.getSoundCategory(), 5, 1);
        return null;
    }

    private static boolean coastalWater(ServerWorld world, BlockPos water) {
        if (water.getY() != world.getSeaLevel() - 1 || !OrcafisHabitat.water(world, water)) return false;
        if (world.getBiome(water.up()).isIn(BiomeTags.IS_OCEAN)) return true;
        // Beach biomes can extend past the shoreline. Require a continuous strip of seawater.
        for (int i = 0; i < 16; i++) {
            if (oceanAlong(world, water, Vec3d.fromPolar(0, i * 22.5f), 16)) return true;
        }
        return false;
    }

    private static boolean oceanAlong(ServerWorld world, BlockPos water, Vec3d direction, int distance) {
        BlockPos.Mutable sample = new BlockPos.Mutable();
        for (int step = 1; step <= distance; step++) {
            sample.set(water.getX() + .5 + direction.x * step, water.getY(), water.getZ() + .5 + direction.z * step);
            if (!world.isChunkLoaded(sample.getX() >> 4, sample.getZ() >> 4) || !OrcafisHabitat.water(world, sample))
                return false;
        }
        return world.getBiome(sample.up()).isIn(BiomeTags.IS_OCEAN);
    }

    @Nullable private static Vec3d ambushSite(ServerWorld world, BlockPos water, PlayerEntity player) {
        Vec3d center = Vec3d.ofBottomCenter(water.up());
        for (int cover : new int[]{0, 10}) {
            for (int distance : DISTANCES) {
                for (int i = 0; i < 16; i++) {
                    int step = (i + 1) / 2;
                    float yaw = player.getYaw() + 180 + (i % 2 == 0 ? step : -step) * 22.5f;
                    Vec3d direction = Vec3d.fromPolar(0, yaw);
                    BlockPos feet = BlockPos.ofFloored(center.add(direction.multiply(distance)).add(0, -BODY_DEPTH - cover, 0));
                    Vec3d site = Vec3d.ofBottomCenter(feet);
                    if (!hidden(world, site, cover > 0) || !oceanAlong(world, water, direction, distance)) continue;
                    if (!world.getWorldBorder().contains(feet.add(-BODY_RADIUS, 0, -BODY_RADIUS))
                            || !world.getWorldBorder().contains(feet.add(BODY_RADIUS, 0, BODY_RADIUS))) continue;
                    if (OrcafisHabitat.clearWater(world, feet.getX(), water.getY(), feet.getZ(), BODY_RADIUS, BODY_DEPTH + cover))
                        return site;
                }
            }
        }
        return null;
    }

    private static boolean hidden(ServerWorld world, Vec3d site, boolean deep) {
        Vec3d center = site.add(0, 3, 0);
        for (PlayerEntity viewer : world.getPlayers()) {
            if (viewer.squaredDistanceTo(site) > RANGE * RANGE) continue;
            if (deep && !viewer.isSubmergedInWater()) continue;
            // Keep the entire swimming pose behind the eye plane, including head and tail.
            if (center.subtract(viewer.getEyePos()).dotProduct(viewer.getRotationVec(1)) > -8) return false;
        }
        return true;
    }
}
