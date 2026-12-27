package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Den;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** The lethal hit determines credit even if its author leaves before the rescue expires. */
final class OrcafisRescue {
    final UUID killer;
    final boolean playerKill;
    private final DamageSource source;
    private int remaining;
    private UUID helper;
    private int protectedTicks;
    private Vec3d restingAt;
    private double fallSpeed;

    OrcafisRescue(OrcafisEntity adult, DamageSource hit, LivingEntity attacker) {
        LivingEntity credited = adult.getPrimeAdversary();
        if (credited == null) credited = attacker;
        source = hit;
        killer = credited == null ? null : credited.getUuid();
        playerKill = credited instanceof PlayerEntity;
        remaining = 600;
    }

    OrcafisRescue(NbtCompound tag) {
        source = null;
        killer = tag.containsUuid("Killer") ? tag.getUuid("Killer") : null;
        playerKill = tag.getBoolean("Player");
        remaining = Math.min(600, tag.getInt("Remaining"));
    }

    NbtCompound save() {
        NbtCompound tag = new NbtCompound();
        if (killer != null) tag.putUuid("Killer", killer);
        tag.putBoolean("Player", playerKill);
        tag.putInt("Remaining", remaining);
        return tag;
    }

    void start(ServerPlayerEntity p) {
        if (helper != null || !OrcafisProvisions.hasFish(p, 8)) return;
        helper = p.getUuid();
        protectedTicks = 0;
        OrcafisFamily.tell(p, "stay", 5);
    }

    boolean tick(ServerWorld world, OrcafisEntity parent, Den den) {
        if (parent.getHealth() != 1) parent.setHealth(1);
        settle(world, parent);
        if (helper != null) {
            ServerPlayerEntity p = world.getServer().getPlayerManager().getPlayer(helper);
            if (p == null || !den.calves.containsKey(helper) || !OrcafisBabyForm.is(p)
                    || !OrcafisFamilyMenu.near(p, parent) || !OrcafisProvisions.hasFish(p, 8)) {
                helper = null;
            } else if (++protectedTicks >= 100 && OrcafisProvisions.payFish(p, 8)) {
                parent.setDowned(false);
                parent.setHealth(parent.getMaxHealth() * .3f);
                parent.playSound(OrcafisSounds.AMBIENT, 1.4f, .9f);
                world.spawnParticles(ParticleTypes.HEART, parent.getX(), parent.getY() + 1.8, parent.getZ(), 8, 1, .5, 1, .03);
                OrcafisFamily.tell(p, "saved");
                return true;
            } else if (protectedTicks % 20 == 0) OrcafisFamily.tell(p, "stay", 5 - protectedTicks / 20);
        }
        if (--remaining <= 0) {
            DamageSource finalHit = source;
            if (finalHit == null) {
                if (killer != null && world.getEntity(killer) instanceof LivingEntity attacker) {
                    finalHit = attacker instanceof PlayerEntity p ? parent.getDamageSources().playerAttack(p)
                            : parent.getDamageSources().mobAttack(attacker);
                } else finalHit = parent.getDamageSources().generic();
            }
            parent.succumb(finalHit, playerKill);
            return true;
        }
        if (remaining % 20 == 0) {
            for (UUID child : den.calves.keySet()) {
                ServerPlayerEntity p = world.getServer().getPlayerManager().getPlayer(child);
                if (p != null && p.getWorld() == world && parent.squaredDistanceTo(p) <= 48 * 48
                        && !child.equals(helper) && OrcafisBabyForm.is(p)) {
                    OrcafisFamily.tell(p, parent.isFather() ? "father_time" : "mother_time", remaining / 20);
                }
            }
        }
        return false;
    }

    // A lethal hit cancels the authored leap. The adult has no vanilla gravity and its old
    // onGround flag can still describe the launch point, so resolve a real downward move.
    private void settle(ServerWorld world, OrcafisEntity parent) {
        if (parent.getPos().equals(restingAt) && remaining % 10 != 0) return;
        double y = parent.getY();
        fallSpeed = Math.min(.8, fallSpeed + .08);
        double end = stopAtSurface(world, parent.getBoundingBox(), y - fallSpeed);
        if (end < y) {
            parent.fallDistance = 0;
            parent.move(MovementType.SELF, new Vec3d(0, end - y, 0));
            parent.fallDistance = 0;
        }
        if (y - parent.getY() < fallSpeed - 1e-6) {
            restingAt = parent.getPos();
            fallSpeed = 0;
        } else restingAt = null;
    }

    // move() clips against actual block shapes. Fluids have no solid shape of their own.
    private static double stopAtSurface(ServerWorld world, Box body, double end) {
        int minX = MathHelper.floor(body.minX + 1e-7), maxX = MathHelper.floor(body.maxX - 1e-7);
        int minZ = MathHelper.floor(body.minZ + 1e-7), maxZ = MathHelper.floor(body.maxZ - 1e-7);
        int top = MathHelper.floor(body.minY), bottom = MathHelper.floor(end);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) return body.minY;
                for (int y = top; y >= bottom; y--) {
                    var fluid = world.getFluidState(pos.set(x, y, z));
                    if (fluid.isIn(FluidTags.WATER) || fluid.isIn(FluidTags.LAVA)) {
                        end = Math.max(end, y + fluid.getHeight(world, pos));
                        if (end >= body.minY) return body.minY;
                    }
                }
            }
        }
        return end;
    }
}
