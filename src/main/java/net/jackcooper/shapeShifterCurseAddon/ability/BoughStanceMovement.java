package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.evolution.BoughTree;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

final class BoughStanceMovement {
    // Cumulative distances from takeoff. Each step slows by 0.2 blocks/tick into the release.
    private static final double[] POUNCE_OFFSETS = {1.4, 2.6, 3.6, 4.4, 5.0};
    private static final double EXIT_SPEED = 0.4;
    private static final int SPEED_TICKS = 60;
    private static final int COOLDOWN_TICKS = 60;
    private static final EntityAttributeModifier RISE_SPEED = new EntityAttributeModifier(
            UUID.fromString("259a2918-b33f-4ceb-852f-9c8462e953a6"), "Bough rising stride",
            0.40, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);

    private Vec3d direction;
    private Vec3d takeoff;
    private long lastPush;
    private int step;
    private int speedUntil;

    void change(ServerPlayerEntity player, boolean prone) {
        clear(player);
        if (!EvolutionTalents.isActive(player, prone ? BoughTree.POUNCE : BoughTree.RISE)) return;
        String cooldown = prone ? BoughStance.POUNCE_COOLDOWN : BoughStance.RISE_COOLDOWN;
        if (SkillCooldowns.remaining(player, cooldown) > 0) return;
        if (!prone) {
            player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).addTemporaryModifier(RISE_SPEED);
            speedUntil = player.age + SPEED_TICKS;
            SkillCooldowns.force(player, cooldown, COOLDOWN_TICKS);
            AddonSoundRange.play(player.getWorld(), null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, .9f, 1.3f);
        } else if (!player.hasVehicle() && !player.isSleeping()) {
            // On the ground a downward gaze aims along the floor. In the air it still aims down.
            float pitch = player.getPitch();
            if (player.isOnGround()) pitch = Math.min(pitch, 0f);
            direction = Vec3d.fromPolar(pitch, player.getYaw()).normalize();
            takeoff = player.getPos();
            step = 0;
            if (push(player)) {
                SkillCooldowns.force(player, cooldown, COOLDOWN_TICKS);
                AddonSoundRange.play(player.getWorld(), null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, .85f, .8f);
                BoughStance.sendAnimation(player, BoughStance.POUNCE);
            }
        }
    }

    void tick(ServerPlayerEntity player) {
        if (speedUntil != 0 && player.age >= speedUntil) clear(player);
        if (direction != null && lastPush != player.getWorld().getTime()) push(player);
    }

    private boolean push(ServerPlayerEntity player) {
        Vec3d before = player.getPos();
        Vec3d destination = takeoff.add(direction.multiply(POUNCE_OFFSETS[step++]));
        Vec3d movement = destination.subtract(before);
        if (movement.lengthSquared() > 1.5 * 1.5 || player.hasVehicle() || !player.isAlive() || player.isSleeping()
                || GrudgeVines.bound(player)) {
            clear(player);
            return false;
        }
        player.move(MovementType.SELF, PlayerMomentum.advance(player, before, movement));
        if (player.squaredDistanceTo(before) <= 1.0E-8) {
            clear(player);
            return false;
        }
        boolean reached = player.squaredDistanceTo(destination) <= 1.0E-8;
        boolean last = step == POUNCE_OFFSETS.length;
        Vec3d momentum = last && reached ? direction.multiply(EXIT_SPEED) : Vec3d.ZERO;
        player.setVelocity(momentum);
        GroundStep.sync(player, player.getPos(), momentum);
        lastPush = player.getWorld().getTime();
        if (last || !reached) clear(player);
        return true;
    }

    void clear(ServerPlayerEntity player) {
        direction = null;
        takeoff = null;
        if (speedUntil != 0) {
            player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).removeModifier(RISE_SPEED);
            speedUntil = 0;
        }
    }
}
