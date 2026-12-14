package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.evolution.BoughTree;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.Set;
import java.util.UUID;

final class BoughStanceMovement {
    private static final int POUNCE_TICKS = 4;
    private static final int SPEED_TICKS = 60;
    private static final int COOLDOWN_TICKS = 60;
    private static final EntityAttributeModifier RISE_SPEED = new EntityAttributeModifier(
            UUID.fromString("259a2918-b33f-4ceb-852f-9c8462e953a6"), "Bough rising stride",
            0.40, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);

    private Vec3d step;
    private Vec3d nextPosition;
    private long lastPush;
    private int remainingPushes;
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
            step = Vec3d.fromPolar(pitch, player.getYaw()).multiply(3.0 / POUNCE_TICKS);
            nextPosition = player.getPos().add(step);
            remainingPushes = POUNCE_TICKS;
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
        if (step != null && lastPush != player.getWorld().getTime()) push(player);
    }

    private boolean push(ServerPlayerEntity player) {
        Vec3d movement = nextPosition.subtract(player.getPos());
        var swept = player.getBoundingBox().stretch(movement);
        if (movement.lengthSquared() > 1.5 * 1.5 || player.hasVehicle() || !player.isAlive() || player.isSleeping()
                || !player.getWorld().getWorldBorder().contains(swept) || !player.getWorld().isSpaceEmpty(player, swept)) {
            clear(player);
            return false;
        }
        // Keep the four destinations fixed at takeoff. Client packet timing must not add or lose a step.
        Vec3d before = player.getPos();
        player.move(MovementType.SELF, movement);
        player.setVelocity(Vec3d.ZERO);
        if (ServerPlayNetworking.canSend(player, BoughStance.POUNCE_STEP)) {
            var stepPacket = PacketByteBufs.create();
            stepPacket.writeDouble(player.getX()).writeDouble(player.getY()).writeDouble(player.getZ());
            ServerPlayNetworking.send(player, BoughStance.POUNCE_STEP, stepPacket);
        }
        player.networkHandler.requestTeleport(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch(),
                Set.of(PositionFlag.X_ROT, PositionFlag.Y_ROT));
        lastPush = player.getWorld().getTime();
        if (--remainingPushes == 0 || player.getPos().squaredDistanceTo(nextPosition) > 1.0E-8) clear(player);
        else nextPosition = nextPosition.add(step);
        return player.getPos().squaredDistanceTo(before) > 1.0E-8;
    }

    void clear(ServerPlayerEntity player) {
        step = null;
        nextPosition = null;
        if (speedUntil != 0) {
            player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).removeModifier(RISE_SPEED);
            speedUntil = 0;
        }
    }
}
