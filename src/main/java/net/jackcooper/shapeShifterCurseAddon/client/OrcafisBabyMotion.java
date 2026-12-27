package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.gson.JsonObject;
import java.util.Arrays;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisBabyHitboxes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormModel;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import net.onixary.shapeShifterCurseFabric.render.form_render.sub_controller.FormEyeBlinkController;

/** 单个玩家的动作时钟；不在共享的 GeckoLib 模型上保存玩家状态。 */
final class OrcafisBabyMotion {
    static final String EYELID = "eyelid";
    private static final FormEyeBlinkController BLINK = blinkController();
    private static final int STROKE_TICKS = 6;
    private final BoughClips.Library library;
    private final BoughClips.Clip eyesOpen, eyesClose;
    final int eyelidOffset;
    private double lidStart = Double.NEGATIVE_INFINITY;
    private float lidTime;
    float[] pose;
    private float[] previous;
    private BoughClips.Clip clip;
    private double lastSample = Double.NaN, blendStart, clipStart;
    private float blendTicks;
    private int aerialStart, landedAt, sampledAge = -1, lastAttackTick;
    private boolean airborne, rising, movingTakeoff, landing;
    private String gait = "idle";
    private int digStart = -STROKE_TICKS - 2, firstStroke;
    OrcafisPlacement placement;
    boolean remoteMining;
    float stroke, finReach, grip;
    float yaw, pitch, jaw, crouch;
    int revision;

    OrcafisBabyMotion(BoughClips.Library library) {
        this.library = library;
        eyelidOffset = Arrays.asList(library.bones()).indexOf(EYELID) * BoughClips.STRIDE;
        eyesOpen = library.clips().get("eyes_open");
        eyesClose = library.clips().get("eyes_close");
        pose = new float[library.bones().length * BoughClips.STRIDE];
        previous = new float[pose.length];
    }

    private BoughClips.Clip require(String name) {
        BoughClips.Clip loaded = library.clips().get(name);
        if (loaded == null) throw new IllegalArgumentException("Missing " + name + " in " + OrcafisBabyAnimation.RESOURCE);
        return loaded;
    }

    void dig(int age) {
        placement = null;
        if (age < digStart || age - digStart >= STROKE_TICKS + 2) firstStroke = age;
        if (age < digStart || age - digStart >= STROKE_TICKS) digStart = age;
    }

    void place(PlayerEntity player, Hand hand, Item item, BlockPos target, float delta) {
        double now = player.age + (double)delta;
        if (placement != null && !placement.active(player, now)) placement = null;
        if (placement != null) placement.sample(player, now);
        placement = new OrcafisPlacement(player, hand, item, target, now, placement);
        remoteMining = false;
        digStart = -STROKE_TICKS - 2;
    }

    void firstPersonWork(PlayerEntity player, float delta) {
        if (!FrozenAnimationDrivers.paused(player))
            blockWork(player, player.age + (double) delta, OrcafisBabySkills.attack(player) != 0
                    || OrcafisBabySkills.jetting(player));
    }

