package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;

/** 单个玩家的动作时钟；不在共享的 GeckoLib 模型上保存玩家状态。 */
final class OrcafisBabyMotion {
    private static final int STROKE_TICKS = 6;
    private final BoughClips.Library library;
    float[] pose;
    private float[] previous;
    private BoughClips.Clip clip;
    private double lastSample = Double.NaN, blendStart, clipStart;
    private float blendTicks;
    private int aerialStart, landedAt, sampledAge = -1, lastAttackTick;
    private boolean airborne, rising, movingTakeoff, landing;
    private String gait = "idle";
    private int digStart = -STROKE_TICKS - 2, firstStroke;
    private double placedAt;
    private float placementFrom;
    Hand placementHand;
    Item placementItem;
    float placement, placementPitch, placementYaw;
    boolean remoteMining;
    float stroke, finReach, grip;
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

    void dig(int age) {
        placementHand = null;
        if (age < digStart || age - digStart >= STROKE_TICKS + 2) firstStroke = age;
        if (age < digStart || age - digStart >= STROKE_TICKS) digStart = age;
    }

    void place(PlayerEntity player, Hand hand, Item item, BlockPos target, float delta) {
        double now = player.age + (double)delta;
        // Continuous building can be faster than the return stroke. Pick up where the neck is.
        placementFrom = placementHand == hand && placementItem == item ? reach(now) : 0;
        placementHand = hand;
        placementItem = item;
        placedAt = now;
        remoteMining = false;
        digStart = -STROKE_TICKS - 2;
        double x = target.getX() + .5 - player.getX();
        double y = target.getY() + .5 - player.getEyeY();
        double z = target.getZ() + .5 - player.getZ();
        double distance = Math.sqrt(x * x + z * z);
        float azimuth = (float)Math.toDegrees(Math.atan2(-x, z));
        placementYaw = distance < .1 ? 0 : MathHelper.clamp(MathHelper.wrapDegrees(azimuth - player.getYaw()), -24, 24);
        placementPitch = MathHelper.clamp((float)Math.toDegrees(Math.atan2(-y, distance)), -55, 65);
    }

    private float reach(double now) {
        float t = (float)(now - placedAt);
        if (t < 0 || t >= 6) return 0;
        return t < 2 ? MathHelper.lerp(smooth(t / 2), placementFrom, 1) : 1 - smooth((t - 2) / 4);
    }

    void firstPersonWork(PlayerEntity player, float delta) {
        if (!FrozenAnimationDrivers.paused(player))
            blockWork(player, player.age + (double) delta, OrcafisBabySkills.attack(player) != 0
                    || OrcafisBabySkills.jetting(player));
    }

