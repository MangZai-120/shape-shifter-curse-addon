package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;

/** 单个玩家的动作时钟；不在共享的 GeckoLib 模型上保存玩家状态。 */
final class OrcafisBabyMotion {
    private final BoughClips.Library library;
    float[] pose;
    private float[] previous;
    private BoughClips.Clip clip;
    private double lastSample = Double.NaN, blendStart, clipStart;
    private float blendTicks;
    private int aerialStart, landedAt, sampledAge = -1, lastAttackTick;
    private boolean airborne, rising, movingTakeoff, landing;
    private String gait = "idle";
    float yaw, pitch, jaw, crouch;
    int revision;

    OrcafisBabyMotion(BoughClips.Library library) {
        this.library = library;
        pose = new float[library.bones().length * BoughClips.STRIDE];
        previous = new float[pose.length];
    }

    private BoughClips.Clip require(String name) {
        BoughClips.Clip loaded = library.clips().get(name);
        if (loaded == null) throw new IllegalArgumentException("Missing " + name + " in " + OrcafisBabyAnimation.RESOURCE);
        return loaded;
    }

    private String movement(PlayerEntity player) {
        int age = player.age;
        double dy = player.getY() - player.prevY;
        boolean water = player.isTouchingWater() || player.isSubmergedInWater();
        boolean wall = OrcafisBabySkills.climbing(player);
        boolean flying = player.isFallFlying() || player.getAbilities().flying;
        boolean surfing = OrcafisBabySkills.surfing(player);
        boolean moving = player.limbAnimator.getSpeed() > .045f
                || player.squaredDistanceTo(player.prevX, player.getY(), player.prevZ) > .0004;
        // 旁观者先收到落地标志，角色的插值位置可能还在下降。
        boolean settling = airborne && !player.isMainPlayer() && dy < -.025;
        boolean air = (!player.isOnGround() || settling) && !player.hasVehicle() && !player.isSleeping()
                && !water && !wall && !flying && !surfing;
        if (age - sampledAge > 3 || age < sampledAge) {
            airborne = false;
            landing = false;
        }
        sampledAge = age;
        if (air && !airborne) {
            aerialStart = age;
            rising = dy > .015 || player.getVelocity().y > .08;
            movingTakeoff = moving;
        }
        if (!air && airborne && player.isOnGround() && age - aerialStart >= 2) {
            landing = true;
            landedAt = age;
        }
        airborne = air;
        // 行进中着地后直接接回步态，避免先昂首回到静止姿势。
        if (air || flying || wall || water || age - landedAt >= (moving ? 3 : 10)) landing = false;
        if (flying) return "fly";
        if (wall) return dy < -.01 ? "climb_slide" : "climb";
        if (air) return rising ? "jump_start" : "jump";
        if (surfing || water && !player.isSubmergedInWater()) return "swim_surface";
        if (water) return moving || Math.abs(dy) > .03 ? "swim" : "swim_idle";
        if (landing) return "jump_land";
        if (!moving || player.hasVehicle()) return "idle";
        return player.isSprinting() ? "run" : "walk";
    }

