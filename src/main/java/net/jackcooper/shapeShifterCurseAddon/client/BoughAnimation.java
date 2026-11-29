package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.gson.JsonObject;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel.ArmPose;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.onixary.shapeShifterCurseFabric.render.form_render.*;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.Map;
import java.util.WeakHashMap;

@SuppressWarnings("removal")
public final class BoughAnimation implements IModelAnimationSystem {
    private static final BoughClips CLIPS = BoughClips.INSTANCE;
    private static final Map<PlayerEntity, Motion> PLAYERS = new WeakHashMap<>();
    private Object baked;
    private final Vector3f savedArmRotation = new Vector3f();
    private final Vector3f savedArmPosition = new Vector3f();
    private GeoBone[] bones;
    private String[] names;
    private static final float LOCOMOTION_BLEND_TICKS = 4f;
    private static final float ACTION_BLEND_TICKS = 2f;
    private static final int BODY = 0, ARMS = 1, TAIL = 2;
    private int[] boneLayers;
    private float[] basePose;
    private float[] attackPose;
    private BoughTailAim tailAim;
    private GeoBone hiddenHead;

    @Override
    public void beforeRender(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity player,
                             MatrixStack matrices, VertexConsumerProvider buffers, int light, float limb, float distance,
                             float delta, float progress, float headYaw, float headPitch) {
        if (!LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) return;
        GeoBone head = model.getCachedGeoBone("BipedHead");
        if (head != null && !head.isHidden()) {
            hiddenHead = head;
            head.setHidden(true);
        }
        // Place the local body behind its eyes while keeping camera, crosshair and server ray coincident.
        offsetFirstPersonBody(matrices, player);
    }

    public static void offsetFirstPersonBody(MatrixStack matrices, PlayerEntity player) {
        matrices.translate(0, 0, BoughStance.isFeral(player) || player.isInSneakingPose() ? -1.05 : -0.68);
    }

    @Override
    public void afterRender(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity player,
                            MatrixStack matrices, VertexConsumerProvider buffers, int light, float limb, float distance,
                            float delta, float progress, float headYaw, float headPitch) {
        if (hiddenHead != null) {
            hiddenHead.setHidden(false);
            hiddenHead = null;
        }
    }

    private static final class Motion {
        String[] names;
        String baseClip, clip;
        float[] pose, previous;
        float started, attackStarted, lastBlock;
        int actionSequence;
        BoughAction attack;
        float contactTime;
        boolean soundPending;
        final Transition[] layers = {new Transition(), new Transition(), new Transition()};

        BoughClips.Clip activeStrike(float now) {
            if (attack == null) return null;
            BoughClips.Clip strike = CLIPS.get(attack.clip);
            float elapsed = now - (attack.isBlock() ? lastBlock : attackStarted);
            if (strike != null && elapsed < strike.length * 20f) return strike;
            attack = null;
            soundPending = false;
            return null;
        }
    }

    private static final class Transition {
        BoughClips.Clip target;
        int sequence;
        float start, duration, blend;
        boolean changed, playingAction;

        void update(BoughClips.Clip gait, BoughClips.Clip action, boolean useAction, int sequence, float now) {
            playingAction = useAction;
            changed = select(useAction ? action : gait, useAction ? sequence : 0, now,
                    useAction ? ACTION_BLEND_TICKS : LOCOMOTION_BLEND_TICKS);
            blend = weight(now);
        }

        // Return true only when a visible pose needs capturing for this layer.
        boolean select(BoughClips.Clip next, int playback, float now, float ticks) {
            if (target == next && sequence == playback) return false;
            boolean hasPose = target != null;
            target = next;
            sequence = playback;
            start = now;
            duration = hasPose ? ticks : 0;
            return hasPose;
        }

        float weight(float now) {
            return duration == 0 ? 1f : smooth((now - start) / duration);
        }
    }

    static void attack(PlayerEntity player, int id) {
        BoughAction attack = BoughAction.byId(id);
        if (attack == null) return;
        Motion motion = PLAYERS.computeIfAbsent(player, key -> new Motion());
        float now = player.age + MinecraftClient.getInstance().getTickDelta();
        BoughClips.Clip continuing = attack.isBlock() && motion.attack == attack ? motion.activeStrike(now) : null;
        if (continuing == null) {
            motion.attackStarted = now;
            motion.actionSequence++;
            if (attack.isBlock()) motion.contactTime = attack.firstContact();
        } else if (!motion.soundPending) {
            motion.contactTime = attack.nextContact((now - motion.attackStarted) / 20f, motion.contactTime, continuing.length);
        }
        if (attack.isBlock()) motion.lastBlock = now;
        motion.attack = attack;
        motion.soundPending = attack.isBlock();
    }

