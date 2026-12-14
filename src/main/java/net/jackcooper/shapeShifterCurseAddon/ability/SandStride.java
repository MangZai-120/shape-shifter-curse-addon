package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.Properties;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.minecraft.entity.damage.DamageSource;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

final class SandStride extends SandSkills.Cast {
    private final Set<UUID> struck = new HashSet<>();
    private Vec3d direction = Vec3d.ZERO;
    private Vec3d feet;
    private long inputTick;
    record Crossing(Vec3d from, Vec3d exit, BlockPos wall, long arrival) {}
    Crossing crossing;
    LivingEntity striking;
    Vec3d pierceOrigin;

    SandStride(ServerPlayerEntity owner) {
        super(owner, SandSkills.STRIDE, SandSkills.TRAVEL_TICKS);
        feet = owner.getPos();
    }

    void steer(int x, int z) {
        direction = new Vec3d(x,0,z).normalize();
        inputTick = world.getTime();
    }

    @Override boolean advance() {
        if (AbilityUseGuard.fullyControlled(owner) || owner.hasStatusEffect(SscAddon.SHEEP_FORM)
                || owner.hasVehicle() || owner.isSleeping() || owner.squaredDistanceTo(feet)>4
                || !TeleportLanding.safe(world,owner,feet,true)) return false;
        Vec3d from = feet;
        boolean crossed = false;
        if (crossing != null) {
            // Never let the physical player occupy a solid block. Keep the entry until arrival.
            if (world.getTime() >= crossing.arrival()) {
                if (canCross(crossing.wall(),crossing.exit()) && !SandSkills.rooted(owner)) {
                    feet = crossing.exit();
                    crossed = true;
                    play(SoundEvents.BLOCK_SAND_BREAK, .85f, .79f);
                }
                crossing = null;
            }
        } else if (direction.lengthSquared() > 0 && world.getTime()-inputTick < 15 && !SandSkills.rooted(owner)) {
            var ground = world.getBlockState(BlockPos.ofFloored(feet.x,feet.y-.04,feet.z));
            double speed = ground.isOf(Blocks.SAND) || ground.isOf(Blocks.RED_SAND) || ground.isOf(Blocks.SOUL_SAND) ? .5 : .35;
            Vec3d next = step(feet.add(direction.multiply(speed)));
            if (next != null) feet = next;
            else beginCrossing(speed);
        }
        owner.fallDistance = 0;
        owner.setVelocity(Vec3d.ZERO);
        owner.setSprinting(false);
        if (owner.squaredDistanceTo(feet) > 1e-7) GroundStep.sync(owner,feet);
        if (crossed) sweep(feet,feet);
        else sweep(from,feet);
        return true;
    }

    /** Follow the highest support under the footprint but don't walk across unsupported edges. */
    private @Nullable Vec3d step(Vec3d next) {
        BlockPos center = BlockPos.ofFloored(next);
        if (!world.isChunkLoaded(center) || !world.getWorldBorder().contains(center)) return null;
        Box lifted = owner.getBoundingBox().offset(next.subtract(owner.getPos())).offset(0,1,0);
        Box scan = lifted.stretch(0,-2.001,0);
        double dy = VoxelShapes.calculateMaxOffset(Direction.Axis.Y, lifted, world.getBlockCollisions(owner,scan), -2.001);
        if (dy < -2.00001) return null;
        Vec3d pos = next.add(0,1+dy,0);
        if (!TeleportLanding.safe(world,owner,pos,true)) return null;
        var ground = world.raycast(new RaycastContext(pos.add(0,.02,0),pos.add(0,-1.01,0),
                RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,owner));
        if (ground.getType()!=HitResult.Type.BLOCK || ground.getSide()!=Direction.UP) return null;
        // A step up cannot take the player through an overhang.
        if (pos.y>feet.y && !world.isSpaceEmpty(owner,owner.getBoundingBox().stretch(0,pos.y-feet.y,0))) return null;
        return pos;
    }

    private void beginCrossing(double speed) {
        double half = owner.getWidth()*.5;
        Vec3d origin = feet.add(0,.35,0);
        var hit = world.raycast(new RaycastContext(origin,origin.add(direction.multiply(half*1.42+speed+.02)),
                RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,owner));
        Direction face = hit.getSide();
        if (hit.getType()!=HitResult.Type.BLOCK || !face.getAxis().isHorizontal()) return;
        BlockPos wall = hit.getBlockPos();
        Vec3d normal = Vec3d.of(face.getVector()).negate();
        double dot = direction.dotProduct(normal);
        if (dot < .7 || !world.isChunkLoaded(wall) || !world.isChunkLoaded(wall.offset(face.getOpposite()))
                || !world.getWorldBorder().contains(wall)) return;

        // Fence rails are inset. Measure to the far grid face, not one block past the hit point.
        double distance = (Vec3d.ofCenter(wall).subtract(feet).dotProduct(normal)+.5+half+.025)/dot;
        Vec3d exit = feet.add(direction.multiply(distance));
        int ticks = MathHelper.ceil(distance/speed);
        if (ticks < 2 || ticks > remaining() || !canCross(wall,exit)) return;
        crossing = new Crossing(feet,exit,wall,world.getTime()+ticks-1);
        sync(remaining());
    }