    private void blockWork(PlayerEntity player, double now, boolean busy) {
        finReach = 0;
        placement = 0;
        if (busy || player.isUsingItem() || !player.isAlive() || player.isSleeping() || player.isSpectator()) {
            digStart = -STROKE_TICKS - 2;
            placementHand = null;
            stroke = grip = 0;
            return;
        }
        if (placementHand != null) {
            if (now >= placedAt && now < placedAt + 6) {
                placement = reach(now);
                boolean right = (placementHand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT);
                finReach = (right ? 1 : -1) * placement * .78f;
                stroke = grip = 0;
                return;
            }
            placementHand = null;
        }
        if (OrcafisBabySkills.rushing(player)) {
            digStart = -STROKE_TICKS - 2;
            stroke = grip = 0;
            return;
        }
        var client = MinecraftClient.getInstance();
        boolean held = player == client.player
                ? client.interactionManager != null && client.interactionManager.isBreakingBlock()
                : remoteMining && player.handSwinging;
        if (held) dig(player.age);
        double remaining = digStart + STROKE_TICKS + 2 - now;
        grip = smooth(MathHelper.clamp((float)Math.min(now - firstStroke, remaining) * .5f, 0, 1));
        float time = (float)(now - digStart) / STROKE_TICKS;
        // Short backswing, contact just before mid-stroke, then a longer recovery.
        if (time < 0 || time >= 1) stroke = 0;
        else if (time < .21f) stroke = -.5f * smooth(time / .21f);
        else if (time < .45f) stroke = -.5f + 1.5f * smooth((time - .21f) / .24f);
        else stroke = 1 - smooth((time - .45f) / .55f);
        if (time > 0 && time < 1 && player.getMainHandStack().isEmpty()) {
            float extension = MathHelper.sin(time * MathHelper.PI);
            finReach = (player.getMainArm() == Arm.RIGHT ? 1 : -1) * extension * extension;
        }
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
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
        if (!water && (player.getPose() == EntityPose.CROUCHING || crawling(player))) {
            return moving ? "sneak" : "sneak_idle";
        }
        if (surfing && OrcafisBabySkills.landRushing(player)) return "swim_ice_surface";
        if (surfing || water && !OrcafisBabySkills.diving(player)) return "swim_surface";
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
        boolean sliding = !striking && gait.equals("swim_ice_surface");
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
                case "swim_ice_surface" -> OrcafisBabySkills.landTicks(player, delta);
                case "jump_start" -> now - aerialStart + (movingTakeoff ? 2.5 : 0);
                case "jump" -> .65 * clip.length * 20;
                case "jump_land" -> now - landedAt;
                default -> ticks;
            };
        }
        float seconds = clip.loop ? (float)(ticks / 20 % clip.length) : (float)(ticks / 20);
        clip.sample(seconds, pose);
        if (sliding) groundFins();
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
        blockWork(player, now, striking || jet);
        boolean eating = player.isUsingItem() && (player.getActiveItem().getUseAction() == UseAction.EAT
                || player.getActiveItem().getUseAction() == UseAction.DRINK);
        float open = jet ? 1f : eating ? .54f + .32f * MathHelper.cos((float) now * 1.45f)
                : player.getMainHandStack().isEmpty() ? 0 : .22f;
        if (stroke != 0) open = player.getMainHandStack().isEmpty() ? .4f * Math.max(0, stroke) : .33f;
        if (placementHand == Hand.MAIN_HAND) open = MathHelper.lerp(placement, open, .68f);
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

    boolean hasLowClip() {
        return clip == library.clips().get("sneak") || clip == library.clips().get("sneak_idle");
    }

    // The source ice stroke dips through the surface like a swimmer. Flatten the downstroke
    // before pose blending so the pads meet solid ground and the tail clears it on recovery.
    private void groundFins() {
        String[] names = library.bones();
        for (int i = 0; i < names.length; i++) {
            int at = i * BoughClips.STRIDE;
            switch (names[i]) {
                case "allbody" -> pose[at + 4] = 1.35f + .25f * (pose[at + 4] - 3.5f);
                case "left_arm_front" -> pose[at + 2] = pose[at + 2] * .41f - 1.4f;
                case "right_arm_front" -> pose[at + 2] = pose[at + 2] * .41f + 1.4f;
                case "left_arm_2_front" -> pose[at + 2] += 4.5f;
                case "right_arm_2_front" -> pose[at + 2] -= 4.5f;
                case "left_arm_3_front" -> pose[at + 2] += 5;
                case "right_arm_3_front" -> pose[at + 2] -= 5;
                case "left_leg_1_front", "right_leg_1_front" -> pose[at + 2] *= .58f;
                case "left_leg_2_front" -> pose[at + 2] += 2;
                case "right_leg_2_front" -> pose[at + 2] -= 2;
                case "tail_1" -> pose[at] = pose[at] * .5f + 1.1f;
                case "tail_2", "tail_3", "tail_4", "tail_left", "tail_right" -> pose[at] *= .5f;
            }
        }
    }

    static boolean crawling(PlayerEntity player) {
        return player.getPose() == EntityPose.SWIMMING && !player.isTouchingWater() && !player.isSubmergedInWater();
    }
}
