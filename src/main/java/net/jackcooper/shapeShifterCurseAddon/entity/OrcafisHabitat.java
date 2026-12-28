package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.pathing.AmphibiousPathNodeMaker;
import net.minecraft.entity.ai.pathing.AmphibiousSwimNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.Heightmap;

/** The encounter boundary follows ocean biomes. Idle destinations depend on actual navigable water. */
final class OrcafisHabitat {
    private static final int COAST_RANGE = 64, OPEN_RADIUS = 5, SEARCH_RANGE = 96;
    private static final double PURSUIT_SPEED = .48;
    private BlockPos ocean, refuge, destination, marineHome, blockedSite;
    private BlockPos lastInlandCheck;
    private long retryAt, retryInlandAt, retryBlockedAt;
    private Path path, pursuit;
    private Vec3d eggGoal, eggStand;
    private long nextPursuitPath, nodeDeadline;
    private int stuck, searchOffset;

    boolean withinCoast(ServerWorld world, BlockPos pos) {
        int x = pos.getX(), z = pos.getZ(), y = world.getSeaLevel();
        if (ocean != null && horizontalSquared(ocean,x,z) <= COAST_RANGE*COAST_RANGE
                && world.getBiome(ocean).isIn(BiomeTags.IS_OCEAN)) return true;
        if (lastInlandCheck != null && lastInlandCheck.getX() == x && lastInlandCheck.getZ() == z
                && world.getTime() < retryInlandAt) return false;
        BlockPos.Mutable sample = new BlockPos.Mutable(x,y,z);
        if (rememberOcean(world,sample)) return true;

        // Minecraft selects each column's biome from eight nearby quart samples. Reject whole
        // quarts first, then resolve the actual block columns for an inclusive 64-block radius.
        int quartY = (y-2) >> 2;
        for (int qx = (x-COAST_RANGE-5) >> 2; qx <= (x+COAST_RANGE+2) >> 2; qx++) {
            for (int qz = (z-COAST_RANGE-5) >> 2; qz <= (z+COAST_RANGE+2) >> 2; qz++) {
                int left = qx*4-2, front = qz*4-2;
                int dx = MathHelper.clamp(x,left,left+7)-x, dz = MathHelper.clamp(z,front,front+7)-z;
                if (dx*dx+dz*dz > COAST_RANGE*COAST_RANGE) continue;
                if (!world.getBiomeForNoiseGen(qx,quartY,qz).isIn(BiomeTags.IS_OCEAN)
                        && !world.getBiomeForNoiseGen(qx,quartY+1,qz).isIn(BiomeTags.IS_OCEAN)) continue;
                for (int bx = left; bx < left+8; bx++) {
                    for (int bz = front; bz < front+8; bz++) {
                        if ((bx-x)*(bx-x)+(bz-z)*(bz-z) > COAST_RANGE*COAST_RANGE) continue;
                        if (rememberOcean(world,sample.set(bx,y,bz))) return true;
                    }
                }
            }
        }
        lastInlandCheck = pos.toImmutable();
        retryInlandAt = world.getTime()+60;
        return false;
    }

    private boolean rememberOcean(ServerWorld world, BlockPos pos) {
        if (!world.getBiome(pos).isIn(BiomeTags.IS_OCEAN)) return false;
        ocean = pos.toImmutable();
        return true;
    }

    private static double horizontalSquared(BlockPos pos, int x, int z) {
        double dx = (double)pos.getX()-x, dz = (double)pos.getZ()-z;
        return dx*dx+dz*dz;
    }

