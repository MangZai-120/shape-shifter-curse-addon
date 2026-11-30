package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.Arrays;
import net.minecraft.util.math.MathHelper;

/** Stores the bend at the tail root so that each successive joint can follow it a little later. */
final class BoughJumpTail {
    private final float[] history = new float[8];
    private int cursor, movingTicks;
    private float speed, lastTarget;

    void sample(double dy, boolean jumping, int ticks) {
        float target = jumping ? MathHelper.clamp((float)dy / .32f, -1f, 1f) * (dy > 0 ? 5f : 12f) : 0f;
        if (target == 0f && movingTicks == 0) return;
        for (int i = 1; i <= ticks; i++) {
            float drive = MathHelper.lerp((float)i / ticks, lastTarget, target);
            float bend = history[cursor];
            speed = .52f * speed + .40f * (drive - bend);
            float next = bend + speed;
            // Settle back into the stride without swinging the blade through the ground.
            if (drive == 0f && (next * bend <= 0f || Math.abs(next) + Math.abs(speed) < .02f)) {
                next = speed = 0f;
            }
            cursor = (cursor + 1) & 7;
            history[cursor] = next;
            movingTicks = next != 0f ? history.length : Math.max(0, movingTicks - 1);
        }
        lastTarget = target;
    }

    boolean moving() {
        return movingTicks != 0;
    }

    float bend(int joint, float delta) {
        float behind = (1f - delta) + joint * .65f;
        int whole = (int)behind;
        return MathHelper.lerp(behind - whole, history[(cursor - whole) & 7], history[(cursor - whole - 1) & 7]);
    }

    void reset() {
        if (movingTicks == 0) return;
        Arrays.fill(history, 0f);
        movingTicks = 0;
        lastTarget = speed = 0f;
    }
}
