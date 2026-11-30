package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.Arrays;
import java.util.List;

/** Articulates a short jump on top of the stride the tree was already taking. */
final class BoughJumpPose {
    private final int body, chest;
    private final int[] thighs, shins, feet, shoulders, forearms, wrists;
    private final int[] tail = new int[6];

    BoughJumpPose(String[] names) {
        List<String> bones = Arrays.asList(names);
        body = offset(bones, "BipedBody");
        chest = offset(bones, "UpBody");
        thighs = pair(bones, "BipedLeftLeg", "BipedRightLeg");
        shins = pair(bones, "Leg_Left", "Leg_Right");
        feet = pair(bones, "Leg_Foot_Left", "Leg_Foot_Right");
        shoulders = pair(bones, "BipedLeftArm", "BipedRightArm");
        // The source model puts Arm_Right under BipedLeftArm and Arm_Left under BipedRightArm.
        forearms = pair(bones, "Arm_Right", "Arm_Left");
        wrists = pair(bones, "Leg_Hand_Left_main", "Leg_Hand_Right_main");
        for (int i = 0; i < tail.length; i++) tail[i] = offset(bones, "tail_" + (i + 1));
    }

    private static int offset(List<String> bones, String name) {
        return bones.indexOf(name) * BoughClips.STRIDE;
    }

    private static int[] pair(List<String> bones, String left, String right) {
        return new int[] {offset(bones, left), offset(bones, right)};
    }

    private static void pitch(float[] pose, int offset, float degrees) {
        if (offset >= 0) pose[offset] += degrees;
    }

    private static void pitch(float[] pose, int[] pair, float degrees) {
        for (int offset : pair) pitch(pose, offset, degrees);
    }

    // The tail and its strike trail share the two moving ancestors Root -> BipedBody -> UpBody.
    void applyBody(float[] pose, float travel, float tuck, boolean feral) {
        pitch(pose, body, (feral ? -6f : -5f) * travel - (feral ? 3f : 1f) * tuck);
        pitch(pose, chest, (feral ? 2f : 1.5f) * travel + (feral ? 2f : 0.5f) * tuck);
    }

    void apply(float[] pose, float travel, float tuck, boolean feral) {
        applyBody(pose, travel, tuck, feral);
        // Fold the knees as the launch slows, then open the ankles and reach on the way down.
        pitch(pose, thighs, (feral ? -13f : -17f) * tuck - 4f * travel);
        pitch(pose, shins, (feral ? 23f : 34f) * tuck + 3f * travel);
        pitch(pose, feet, -8f * tuck + 3f * travel);
        pitch(pose, shoulders, (feral ? -13f : -7f) * tuck - 4f * travel);
        pitch(pose, forearms, (feral ? 17f : 10f) * tuck + 3f * travel);
        pitch(pose, wrists, -6f * tuck);
    }

    void dragTail(float[] pose, BoughJumpTail drag, float delta) {
        for (int i = 0; i < tail.length; i++) {
            pitch(pose, tail[i], drag.bend(i, delta) * (1f - .07f * i));
        }
    }
}
