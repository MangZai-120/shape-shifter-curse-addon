package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Seconds and GUI units on a 320-high stage. A resize only changes the stage's scale. */
final class FigurineReveal {
    static final float ARRIVAL = .64f;
    static final float BURST = ARRIVAL + 1.16f;
    static final float DISPLAY = BURST + .5f;
    static final float SHOW_SECONDS = 5;
    static final float EXIT = DISPLAY + SHOW_SECONDS;
    static final float END = EXIT + .24f;
    private static final Matrix4f FLIP_Y = new Matrix4f().scaling(1, -1, 1);

    private FigurineReveal() {}

    record HandPose(float side, float x, float y, float size, Quaternionf rotation) {
        static HandPose fallback(float side) {
            return new HandPose(side, 106 * side, 102, 78, new Quaternionf().rotationXYZ(-.1f, -.62f * side, -.15f * side));
        }
    }

    static float stageScale(float width, float height) {
        return Math.min(width / 354f, height / 320f);
    }

    static float progress(float time, float from, float to) {
        return Math.max(0, Math.min(1, (time - from) / (to - from)));
    }

    static float smooth(float time, float from, float to) {
        float p = progress(time, from, to);
        return p * p * (3 - 2 * p);
    }

    static float shakes(float time) {
        float p = progress(time, ARRIVAL, BURST);
        return 1.8f * p + 4.2f * p * p;
    }

    static float boxX(float time, HandPose origin) {
        float p = smooth(time, 0, ARRIVAL);
        return origin.x * (1 - p) * (1 - .55f * p) + shake(time) * 5;
    }

    static float boxY(float time, HandPose origin) {
        float p = smooth(time, 0, ARRIVAL);
        return origin.y * (1 - p) - 21 * (float)Math.sin(Math.PI * p)
                + 2.2f * (float)Math.sin((time - ARRIVAL) * 5) - 4 * Math.abs(shake(time));
    }

    private static float shake(float time) {
        float power = smooth(time, ARRIVAL, BURST);
        return (float)Math.sin(shakes(time) * 2 * Math.PI) * power;
    }

    static void box(MatrixStack matrices, float time, HandPose origin, boolean lid) {
        float side = origin.side;
        float t = Math.min(time, BURST);
        float travel = 1 - smooth(t, 0, ARRIVAL);
        float charge = progress(t, ARRIVAL, BURST);
        float swing = shake(t);
        float flight = Math.max(0, time - BURST);
        float shrink = 1 - smooth(flight, .09f, .58f);
        float size = (93 + (origin.size - 93) * travel + 12 * charge * charge) * shrink;
        // The lid tumbles up and away while the hollow shell kicks down to the opposite side.
        float x = boxX(t, origin) + side * flight * (lid ? -286 : 215);
        float y = boxY(t, origin) + flight * ((lid ? -490 : 112) + 440 * flight);
        matrices.translate(x, y, 182 - 145 * flight);
        matrices.multiplyPositionMatrix(FLIP_Y);
        matrices.scale(size, size, size);
        float roll = 12 * side * (float)Math.sin(travel * Math.PI) - 13 * swing;
        var rotation = RotationAxis.POSITIVE_Z.rotationDegrees(roll)
                .mul(RotationAxis.POSITIVE_X.rotationDegrees(16 + 6 * swing))
                .mul(RotationAxis.POSITIVE_Y.rotationDegrees(side * 17 + 11 * swing));
        matrices.multiply(rotation.slerp(origin.rotation, travel));
        float pivot = lid ? 5.25f / 16 : -1.5f / 16;
        float lift = lid ? .035f * Math.abs(swing) + .045f * smooth(t, BURST - .14f, BURST) : 0;
        matrices.translate(0, pivot + lift, 0);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (lid ? 430 : -310) * flight));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((lid ? -360 : 185) * flight));
        matrices.translate(-.5, -.5 - pivot, -.5);
    }

    static void figurine(MatrixStack matrices, float time) {
        float rise = progress(time, BURST + .035f, DISPLAY);
        float phase = progress(time, DISPLAY, EXIT);
        float turn = smooth(phase, .08f, .93f);
        float leave = smooth(time, EXIT, END);
        float settle = 1 - rise;
        float lift = 1 + settle * settle * (2.1f - 3.1f * settle);
        float scale = 154 * lift * (1 - leave);
        float bob = 3 * (float)Math.sin(phase * 4 * Math.PI);
        matrices.translate(0, 34 * (1 - lift) - bob + leave * 26, 268);
        matrices.multiplyPositionMatrix(FLIP_Y);
        matrices.scale(scale, scale, scale);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(14 + 10 * settle));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(26 - 92 * settle * settle + 360 * turn));
        matrices.translate(-.5, -.385, -.5);
    }
}
