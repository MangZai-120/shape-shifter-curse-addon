package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.jackcooper.shapeShifterCurseAddon.entity.WitchFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Movement;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Posture;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.pathing.LandPathNodeMaker;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.EnumSet;

/** Minecraft 1.20.1 wolf follow behavior adapted to this hostile entity's player bond.
 * Vanilla FollowOwnerGoal takes a TameableEntity; wild and witch-bound familiars share this entity type. */
public final class FamiliarFollowOwnerGoal extends Goal {
    static final int START_DISTANCE = 10;
    private final WitchFamiliarEntity fox;
    private PlayerEntity owner;
    private int recalculateIn;
    private float previousWaterPenalty;

    public FamiliarFollowOwnerGoal(WitchFamiliarEntity fox) {
        this.fox = fox;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    private boolean canFollow() {
        return fox.companion().movement() == Movement.FOLLOW && !fox.companion().resting()
                && fox.getTarget() == null && !fox.hasVehicle() && !fox.isLeashed();
    }

    @Override
    public boolean canStart() {
        if (!canFollow()) return false;
        PlayerEntity player = fox.getWorld().getPlayerByUuid(fox.getOwnerUuid());
        if (player == null || !player.isAlive() || player.isSpectator()
                || fox.squaredDistanceTo(player) < START_DISTANCE * START_DISTANCE) return false;
        owner = player;
        return true;
    }

    @Override
    public boolean shouldContinue() {
        return canFollow() && owner.isAlive() && !owner.isSpectator() && owner.getWorld() == fox.getWorld()
                && !fox.getNavigation().isIdle() && fox.squaredDistanceTo(owner) > 4.0;
    }

    @Override
    public void start() {
        recalculateIn = 0;
        fox.setPosture(Posture.STANDING);
        previousWaterPenalty = fox.getPathfindingPenalty(PathNodeType.WATER);
        fox.setPathfindingPenalty(PathNodeType.WATER, 0.0f);
    }

    @Override
    public void stop() {
        owner = null;
        fox.getNavigation().stop();
        fox.setPathfindingPenalty(PathNodeType.WATER, previousWaterPenalty);
    }

    @Override
    public void tick() {
        fox.getLookControl().lookAt(owner, 10.0f, fox.getMaxLookPitchChange());
        if (--recalculateIn > 0) return;
        recalculateIn = getTickCount(10);
        if (fox.squaredDistanceTo(owner) < FollowOwnerGoal.TELEPORT_DISTANCE * FollowOwnerGoal.TELEPORT_DISTANCE) {
            fox.getNavigation().startMovingTo(owner, 1.0);
            return;
        }
        BlockPos center = owner.getBlockPos();
        for (int attempt = 0; attempt < 10; attempt++) {
            BlockPos pos = center.add(fox.getRandom().nextBetween(-3, 3), fox.getRandom().nextBetween(-1, 1),
                    fox.getRandom().nextBetween(-3, 3));
            if (Math.abs(pos.getX() - owner.getX()) < 2.0 && Math.abs(pos.getZ() - owner.getZ()) < 2.0) continue;
            if (!canLandAt(pos)) continue;
            fox.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, fox.getYaw(), fox.getPitch());
            fox.getNavigation().stop();
            return;
        }
    }

    private boolean canLandAt(BlockPos pos) {
        World world = fox.getWorld();
        return LandPathNodeMaker.getLandNodeType(world, pos.mutableCopy()) == PathNodeType.WALKABLE
                && !(world.getBlockState(pos.down()).getBlock() instanceof LeavesBlock)
                && world.isSpaceEmpty(fox, fox.getBoundingBox().offset(pos.subtract(fox.getBlockPos())));
    }
}