    static void playDueSounds(ClientWorld world, float delta) {
        PLAYERS.forEach((player, motion) -> {
            if (!motion.soundPending) return;
            float now = player.age + delta;
            if (player.getWorld() != world || player.isRemoved() || !player.isAlive() || player.isSleeping()
                    || !BoughStance.isFeral(player) || motion.activeStrike(now) == null) {
                motion.soundPending = false;
                return;
            }
            if ((now - motion.attackStarted) / 20f >= motion.contactTime) {
                motion.soundPending = false;
                motion.attack.playBlockSound(world, player.getLerpedPos(delta));
            }
        });
    }

    @Override public void loadConfig(JsonObject config) {}

    private static String locomotion(PlayerEntity p, boolean feral, float distance) {
        if (p.isSleeping()) return "sleep";
        if (p.hasVehicle()) return "ride";
        if (p.isFallFlying() || p.getAbilities().flying) return "jump_up";
        if (p.isSwimming()) return "swim";
        if (p.isClimbing()) {
            double heightChange = Math.abs(p.getY() - p.prevY);
            if (heightChange > 0.005) return "climb";
            if (!p.isOnGround()) return "climb_idle";
        }
        if (p.isTouchingWater() && !p.isOnGround()) return "float";
        if (!p.isTouchingWater() && !p.isInLava() && !p.isOnGround()) {
            return p.getVelocity().y > 0.015 || (p.getY() > p.prevY + 0.015) ? "jump_up" : "jump_fall";
        }
        if (distance < 0.035f) {
            if (feral && p.isOnGround() && p.isSneaking()) return "sit_ctrl";
            return feral ? "idle_ctrl" : "idle";
        }
        if (p.isSneaking()) return feral ? "sneak_2" : "sneak";
        if (feral) return p.isSprinting() ? "run_ctrl" : "walk_ctrl";
        return p.isSprinting() ? "run" : "walk";
    }