    void sample(PlayerEntity player, float delta) {
        double now = player.age + (double) delta;
        // 同刻的世界、背包和特效采样可能给出不同的部分刻，不能逐层倒带。
        if (sampledAge == player.age && now <= lastSample || clip != null && FrozenAnimationDrivers.paused(player)) return;
        if (player.age != sampledAge) gait = movement(player);
        int attack = OrcafisBabySkills.attack(player);
        int elapsed = attack == 0 ? 0 : OrcafisBabySkills.attackTicks(player);
        String action = switch (attack) {
            case OrcafisBabySkills.BITE -> "attack";
            case OrcafisBabySkills.SPIN -> "tail_spin_360";
            default -> null;
        };
        boolean striking = action != null && player.isAlive();
        BoughClips.Clip next = require(striking ? action : gait);
        double dt = now - lastSample;
        boolean interrupted = clip == null || dt < 0 || dt > 4;
        if (clip != next || striking && elapsed < lastAttackTick || interrupted) {
            float[] before = previous;
            previous = pose;
            pose = before;
            blendTicks = interrupted ? 0 : next.loop ? 3 : 1.5f;
            if (!interrupted && !striking && movingTakeoff && gait.equals("jump_start")) blendTicks = 4;
            // 咬合、转尾始终从收到动作时计时，骨骼混合不额外延迟命中相位。
            clipStart = now - delta;
            blendStart = striking ? clipStart - elapsed : now;
            clip = next;
        }
        lastAttackTick = elapsed;
        // jump_start 末帧与 jump_land 首帧相同，空中保持到触地。独立的完整跳跃
        // 自带第二次蓄力和回弹，只在直接走下悬崖时借用其中的下落姿势。
        double ticks = striking ? elapsed + delta : now - clipStart;
        if (!striking) {
            ticks = switch (gait) {
                case "jump_start" -> now - aerialStart + (movingTakeoff ? 2.5 : 0);
                case "jump" -> .65 * clip.length * 20;
                case "jump_land" -> now - landedAt;
                default -> ticks;
            };
        }
        float seconds = clip.loop ? (float)(ticks / 20 % clip.length) : (float)(ticks / 20);
        clip.sample(seconds, pose);
        if (blendTicks > 0 && now - blendStart < blendTicks) {
            float u = MathHelper.clamp((float)(now - blendStart) / blendTicks, 0, 1);
            float weight = u * u * (3 - 2 * u);
            // 片段内部保留连续的整圈旋转；仅在换动作时沿最短弧回到下一姿态。
            for (int i = 0; i < pose.length; i += BoughClips.STRIDE) {
                BoughAnimation.blendBone(previous, pose, pose, i, weight);
            }
        }
        float alpha = interrupted ? 1 : Math.min(1f, (float) dt * .6f);
        // 姿态由实际可用高度决定；松开潜行键后，低矮通道内仍须保持低头。
        boolean low = player.getPose() == EntityPose.CROUCHING || crawling(player);
        crouch = MathHelper.stepTowards(crouch, low ? 1 : 0, interrupted ? 1 : (float) dt / 5);
        boolean jet = OrcafisBabySkills.jetting(player);
        boolean eating = player.isUsingItem() && (player.getActiveItem().getUseAction() == UseAction.EAT
                || player.getActiveItem().getUseAction() == UseAction.DRINK);
        float open = jet ? 1f : eating ? .54f + .32f * MathHelper.cos((float) now * 1.45f)
                : player.getMainHandStack().isEmpty() ? 0 : .22f;
        jaw = MathHelper.lerp(alpha, jaw, striking ? 0 : open);
        float body = LongNeckRenderUtils.lerpAngle(delta, player.prevBodyYaw, player.bodyYaw);
        float eye = player.isMainPlayer() ? player.getYaw(delta)
                : LongNeckRenderUtils.lerpAngle(delta, player.prevHeadYaw, player.headYaw);
        float weight = striking ? .15f : gait.startsWith("climb") ? .4f : 1f;
        float limit = jet ? 75f : 48f;
        yaw = MathHelper.lerp(alpha, yaw, MathHelper.clamp(MathHelper.wrapDegrees(eye - body), -limit, limit) * weight);
        float look = player.isSwimming() || player.isFallFlying() ? 0 : player.getPitch(delta);
        pitch = MathHelper.lerp(alpha, pitch, MathHelper.clamp(look, jet ? -64f : -24f, jet ? 55f : 32f) * weight);
        lastSample = now;
        revision++;
    }

    static boolean crawling(PlayerEntity player) {
        return player.getPose() == EntityPose.SWIMMING && !player.isTouchingWater() && !player.isSubmergedInWater();
    }
}
