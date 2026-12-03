package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.WitchFamiliarEntity;
import net.minecraft.entity.ai.pathing.LandPathNodeMaker;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class FamiliarRecall {
    private record Candidate(BlockPos pos, int watchers, boolean behind, double distance) {}
    private FamiliarRecall() {}

    /** Check navigation from the landing spot in the actual direction of travel, including drops. */
    static boolean start(WitchFamiliarEntity fox, ServerPlayerEntity owner) {
        ServerWorld world = owner.getServerWorld();
        Vec3d facing = Vec3d.fromPolar(0, owner.getYaw());
        List<Candidate> candidates = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        double phase = fox.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < 48; i++) {
            double angle = i < 18 ? Math.atan2(-facing.z, -facing.x) + (i % 7 - 3) * 0.16
                    : phase + i * 2.399963;
            int radius = i < 18 ? 26 + i % 6 * 2 : 10 + i % 11 * 2;
            BlockPos column = BlockPos.ofFloored(owner.getX() + Math.cos(angle) * radius, owner.getY(),
                    owner.getZ() + Math.sin(angle) * radius);
            if (!FamiliarHome.loaded(world, column)) continue;
            for (int step = 0; step <= 24; step++) {
                BlockPos pos = column.up((step & 1) == 0 ? step / 2 : -(step + 1) / 2);
                if (!world.getWorldBorder().contains(pos) || !FamiliarSoulSearch.safe(world, pos)
                        || LandPathNodeMaker.getLandNodeType(world, pos.mutableCopy()) != PathNodeType.WALKABLE) continue;
                if (seen.add(pos)) {
                    Vec3d delta = Vec3d.ofBottomCenter(pos).subtract(owner.getPos());
                    boolean behind = delta.horizontalLengthSquared() > 24 * 24 && facing.dotProduct(delta.normalize()) < -0.45;
                    candidates.add(new Candidate(pos, viewers(world, pos), behind, delta.lengthSquared()));
                }
                break;
            }
        }
        candidates.sort(Comparator.comparingInt(Candidate::watchers).thenComparing(c -> !c.behind()).thenComparingDouble(Candidate::distance));
        if (candidates.isEmpty()) return false;
        WitchFamiliarEntity probe = SscAddon.WITCH_FAMILIAR_ENTITY.create(world);
        if (probe == null) return false;
        // A detached mob uses vanilla's node maker with the familiar's collision box and step height.
        for (Candidate candidate : candidates) {
            Vec3d at = Vec3d.ofBottomCenter(candidate.pos());
            probe.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
            probe.setOnGround(true);
            if (!world.isSpaceEmpty(probe, probe.getBoundingBox())) continue;
            Path path = route(probe, owner);
            if (path == null) continue;
            float yaw = (float)Math.toDegrees(Math.atan2(at.x - owner.getX(), owner.getZ() - at.z));
            fox.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
            fox.setVelocity(Vec3d.ZERO);
            fox.setOnGround(true);
            fox.getNavigation().startMovingAlong(path, 1.28);
            return true;
        }
        return false;
    }

    @Nullable static Path route(WitchFamiliarEntity pet, ServerPlayerEntity owner) {
        Path path = pet.getNavigation().findPathTo(owner.getBlockPos(), 1, 64);
        if (path == null || !path.reachesTarget()) return null;
        for (int i = 0; i < path.getLength(); i++) {
            PathNodeType type = path.getNode(i).type;
            if (type != PathNodeType.WALKABLE && type != PathNodeType.OPEN && type != PathNodeType.DOOR_OPEN
                    && type != PathNodeType.WALKABLE_DOOR) return null;
            BlockPos point = path.getNodePos(i);
            if (FamiliarSoulSearch.hazard(pet.getWorld().getBlockState(point.down()))) return null;
        }
        return path;
    }

    private static int viewers(ServerWorld world, BlockPos pos) {
        Vec3d at = Vec3d.ofBottomCenter(pos).add(0, 0.4, 0);
        int count = 0;
        for (ServerPlayerEntity player : world.getPlayers()) {
            Vec3d eye = player.getEyePos(), delta = at.subtract(eye);
            if (delta.lengthSquared() > 256 * 256 || player.getRotationVec(1).dotProduct(delta.normalize()) < 0.27) continue;
            if (world.raycast(new RaycastContext(eye, at, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, player))
                    .getType() == HitResult.Type.MISS) count++;
        }
        return count;
    }
}