    @Override
    public void processAnimation(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity p,
                                 float limbAngle, float distance, float delta, float progress, float headYaw, float headPitch) {
        var current = model.getBakedModel(model.getModelResource(form.realAnimatable));
        if (current != baked || names != CLIPS.bones) {
            baked = current;
            names = CLIPS.bones;
            model.geoBoneCache.clear();
            bones = new GeoBone[names.length];
            boneLayers = new int[names.length];
            GeoBone shoulders = model.getCachedGeoBone("BipedArms");
            for (int i = 0; i < names.length; i++) {
                bones[i] = model.getCachedGeoBone(names[i]);
                if (names[i].matches("tail_[1-6]")) {
                    boneLayers[i] = TAIL;
                } else {
                    for (GeoBone bone = bones[i]; bone != null; bone = bone.getParent()) {
                        if (bone == shoulders) { boneLayers[i] = ARMS; break; }
                    }
                }
            }
            basePose = new float[names.length * BoughClips.STRIDE];
            attackPose = new float[basePose.length];
            tailAim = new BoughTailAim(model.getCachedGeoBone("tail_6"), names);
        }
        if (names.length == 0) return;
        Motion motion = PLAYERS.computeIfAbsent(p, key -> new Motion());
        if (motion.names != names) {
            motion.names = names;
            motion.pose = new float[names.length * BoughClips.STRIDE];
            motion.previous = motion.pose.clone();
            motion.baseClip = null;
            for (Transition layer : motion.layers) layer.target = null;
        }
        float now = p.age + delta;
        boolean feral = BoughStance.isFeral(p);
        String base = locomotion(p, feral, distance);
        var playerModel = renderer.getModel();
        boolean vanillaBow = (playerModel.rightArmPose == ArmPose.BOW_AND_ARROW || playerModel.leftArmPose == ArmPose.BOW_AND_ARROW)
                && isStandingBow(p);
        if (CLIPS.get(base) == null) base = feral ? "idle_ctrl" : "idle";
        if (p.isSleeping() || vanillaBow || motion.attack != null && (motion.attack.isHand() ? feral || !p.getMainHandStack().isEmpty() : !feral)) {
            motion.attack = null;
            motion.soundPending = false;
        }
        float attackTime = Math.max(0, (now - motion.attackStarted) / 20);
        BoughClips.Clip strike = motion.activeStrike(now);
        motion.clip = strike == null ? base : motion.attack.clip;
        if (!base.equals(motion.baseClip)) {
            motion.started = now;
            motion.baseClip = base;
        }
        BoughClips.Clip gait = CLIPS.get(base);
        boolean fullBody = strike != null && (base.equals("idle_ctrl") || base.equals("idle"));
        int actionLayer = strike == null ? -1 : motion.attack.isHand() ? ARMS : TAIL;
        for (int layer = BODY; layer <= TAIL; layer++) {
            motion.layers[layer].update(gait, strike, fullBody || layer == actionLayer, motion.actionSequence, now);
        }

        if (!fullBody) {
            float playbackRate = switch (base) {
                case "sneak_2" -> 0.45f;
                case "walk_ctrl" -> 1.20f;
                default -> 1f;
            };
            float gaitSeconds = Math.max(0, now - motion.started) / 20f;
            gait.sample(gaitSeconds * playbackRate, basePose);
        }
        if (strike != null) strike.sample(attackTime, attackPose);
        if (motion.attack == BoughAction.THRUST) {
            tailAim.apply(p, delta, attackTime, fullBody ? attackPose : basePose, attackPose);
        }
        for (int i = 0; i < bones.length; i++) {
            int offset = i * BoughClips.STRIDE;
            Transition layer = motion.layers[boneLayers[i]];
            if (layer.changed) {
                // Snapshot the displayed result, including any interrupted transition.
                System.arraycopy(motion.pose, offset, motion.previous, offset, BoughClips.STRIDE);
            }
            float[] target = layer.playingAction ? attackPose : basePose;
            blendBone(motion.previous, target, motion.pose, offset, layer.blend);
            if (bones[i] != null) applyPose(bones[i], motion.pose, offset);
        }
        if (vanillaBow) {
            GeoBone shoulders = model.getCachedGeoBone("BipedArms");
            if (shoulders != null) {
                var parentInverse = FormRenderUtils.computeModelMatrixStack(shoulders).peek().getPositionMatrix().invert(new Matrix4f());
                followVanillaArm(model, renderer, Arm.RIGHT, parentInverse);
                followVanillaArm(model, renderer, Arm.LEFT, parentInverse);
            }
        }
    }

    public static boolean isStandingBow(LivingEntity entity) {
        if (!(entity instanceof PlayerEntity player) || !player.isUsingItem() || player.getActiveItem().getUseAction() != UseAction.BOW
                || !player.isOnGround() || player.hasVehicle() || player.isSwimming() || player.isSleeping() || player.getAbilities().flying) return false;
        var form = FormUtils.getPlayerForm(player);
        return form != null && BoughStance.UPRIGHT.equals(form.getFormID());
    }

    public static void alignBowShoulders(MatrixStack matrices) {
        // The upright rig's shoulders sit half a pixel lower and 8.5 pixels ahead of the player model.
        matrices.translate(0, 0.5 / 16, -8.5 / 16);
    }

    private static void followVanillaArm(FormModel model, PlayerEntityRenderer renderer, Arm side, Matrix4f parentInverse) {
        boolean right = side == Arm.RIGHT;
        GeoBone arm = model.getCachedGeoBone(right ? "BipedRightArm" : "BipedLeftArm");
        if (arm == null) return;
        // Use the very same player-model transform that vanilla passes to its held-item renderer.
        MatrixStack stack = new MatrixStack();
        alignBowShoulders(stack);
        renderer.getModel().setArmAngle(side, stack);
        Matrix4f nativeArm = stack.peek().getPositionMatrix();
        Vector3f pivot = parentInverse.transformPosition(new Vector3f(nativeArm.m30() * 16f,
                24f - nativeArm.m31() * 16f, -nativeArm.m32() * 16f));
        GeoBone parent = arm.getParent();
        arm.updatePosition(arm.getPivotX() - parent.getPivotX() - pivot.x,
                pivot.y - arm.getPivotY() + parent.getPivotY(), pivot.z - arm.getPivotZ() + parent.getPivotZ());
        // Conjugate the vanilla rotation into GeckoLib's Y-up, Z-forward frame, then undo the shoulder parent.
        Matrix4f local = new Matrix4f(parentInverse).scale(1, -1, -1).mul(nativeArm).scale(1, -1, -1);
        float horizontal = (float)Math.hypot(local.m00(), local.m01());
        boolean vertical = horizontal < 1.0e-6f;
        arm.updateRotation((float)(vertical ? Math.atan2(-local.m21(), local.m11()) : Math.atan2(local.m12(), local.m22())),
                (float)Math.atan2(-local.m02(), horizontal), vertical ? 0f : (float)Math.atan2(local.m01(), local.m00()));
        GeoBone elbow = model.getCachedGeoBone(right ? "Arm_Left_Act" : "Arm_Right_Act");
        GeoBone forearm = model.getCachedGeoBone(right ? "Arm_Left" : "Arm_Right");
        if (elbow != null) elbow.updateRotation(0, 0, 0);
        if (forearm != null) forearm.updateRotation(0, 0, 0);
        GeoBone trim = model.getCachedGeoBone(right ? "Leg_Hand_Right_main" : "Leg_Hand_Left_main");
        if (trim != null) {
            var bind = trim.getInitialSnapshot();
            trim.updateRotation(bind.getRotX(), bind.getRotY(), bind.getRotZ());
        }
    }