    private boolean canCross(BlockPos wall, Vec3d exit) {
        if (AnomalyEffects.teleportBlocked(owner) || !world.isChunkLoaded(wall)
                || !world.getBlockState(wall.down()).isSideSolidFullSquare(world,wall.down(),Direction.UP)
                || !TeleportLanding.safe(world,owner,exit,true)) return false;
        var lower = world.getBlockState(wall);
        boolean fence = lower.isIn(BlockTags.FENCES) || lower.isIn(BlockTags.FENCE_GATES)
                && !lower.getOrEmpty(Properties.OPEN).orElse(false);
        for (int y=0; y<=1; y++) {
            BlockPos pos=wall.up(y);
            var state=world.getBlockState(pos);
            if (fence && y==1 && state.isAir()) continue;
            if (!state.getFluidState().isEmpty() || state.getHardness(world,pos)<0
                    || !state.isFullCube(world,pos) && !(fence && (y==0 || state.isIn(BlockTags.FENCES)))) return false;
        }
        BlockPos end=BlockPos.ofFloored(exit);
        var beyond=world.getBlockState(end);
        if (beyond.isIn(BlockTags.FENCES) || beyond.isIn(BlockTags.FENCE_GATES)
                && !beyond.getOrEmpty(Properties.OPEN).orElse(false)) return false;
        BlockPos floor = BlockPos.ofFloored(exit.add(0,-.04,0));
        return world.getBlockState(floor).isSideSolidFullSquare(world,floor,Direction.UP);
    }

    void pierce() {
        if (pierceOrigin != null || owner.hasVehicle() || owner.isSleeping() || owner.squaredDistanceTo(feet)>4
                || AbilityUseGuard.fullyControlled(owner) || owner.hasStatusEffect(SscAddon.SHEEP_FORM)
                || !TeleportLanding.safe(world, owner, feet, true)) return;
        pierceOrigin = feet;
        play(SoundEvents.BLOCK_POINTED_DRIPSTONE_LAND, .9f, 1.3f);
        var source = ImpactDamageSource.fromCenter(owner.getDamageSources().playerAttack(owner), feet);
        Box column = new Box(feet.x-1, feet.y, feet.z-1, feet.x+1, feet.y+2, feet.z+1);
        for (var target : world.getEntitiesByClass(LivingEntity.class, column, e -> e != owner)) {
            if (!AbilityUseGuard.enemy(owner,target) || !touches(feet,target)) continue;
            // The crossing hit can happen on the immediately preceding tick.
            int previous = target.timeUntilRegen;
            if (struck.contains(target.getUuid())) target.timeUntilRegen = 0;
            if (!hit(target,source,6f)) target.timeUntilRegen = previous;
        }
    }

    private boolean touches(Vec3d point, LivingEntity target) {
        var box = target.getBoundingBox();
        double dx = point.x-MathHelper.clamp(point.x,box.minX,box.maxX);
        double dz = point.z-MathHelper.clamp(point.z,box.minZ,box.maxZ);
        return dx*dx + dz*dz <= 1 && SandSkills.clearLine(owner,point,target);
    }

    private boolean hit(LivingEntity target, DamageSource source, float damage) {
        striking = target;
        try {
            if (target instanceof EnderDragonEntity dragon) return dragon.head.damage(source,damage);
            return target.damage(source,damage);
        } finally {
            striking = null;
        }
    }

    private void sweep(Vec3d from, Vec3d to) {
        Vec3d step = to.subtract(from);
        double length = step.horizontalLengthSquared();
        Box scan = new Box(from,to).expand(1,1.2,1);
        for (var e : world.getEntitiesByClass(LivingEntity.class, scan, e -> e!=owner && !struck.contains(e.getUuid()))) {
            if (!AbilityUseGuard.enemy(owner,e)) continue;
            double t = length==0 ? 0 : MathHelper.clamp(((e.getX()-from.x)*step.x+(e.getZ()-from.z)*step.z)/length,0,1);
            Vec3d closest = from.lerp(to,t);
            if (Math.abs(closest.y-e.getY())>1.01 && !(e instanceof EnderDragonEntity || e instanceof WitherEntity)) continue;
            if (!touches(closest,e)) continue;
            float damage = (6 + 2*GoldenSandstormErosionBrand.sandLayers(owner,e)) * (e instanceof PlayerEntity ? 1f : 1.5f);
            struck.add(e.getUuid());
            hit(e,owner.getDamageSources().indirectMagic(owner,owner),damage);
        }
    }
}