    static BlockPos openWater(ServerWorld world, int x, int z, boolean seaOnly) {
        if (!world.isChunkLoaded(x>>4,z>>4)) return null;
        int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z)-1;
        BlockPos.Mutable sample = new BlockPos.Mutable(x,y,z);
        if (!water(world,sample)) return null;
        if (seaOnly && !world.getBiome(sample.set(x,world.getSeaLevel(),z)).isIn(BiomeTags.IS_OCEAN)) return null;
        // All columns share three unobstructed layers, excluding isolated puddles and narrow channels.
        return clearWater(world, x, y, z, OPEN_RADIUS, 3) ? new BlockPos(x,y-2,z) : null;
    }

    static boolean clearWater(ServerWorld world, int x, int y, int z, int radius, int layers) {
        for (int cx = (x-radius)>>4; cx <= (x+radius)>>4; cx++) {
            for (int cz = (z-radius)>>4; cz <= (z+radius)>>4; cz++) {
                if (!world.isChunkLoaded(cx,cz)) return false;
            }
        }
        BlockPos.Mutable sample = new BlockPos.Mutable();
        for (int bx = x-radius; bx <= x+radius; bx++) {
            for (int bz = z-radius; bz <= z+radius; bz++) {
                for (int depth = layers-1; depth >= 0; depth--) {
                    if (!water(world,sample.set(bx,y-depth,bz))) return false;
                }
            }
        }
        return true;
    }

    static boolean water(ServerWorld world, BlockPos pos) {
        var state = world.getBlockState(pos);
        return state.getFluidState().isIn(FluidTags.WATER) && state.getCollisionShape(world,pos).isEmpty();
    }

    void clearRoute() {
        path = null;
        pursuit = null;
        eggGoal = eggStand = null;
        nextPursuitPath = 0;
        destination = null;
        stuck = 0;
        retryAt = 0;
    }

    boolean atRefuge(OrcafisEntity boss) {
        return refuge != null && boss.waterAtFeet()
                && horizontalSquared(refuge,boss.getBlockX(),boss.getBlockZ()) <= 4
                && Math.abs(boss.getY()-refuge.getY()) < 3;
    }

    void startRetreat() {
        clearRoute();
        refuge = null;
    }

    boolean move(OrcafisEntity boss, boolean retreat) {
        ServerWorld world = (ServerWorld)boss.getWorld();
        long now = world.getTime();
        if (destination == null) {
            if (now < retryAt) return false;
            BlockPos here = boss.waterAtFeet() ? openWater(world,boss.getBlockX(),boss.getBlockZ(),retreat) : null;
            if (here != null) {
                refuge = here;
                if (retreat || world.getBiome(here.withY(world.getSeaLevel())).isIn(BiomeTags.IS_OCEAN)) marineHome = here;
                if (retreat) { retryAt = now + 20; return false; }
            }
            chooseRoute(boss,world,retreat,here != null);
            if (destination == null) {
                retryAt = now + (retreat ? 30 : 65) + boss.getRandom().nextInt(20);
                return false;
            }
        }
        Vec3d before = boss.getPos();
        Vec3d goal = Vec3d.ofCenter(destination);
        if (retreat) {
            if (boss.waterAtFeet() && stuck < 3) boss.swimTowards(goal,.40);
            else boss.burrowTowards(goal,.63);
        } else {
            followPath(boss,path,boss.waterAtFeet() ? .20 : .115);
        }
        boolean moved = before.squaredDistanceTo(boss.getPos()) > .00001;
        stuck = moved ? 0 : stuck+1;
        boolean finished = path != null && path.isFinished();
        boolean arrived = boss.getPos().squaredDistanceTo(goal) < 2;
        if (finished || arrived || stuck > 22) {
            if (path != null && !arrived && (!path.reachesTarget() || stuck > 22)) {
                // A walled-off pool must not monopolize every subsequent path search.
                blockedSite = destination;
                retryBlockedAt = now + 400;
            }
            clearRoute();
            retryAt = now + (retreat ? 1 : 8);
        }
        return moved;
    }

    private void chooseRoute(OrcafisEntity boss, ServerWorld world, boolean retreat, boolean inOpenWater) {
        Set<BlockPos> candidates = new LinkedHashSet<>();
        if (inOpenWater) {
            for (int i=0; i<16; i++) {
                double theta = boss.getRandom().nextDouble()*Math.PI*2;
                int distance = 4 + boss.getRandom().nextInt(10);
                addCandidate(world,candidates,boss.getBlockX()+(int)(distance*Math.cos(theta)),
                        boss.getBlockZ()+(int)(distance*Math.sin(theta)),false);
            }
        } else {
            collectWaters(boss,world,candidates,retreat);
        }
        if (retreat) {
            if (!candidates.isEmpty()) {
                destination = candidates.iterator().next();
                refuge = destination;
            } else if (marineHome != null && horizontalSquared(marineHome,boss.getBlockX(),boss.getBlockZ()) > 4) {
                destination = marineHome;
            } else if (ocean != null && horizontalSquared(ocean,boss.getBlockX(),boss.getBlockZ()) > 4) {
                destination = ocean;
            }
            return;
        }
        if (candidates.isEmpty() && !inOpenWater) {
            // Continue exploring loaded terrain when a spawn egg places the animal well inland.
            for (int i=0; i<5; i++) {
                int x = boss.getBlockX()+boss.getRandom().nextBetween(-30,30);
                int z = boss.getBlockZ()+boss.getRandom().nextBetween(-30,30);
                if (world.isChunkLoaded(x>>4,z>>4)) {
                    int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z);
                    if (Math.abs(boss.getY()-y)<12) candidates.add(new BlockPos(x,y,z));
                }
            }
        }
        if (candidates.isEmpty()) return;
        path = boss.getNavigation().findPathTo(candidates,1);
        if (path != null && path.getLength() > 1) destination = path.getTarget();
        else {
            if (path != null) { blockedSite = path.getTarget(); retryBlockedAt = world.getTime()+400; }
            path = null;
        }
    }

    private void collectWaters(OrcafisEntity boss, ServerWorld world, Set<BlockPos> candidates, boolean retreat) {
        // Shift the sample grid on retries to find even a lake just large enough to fit.
        int shiftX = searchOffset%6, shiftZ = searchOffset/6;
        searchOffset = (searchOffset+7)%36;
        int x = boss.getBlockX()+shiftX, z = boss.getBlockZ()+shiftZ;
        for (int r=0; r<=SEARCH_RANGE && candidates.size()<16; r+=6) {
            for (int offset=-r; offset<=r; offset+=6) {
                addCandidate(world,candidates,x+offset,z+r,retreat);
                if (r!=0) addCandidate(world,candidates,x+offset,z-r,retreat);
                if (Math.abs(offset)!=r) {
                    addCandidate(world,candidates,x+r,z+offset,retreat);
                    addCandidate(world,candidates,x-r,z+offset,retreat);
                }
            }
        }
    }

    private void addCandidate(ServerWorld world, Set<BlockPos> targets, int x, int z, boolean oceanOnly) {
        if (!oceanOnly && blockedSite!=null && world.getTime()<retryBlockedAt && horizontalSquared(blockedSite,x,z)<144) return;
        BlockPos p = openWater(world,x,z,oceanOnly);
        if (p != null) targets.add(p);
    }

    void chaseSwimmer(OrcafisEntity boss, Vec3d goal) {
        if (continueDetour(boss, goal, boss.travelSpeed(.44))) return;
        Vec3d before = boss.getPos();
        double speed = boss.travelSpeed(PURSUIT_SPEED);
        boss.swimTowards(goal, speed);
        Vec3d after = boss.getPos();
        double moved = before.squaredDistanceTo(after);
        if (moved >= .025 || before.squaredDistanceTo(goal) <= 4) return;

        // A rising seabed clips the horizontal step. Use the remaining swim distance to
        // clear the ledge in water before asking the amphibious navigator for a detour.
        if (boss.horizontalCollision && goal.y > after.y) {
            double lift = Math.min(goal.y - after.y, speed - Math.sqrt(moved));
            if (water((ServerWorld)boss.getWorld(), BlockPos.ofFloored(after.x, after.y + lift, after.z))) {
                boss.move(MovementType.SELF, new Vec3d(0, lift, 0));
                if (boss.getY() > after.y) return;
            }
        }
        findDetour(boss, goal, false);
    }

    // A route can lead away from the goal for several seconds to exit a wreck. The retry
    // cooldown only throttles new searches. A moving goal or a blocked node invalidates a path.
    private boolean continueDetour(OrcafisEntity boss, Vec3d goal, double speed) {
        if (pursuit == null) return false;
        long now = boss.getWorld().getTime();
        boolean changed = eggGoal == null ? !pursuit.getTarget().isWithinDistance(goal, 4)
                : boss.nestState() != OrcafisNest.RETRIEVING || eggGoal.squaredDistanceTo(goal) > 2 * 2;
        if (pursuit.isFinished() || now >= nodeDeadline || changed) {
            pursuit = null;
            eggGoal = eggStand = null;
            return false;
        }
        Vec3d before = boss.getPos();
        int index = pursuit.getCurrentNodeIndex();
        followPath(boss, pursuit, speed);
        if (index != pursuit.getCurrentNodeIndex() || eggGoal != null && boss.getY() > before.y + .005)
            nodeDeadline = now + 40;
        // A newly placed wall can make the next node unusable. Don't march into it for
        // another two seconds. A glancing collision while rounding a corner still advances.
        else if (boss.horizontalCollision && boss.squaredDistanceTo(before) < .00001) pursuit = null;
        return true;
    }

    Vec3d findEggRoute(OrcafisEntity boss, Vec3d goal, boolean returning) {
        long now = boss.getWorld().getTime();
        Vec3d delta = goal.subtract(boss.getPos());
        if (now < nextPursuitPath) return delta;
        nextPursuitPath = now + 25;
        OrcafisNestPath.Route route = OrcafisNestPath.find(boss, goal, returning);
        pursuit = route == null ? null : route.path();
        eggStand = route == null ? null : route.end();
        eggGoal = pursuit == null ? null : goal;
        nodeDeadline = now + 40;
        return pursuit != null && pursuit.getLength() > 1 ? pursuit.getNodePosition(boss, 1).subtract(boss.getPos()) : delta;
    }

    private void findDetour(OrcafisEntity boss, Vec3d goal, boolean familyTravel) {
        if (familyTravel && !boss.waterAtFeet() && boss.nestState() == OrcafisNest.RETRIEVING) {
            findEggRoute(boss, goal, boss.carriedEgg() != null);
            return;
        }
        long now = boss.getWorld().getTime();
        if (now < nextPursuitPath) return;
        nextPursuitPath = now + 25;
        eggGoal = eggStand = null;
        BlockPos target = BlockPos.ofFloored(goal);
        // Keep the real target even if the route initially leads away from it. Family
        // trips can resume direct movement after making some progress towards the goal.
        int tolerance = familyTravel ? Math.max(1, boss.getBlockPos().getManhattanDistance(target) - 24) : 1;
        pursuit = familyTravel && boss.waterAtFeet() ? new SwimDetour(boss).around(target, tolerance)
                : boss.getNavigation().findPathTo(target, tolerance);
        if (pursuit != null && pursuit.getLength() < 2) pursuit = null;
        nodeDeadline = now + 40;
    }

    // In a deep inlet the amphibious search can exhaust its nodes exploring the same
    // cul-de-sac at every depth. Try one slice first, with vanilla footprint checks.
    private static final class SwimDetour extends AmphibiousSwimNavigation {
        private boolean levelOnly;
        private float levelBudget;

        SwimDetour(OrcafisEntity boss) { super(boss, boss.getWorld()); }

        Path around(BlockPos target, int tolerance) {
            levelOnly = true;
            setRangeMultiplier(levelBudget);
            Path route = findPathTo(target, tolerance);
            if (route != null && (route.reachesTarget() || route.getLength() >= 4)) return route;
            // A submerged passage or a climb needs a full three-dimensional search.
            levelOnly = false;
            resetRangeMultiplier();
            return findPathTo(target, tolerance);
        }

        @Override protected PathNodeNavigator createPathNodeNavigator(int range) {
            levelBudget = Math.min(1, 256f / range);
            nodeMaker = new AmphibiousPathNodeMaker(false) {
                @Override public PathNode getStart() {
                    if (entity.isTouchingWater()) return super.getStart();
                    // A swimmer resting exactly on the surface still has water at its feet.
                    // The land pathfinder would start at the seabed below that column.
                    Box body = entity.getBoundingBox();
                    return getStart(BlockPos.ofFloored(body.minX, body.minY - .1, body.minZ));
                }

                @Override public int getSuccessors(PathNode[] nodes, PathNode from) {
                    int count = super.getSuccessors(nodes, from);
                    if (!levelOnly) return count;
                    int kept = 0;
                    for (int i = 0; i < count; i++) {
                        if (nodes[i].y == from.y) nodes[kept++] = nodes[i];
                    }
                    return kept;
                }
            };
            nodeMaker.setCanEnterOpenDoors(true);
            return new PathNodeNavigator(nodeMaker, range);
        }
    }

    void approach(OrcafisEntity boss, Vec3d goal, Vec3d delta, double speed, boolean wet) {
        if (continueDetour(boss, goal, speed)) return;
        if (wet) {
            Vec3d before = boss.getPos();
            boss.swimTowards(goal, speed);
            if (!boss.horizontalCollision) return;
            if (climbBank(boss, delta, speed) && boss.squaredDistanceTo(before) > .00001) return;
        } else {
            boss.face(delta, 12);
            if (walk(boss, delta, speed)) return;
        }
        findDetour(boss, goal, true);
    }

    static boolean walk(OrcafisEntity boss, Vec3d delta, double speed) {
        double distance = delta.horizontalLength();
        double scale = distance > speed ? speed / distance : 1;
        boss.move(MovementType.SELF, new Vec3d(delta.x * scale, 0, delta.z * scale));
        if (boss.horizontalCollision) return climbBank(boss, delta, speed);
        settle(boss);
        return true;
    }

    // Adults have no vanilla gravity. Only descend once the whole footprint clears the edge.
    static void settle(OrcafisEntity boss) {
        boss.move(MovementType.SELF, new Vec3d(0, -.35, 0));
    }

    // A wide body touches the bank before the block under its centre changes. Lift over
    // a low ledge only when the whole body will fit; never phase through a wall or roof.
    private static boolean climbBank(OrcafisEntity boss, Vec3d direction, double speed) {
        Box body = boss.getBoundingBox().contract(.0001, 0, .0001);
        Vec3d forward = direction.multiply(1, 0, 1).normalize();
        Box ahead = body.stretch(forward.multiply(Math.max(.12, speed)));
        double top = boss.getY();
        for (VoxelShape shape : boss.getWorld().getBlockCollisions(boss, ahead)) {
            top = Math.max(top, shape.getMax(Direction.Axis.Y));
        }
        double lift = top - boss.getY();
        if (lift <= 1e-7) return false;
        boolean crest = lift <= .35;
        if (lift > 2.001) {
            if (!boss.waterAtFeet() || direction.y <= 0) return false;
            // Request the detour while the swimmer is still in water. If we lift it into
            // air against a tall wall, the land navigator starts on the seabed instead.
            if (top > boss.getBlockY() + 3 && !boss.getWorld().getFluidState(boss.getBlockPos().up()).isIn(FluidTags.WATER))
                return false;
            lift = .3;
        } else if (!boss.getWorld().isSpaceEmpty(boss, ahead.offset(0, lift, 0))) return false;
        double oldY = boss.getY();
        // Clear the lip in the same move as the last lift. Otherwise a swimmer aimed
        // downwards can sink back to the same face every tick, even at a low slab.
        Vec3d step = crest ? forward.multiply(Math.min(.08, speed)) : Vec3d.ZERO;
        boss.move(MovementType.SELF, step.add(0, boss.climbStroke(lift), 0));
        return boss.getY() > oldY + 1e-7;
    }

    private void followPath(OrcafisEntity boss, Path path, double speed) {
        Vec3d position = boss.getPos();
        if (boss.nestState() == OrcafisNest.RETRIEVING && !boss.waterAtFeet()) {
            while (!path.isFinished()) {
                boolean last = path.getCurrentNodeIndex() == path.getLength() - 1;
                Vec3d next = last && eggStand != null ? eggStand : path.getNodePosition(boss);
                Vec3d step = next.subtract(position);
                if (step.horizontalLengthSquared() > (last ? .04 * .04 : .30 * .30)) {
                    boss.face(step, 12);
                    walk(boss, step, speed);
                    return;
                }
                if (last && step.y < -.08 && !boss.isOnGround()) {
                    settle(boss);
                    return;
                }
                path.next();
            }
            return;
        }
        while (!path.isFinished() && position.squaredDistanceTo(path.getNodePosition(boss))<.55*.55) path.next();
        if (path.isFinished()) return;
        Vec3d step = path.getNodePosition(boss).subtract(position);
        boss.face(step,9);
        if (step.y>.12 && !boss.waterAtFeet()) {
            boss.move(MovementType.SELF,new Vec3d(0,Math.min(.22,step.y),0));
        } else {
            boss.move(MovementType.SELF,step.normalize().multiply(Math.min(speed,step.length())));
            if (boss.horizontalCollision) climbBank(boss, step, speed);
        }
    }

    void write(NbtCompound nbt) {
        if(ocean!=null) nbt.putLong("Coast",ocean.asLong());
        if(refuge!=null) nbt.putLong("Refuge",refuge.asLong());
        if(marineHome!=null) nbt.putLong("SeaHome",marineHome.asLong());
    }
    void read(NbtCompound nbt) {
        clearRoute();
        ocean=nbt.contains("Coast")?BlockPos.fromLong(nbt.getLong("Coast")):null;
        marineHome=nbt.contains("SeaHome")?BlockPos.fromLong(nbt.getLong("SeaHome")):null;
        refuge=nbt.contains("Refuge")?BlockPos.fromLong(nbt.getLong("Refuge")):null;
    }
}
