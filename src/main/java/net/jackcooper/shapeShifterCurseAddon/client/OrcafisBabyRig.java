package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

/** 模型的骨骼绑定和当前渲染姿态。按需计算挂点，盔甲、背乘、水枪共用同一条父链。 */
final class OrcafisBabyRig {
    private final Map<String, Joint> joints = new HashMap<>();
    private final GeoBone[] animated;
    private final boolean[] jawBones;
    private final float[] open, overlay;
    private final Joint neck, head;
    private final Quaternionf parent = new Quaternionf(), local = new Quaternionf(), turn = new Quaternionf();
    private final Vector3f angles = new Vector3f();
    private final Matrix3f rotation = new Matrix3f();
    private OrcafisBabyMotion displayed;
    private int revision, pass;

    OrcafisBabyRig(BakedGeoModel model, BoughClips.Library library) {
        for (GeoBone bone : model.topLevelBones()) add(bone, null);
        neck = joints.get("allhead");
        head = joints.get("Head");
        String[] names = library.bones();
        animated = new GeoBone[names.length];
        jawBones = new boolean[names.length];
        for (int i = 0; i < names.length; i++) {
            Joint joint = joints.get(names[i]);
            if (joint != null) animated[i] = joint.bone;
            jawBones[i] = names[i].equals("mouth") || names[i].startsWith("tongue");
        }
        open = new float[names.length * BoughClips.STRIDE];
        overlay = new float[open.length];
        var jaw = library.clips().get("idle_mouth_open");
        if (jaw == null) throw new IllegalArgumentException("Missing idle_mouth_open in " + OrcafisBabyAnimation.RESOURCE);
        jaw.sample(0, open);
    }

    private void add(GeoBone bone, Joint parent) {
        bone.saveInitialSnapshot();
        Joint joint = new Joint(bone, parent);
        joints.put(bone.getName(), joint);
        for (GeoBone child : bone.getChildBones()) add(child, joint);
    }

    void apply(OrcafisBabyMotion motion, boolean bodyPass) {
        if (!bodyPass && displayed == motion && motion.revision == revision) return;
        displayed = motion;
        revision = motion.revision;
        pass++;
        for (int i = 0; i < animated.length; i++) {
            GeoBone bone = animated[i];
            if (bone == null) continue;
            int at = i * BoughClips.STRIDE;
            if (motion.jaw > 0 && jawBones[i]) {
                BoughAnimation.blendBone(motion.pose, open, overlay, at, motion.jaw);
                BoughAnimation.applyPose(bone, overlay, at);
            } else {
                BoughAnimation.applyPose(bone, motion.pose, at);
            }
        }
        if (neck != null) {
            var bind = neck.bone.getInitialSnapshot();
            neck.bone.updateRotation(bind.getRotX(), bind.getRotY(), bind.getRotZ());
        }
        float low = motion.crouch * motion.crouch * (3 - 2 * motion.crouch);
        if (low > 0 && !motion.hasLowClip()) lowerHead(low);
        if (motion.finReach != 0) {
            String side = motion.finReach > 0 ? "right" : "left";
            aim(joints.get(side + "_arm_back"), -30 * motion.finReach, 0);
            GeoBone pad = joints.get(side + "_arm_front").bone;
            pad.setRotZ(pad.getRotZ() + motion.finReach * (22 - 9 * motion.stroke) * MathHelper.RADIANS_PER_DEGREE);
        }
        // 先让长颈带动头部，再用头骨跟上视线。旋转轴取模型空间，避免仰头时偏航变成侧翻。
        float strike = motion.stroke * (1 - .62f * low);
        float press = motion.placement * (1 - .70f * low);
        float turnToBlock = motion.placementYaw * motion.placement;
        aim(neck, motion.yaw * .4f + strike * 4 + turnToBlock * .4f,
                motion.pitch * .28f * (1 - low) + strike * 7 + press * (10 + motion.placementPitch * .12f));
        float pitch = motion.pitch * .72f;
        aim(head, motion.yaw * .6f - strike * 7 + turnToBlock * .6f,
                MathHelper.lerp(low, pitch, Math.max(-18, pitch)) + strike * 23 + press * (3 + motion.placementPitch * .38f));
    }

    private void lowerHead(float weight) {
        Joint chest = joints.get("body");
        if (chest == null || head == null) return;
        // 只收胸和颈，前鳍、腹部以及背上的坐点仍跟随原步态。胸口倾角扣除上身已有的俯仰。
        float torso = (joints.get("allbody").bone.getRotX() + joints.get("upbody").bone.getRotX())
                * MathHelper.DEGREES_PER_RADIAN;
        // 直立时长颈回弯，直接拉直会先把头顶高。让胸口先下探，吻部略作反向补偿。
        float upright = MathHelper.clamp((-head.bone.getRotX() * MathHelper.DEGREES_PER_RADIAN - 20) / 60, 0, 1);
        float lead = upright * (1 - weight) * (110 - 60 * weight);
        bend(chest, weight, 15 - torso - lead);
        bend(joints.get("neck_1_front"), weight, 1);
        bend(joints.get("neck_2_front"), weight, 3);
        bend(joints.get("neck_3_front"), weight, 6);
        bend(joints.get("neck_4_front"), weight, 4);
        bend(joints.get("neck_5_back"), weight, -22);
        bend(joints.get("neck_6_back"), weight, -3);
        bend(head, weight, -3 + lead * .55f);
    }

    private static void bend(Joint joint, float weight, float degrees) {
        if (joint == null) return;
        GeoBone bone = joint.bone;
        bone.updateRotation(MathHelper.lerp(weight, bone.getRotX(), degrees * MathHelper.RADIANS_PER_DEGREE),
                bone.getRotY(), bone.getRotZ());
    }

    private void aim(Joint joint, float yaw, float pitch) {
        if (joint == null || joint.parent == null || yaw == 0 && pitch == 0) return;
        GeoBone bone = joint.bone;
        joint.parent.frame(pass).getUnnormalizedRotation(parent).normalize();
        turn.rotationY(-yaw * MathHelper.RADIANS_PER_DEGREE).rotateX(pitch * MathHelper.RADIANS_PER_DEGREE);
        parent.conjugate(local).mul(turn).mul(parent).rotateZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
        BoughAnimation.readJointAngles(local, rotation, angles);
        bone.updateRotation(angles.x, angles.y, angles.z);
    }

    Matrix4f attachment(String name) {
        Joint joint = joints.get(name);
        return joint == null ? null : joint.frame(pass);
    }

    // 与 SSC FormRenderUtils.computeModelMatrixStack 保持同一坐标系，一次姿态最多计算各关节一次。
    private static final class Joint {
        final GeoBone bone;
        final Joint parent;
        final Matrix4f transform = new Matrix4f();
        int updated = -1;

        Joint(GeoBone bone, Joint parent) {
            this.bone = bone;
            this.parent = parent;
        }

        Matrix4f frame(int pass) {
            if (updated == pass) return transform;
            updated = pass;
            if (parent == null) transform.identity();
            else transform.set(parent.frame(pass))
                    .translate(-parent.bone.getPivotX(), -parent.bone.getPivotY(), -parent.bone.getPivotZ());
            return transform.translate(bone.getPivotX() - bone.getPosX(), bone.getPivotY() + bone.getPosY(),
                            bone.getPivotZ() + bone.getPosZ())
                    .rotateZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX())
                    .scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
        }
    }
}