    private static float smooth(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return t * t * (3f - 2f * t);
    }

    private static void blendBone(float[] from, float[] target, float[] out, int offset, float weight) {
        if (weight >= 1f) {
            System.arraycopy(target, offset, out, offset, BoughClips.STRIDE);
            return;
        }
        for (int channel = 0; channel < BoughClips.STRIDE; channel++) {
            int i = offset + channel;
            float difference = target[i] - from[i];
            out[i] = from[i] + weight * (channel < 3 ? MathHelper.wrapDegrees(difference) : difference);
        }
    }

    private static void applyPose(GeoBone bone, float[] values, int offset) {
        var bind = bone.getInitialSnapshot();
        bone.updateRotation(bind.getRotX() - values[offset] * MathHelper.RADIANS_PER_DEGREE,
                bind.getRotY() - values[offset + 1] * MathHelper.RADIANS_PER_DEGREE,
                bind.getRotZ() + values[offset + 2] * MathHelper.RADIANS_PER_DEGREE);
        bone.updatePosition(values[offset + 3], values[offset + 4], values[offset + 5]);
        bone.updateScale(values[offset + 6], values[offset + 7], values[offset + 8]);
    }

    @Override
    public GeoBone processAnimationFirstPerson(GeoBone bone, FormRenderer form, FormModel model,
                                                PlayerEntityRenderer renderer, PlayerEntity player, ModelPart arm, ModelPart sleeve) {
        if (BoughStance.isFeral(player)) return null;
        float delta = MinecraftClient.getInstance().getTickDelta();
        processAnimation(form, model, renderer, player, player.limbAnimator.getPos(delta),
                player.limbAnimator.getSpeed(delta), delta, player.age + delta, 0, 0);
        boolean right = arm == renderer.getModel().rightArm;
        GeoBone hand = model.getCachedGeoBone(right ? "BipedRightArm" : "BipedLeftArm");
        if (hand == null) return null;
        savedArmRotation.set(hand.getRotX(), hand.getRotY(), hand.getRotZ());
        savedArmPosition.set(hand.getPosX(), hand.getPosY(), hand.getPosZ());
        // SSC renders the first-person arm without its parents. Retain the BB shoulder's
        // orientation and move that subtree to the corresponding vanilla shoulder pivot.
        Quaternionf rotation = FormRenderUtils.computeModelMatrixStack(hand).peek().getPositionMatrix()
                .getUnnormalizedRotation(new Quaternionf()).normalize();
        Vector3f angles = rotation.getEulerAnglesZYX(new Vector3f());
        hand.updateRotation(angles.x, angles.y, angles.z);
        hand.updatePosition(hand.getPivotX() - (right ? -5 : 5), 22 - hand.getPivotY(), -hand.getPivotZ());
        return hand;
    }

    @Override
    public GeoBone afterRenderFirstPerson(GeoBone bone, FormRenderer form, FormModel model,
                                          PlayerEntityRenderer renderer, PlayerEntity player, ModelPart arm, ModelPart sleeve) {
        if (bone != null) {
            bone.updateRotation(savedArmRotation.x, savedArmRotation.y, savedArmRotation.z);
            bone.updatePosition(savedArmPosition.x, savedArmPosition.y, savedArmPosition.z);
        }
        return bone;
    }
}