    private void blockWork(PlayerEntity player, double now, boolean busy) {
        finReach = 0;
        if (busy || player.isUsingItem() || !player.isAlive() || player.isSleeping() || player.isSpectator()) {
            digStart = -STROKE_TICKS - 2;
            placement = null;
            stroke = grip = 0;
            return;
        }
        if (placement != null) {
            if (placement.active(player, now)) {
                placement.sample(player, now);
                boolean right = (placement.hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT);
                finReach = (right ? 1 : -1) * placement.reach * (placement.mouth ? .28f : .91f);
                stroke = grip = 0;
                return;
            }
            placement = null;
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

    private static FormEyeBlinkController blinkController() {
        // SSC 默认缩小眼睛。这里动画控制的是眼皮，反过来用 0 表示睁眼，1 表示闭眼。
        JsonObject config = new JsonObject();
        config.addProperty("eye", EYELID);
        config.addProperty("open_scale", 0);
        config.addProperty("close_scale", 1);
        return new FormEyeBlinkController(config);
    }

    private void sampleEyes(FormModel model, PlayerEntity player, float delta, double now,
                            boolean sleeping, boolean changed, boolean interrupted) {
        // 旧资源包的模型和动作没有独立眼皮。
        if (eyelidOffset < 0) return;
        pose[eyelidOffset + 7] = 0;
        if (eyesOpen == null || eyesClose == null) return;
        var lid = model.getCachedGeoBone(EYELID);
        if (lid == null) return;

        float length = eyesClose.length;
        float middle = length * .5f;
        float from = Math.min(lidTime, length - lidTime);
        if (interrupted) {
            // 刚进入追踪范围时直接匹配当前姿态，不重放入睡。
            lidStart = Double.NEGATIVE_INFINITY;
        } else if (changed) {
            // 入睡第 3 刻开始合眼。醒来先抬头，随后播放同一片段的后半段。
            // 中途变向时从当前开合量接上，避免先闪回睁眼帧。
            float delay = sleeping ? (from == 0 ? 3 : 0) : (from == middle ? 4 : 0);
            lidStart = now + delay - 20 * (sleeping ? from : middle - from);
        }
        // 睡眠入口通知 SSC 取消随机眨眼。保持闭眼时无需每帧重新安排。
        if (!sleeping || changed || interrupted) BLINK.update(model, player, delta);
        if (sleeping) {
            lidTime = MathHelper.clamp((float) ((now - lidStart) / 20), 0, middle);
        } else if (now < lidStart + middle * 20) {
            lidTime = middle + Math.max(0, (float) ((now - lidStart) / 20));
        } else {
            // 沿用 SSC 的玩家时钟和可配置间隔，将前后半程映射回原动画的合眼、停留和睁眼。
            float time = lid.getScaleY() * middle;
            lidTime = time < from ? length - time : time;
        }
        if (lidTime <= 0 || lidTime >= length) eyesOpen.sampleBone(eyelidOffset, 0, pose);
        else eyesClose.sampleBone(eyelidOffset, lidTime, pose);
    }

    private String movement(PlayerEntity player, boolean sleeping) {
        // SSC keeps feral players in STANDING while their sleeping position is set.
        if (sleeping) {
            sampledAge = player.age;
            airborne = landing = movingTakeoff = false;
            return "sleep";
        }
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
        boolean air = (!player.isOnGround() || settling) && !player.hasVehicle()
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
        if (surfing) return "swim_surface";
        if (water && !OrcafisBabySkills.diving(player)) return moving ? "swim_surface" : "swim_surface_idle";
        if (water) return moving || Math.abs(dy) > .03 ? "swim" : "swim_idle";
        if (landing) return "jump_land";
        if (!moving || player.hasVehicle()) return "idle";
        return player.isSprinting() ? "run" : "walk";
    }

    void sample(PlayerEntity player, float delta, FormModel model) {
        double now = player.age + (double) delta;
        boolean sleeping = player.isSleeping();
        boolean changingSleep = sleeping != gait.equals("sleep");
        // 同刻的世界、背包和特效采样可能给出不同的部分刻，不能逐层倒带。
        if (sampledAge == player.age && now <= lastSample) {
            if (!changingSleep) return;
            now = lastSample;
        }
        if (clip != null && FrozenAnimationDrivers.paused(player)) return;
        if (player.age != sampledAge || changingSleep) gait = movement(player, sleeping);
        int attack = sleeping ? 0 : OrcafisBabySkills.attack(player);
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
            if (!interrupted && !striking) {
                if (sleeping) blendTicks = 18;
                else if (clip == library.clips().get("sleep")) blendTicks = 12;
                else if (movingTakeoff && gait.equals("jump_start")) blendTicks = 4;
            }
            // 咬合、转尾始终从收到动作时计时，骨骼混合不额外延迟命中相位。
            clipStart = now - delta;
            blendStart = striking ? clipStart - elapsed : now;
            clip = next;
        }
        lastAttackTick = elapsed;
        // jump_start 末帧与 jump_land 首帧相同，空中保持到触地。独立的完整跳跃
        // 自带第二次蓄力和回弹，只在直接走下悬崖时借用其中的下落姿势。
        double ticks = striking ? elapsed + delta : now - clipStart;
        if (striking && OrcafisBabySkills.holdingPrey(player)) ticks = 7;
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
        sampleEyes(model, player, delta, now, sleeping, changingSleep, interrupted);
        boolean jet = OrcafisBabySkills.jetting(player);
        blockWork(player, now, striking || jet);
        lastSample = now;
        revision++;
        if (sleeping) {
            // Let the folded foreflipper support the jaw independently of camera or held-item input.
            yaw = pitch = jaw = crouch = 0;
            return;
        }
        float alpha = interrupted ? 1 : Math.min(1f, (float) dt * .6f);
        // 姿态由实际可用高度决定；松开潜行键后，低矮通道内仍须保持低头。
        boolean low = player.getPose() == EntityPose.CROUCHING || crawling(player);
        crouch = MathHelper.stepTowards(crouch, low ? 1 : 0, interrupted ? 1 : (float) dt / 5);
        // Keep the same neck posture through the last block, even after the stack is consumed.
        boolean placing = placement != null && placement.mouth;
        float open = OrcafisBabyHitboxes.jawOpening(player, (float) now, jet);
        if (stroke != 0) open = player.getMainHandStack().isEmpty() ? .4f * Math.max(0, stroke) : .33f;
        if (placing) open = MathHelper.lerp(placement.open, placement.release < 1 ? .22f : open, .56f);
        jaw = placing ? open : MathHelper.lerp(alpha, jaw, striking ? 0 : open);
        float body = LongNeckRenderUtils.lerpAngle(delta, player.prevBodyYaw, player.bodyYaw);
        float eye = player.isMainPlayer() ? player.getYaw(delta)
                : LongNeckRenderUtils.lerpAngle(delta, player.prevHeadYaw, player.headYaw);
        float weight = striking ? .15f : gait.startsWith("climb") ? .4f : 1f;
        float limit = jet ? 75f : 48f;
        yaw = MathHelper.lerp(alpha, yaw, MathHelper.clamp(MathHelper.wrapDegrees(eye - body), -limit, limit) * weight);
        float look = player.isSwimming() || player.isFallFlying() ? 0 : player.getPitch(delta);
        pitch = MathHelper.lerp(alpha, pitch, MathHelper.clamp(look, jet ? -64f : -24f, jet ? 55f : 32f) * weight);
    }

    boolean hasLowClip() {
        return clip == library.clips().get("sneak") || clip == library.clips().get("sneak_idle");
    }

    boolean walking() {
        return gait.equals("walk") || gait.equals("run");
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
