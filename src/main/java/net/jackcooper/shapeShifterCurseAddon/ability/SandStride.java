package net.jackcooper.shapeShifterCurseAddon.ability;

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
    private double wallTravel;
    private Direction wallFace;
    LivingEntity striking;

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
        if (direction.lengthSquared() > 0 && world.getTime()-inputTick < 15 && !SandSkills.rooted(owner)) {
            var ground = world.getBlockState(BlockPos.ofFloored(feet.x,feet.y-.04,feet.z));
            double speed = ground.isOf(Blocks.SAND) || ground.isOf(Blocks.RED_SAND) || ground.isOf(Blocks.SOUL_SAND) ? .5 : .35;
            Vec3d next = step(feet.add(direction.multiply(speed)));
            if (next != null) {
                feet = next;
                wallTravel = 0;
            } else {
                Vec3d exit = crossWall(speed);
                if (exit != null) {
                    feet = exit;
                    crossed = true;
                    wallTravel = 0;
                    play(SoundEvents.BLOCK_SAND_BREAK, .85f, .79f);
                }
            }
        } else wallTravel = 0;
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

    /** Pay the horizontal distance before crossing. No tick ever leaves the player inside a block. */
    private @Nullable Vec3d crossWall(double speed) {
        if (AnomalyEffects.teleportBlocked(owner)) return null;
        double half = owner.getWidth()*.5;
        Vec3d origin = feet.add(0,.35,0);
        var hit = world.raycast(new RaycastContext(origin,origin.add(direction.multiply(half*1.42+speed+.02)),
                RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,owner));
        Direction face = hit.getSide();
        if (hit.getType()!=HitResult.Type.BLOCK || !face.getAxis().isHorizontal()) {
            wallTravel=0;
            return null;
        }
        BlockPos wall = hit.getBlockPos();
        Vec3d normal = Vec3d.of(face.getVector()).negate();
        double dot = direction.dotProduct(normal);
        if (dot < .7 || !world.isChunkLoaded(wall) || !world.isChunkLoaded(wall.offset(face.getOpposite()))
                || !world.getWorldBorder().contains(wall)) return null;
        for (int y=0; y<=1; y++) {
            var state = world.getBlockState(wall.up(y));
            if (state.isAir() || !state.getFluidState().isEmpty() || state.getHardness(world,wall.up(y))<0
                    || !state.isFullCube(world,wall.up(y))) return null;
        }
        if (!world.getBlockState(wall.down()).isSideSolidFullSquare(world,wall.down(),Direction.UP)) return null;
        if (wallFace != face) wallTravel = 0;
        wallFace = face;
        double distance = hit.getPos().distanceTo(origin)+(1+half+.025)/dot;
        Vec3d exit = feet.add(direction.multiply(distance));
        if (!TeleportLanding.safe(world,owner,exit,true) || !world.getBlockState(BlockPos.ofFloored(exit.add(0,-.04,0)))
                .isSideSolidFullSquare(world,BlockPos.ofFloored(exit.add(0,-.04,0)),Direction.UP)) {
            wallTravel = 0;
            return null;
        }
        wallTravel += speed;
        return wallTravel >= distance ? exit : null;
    }

    private void sweep(Vec3d from, Vec3d to) {
        Vec3d step = to.subtract(from);
        double length = step.horizontalLengthSquared();
        Box scan = new Box(from,to).expand(1,1.2,1);
        for (var e : world.getEntitiesByClass(LivingEntity.class, scan, e -> e!=owner && !struck.contains(e.getUuid()))) {
            if (!SandSkills.enemy(owner,e)) continue;
            double t = length==0 ? 0 : MathHelper.clamp(((e.getX()-from.x)*step.x+(e.getZ()-from.z)*step.z)/length,0,1);
            Vec3d closest = from.lerp(to,t);
            if (Math.abs(closest.y-e.getY())>1.01 && !(e instanceof EnderDragonEntity || e instanceof WitherEntity)) continue;
            var box = e.getBoundingBox();
            double dx=closest.x-MathHelper.clamp(closest.x,box.minX,box.maxX);
            double dz=closest.z-MathHelper.clamp(closest.z,box.minZ,box.maxZ);
            if (dx*dx+dz*dz > 1 || !SandSkills.clearLine(owner,closest,e)) continue;
            float damage = (6 + 2*GoldenSandstormErosionBrand.sandLayers(owner,e)) * (e instanceof PlayerEntity ? 1f : 1.5f);
            struck.add(e.getUuid());
            striking = e;
            try {
                var source = owner.getDamageSources().indirectMagic(owner,owner);
                if (e instanceof EnderDragonEntity dragon) dragon.head.damage(source,damage);
                else e.damage(source,damage);
            } finally {
                striking = null;
            }
        }
    }
}
