package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.util.Arrays;

/** Recent body yaw changes, in degrees per game tick. Each successive tail joint follows one tick later. */
final class BoughTailTurn {
    private static final int HISTORY = 8;
    private final float[] yawChanges = new float[HISTORY];
    private int lastTick = -1;
    private float lastYaw;

    void reset() {
        lastTick = -1;
    }

    void sample(PlayerEntity player) {
        int tick = player.age;
        if (lastTick == tick) return;
        if (lastTick < 0 || tick < lastTick || tick - lastTick >= HISTORY) {
            Arrays.fill(yawChanges, 0f);
            lastTick = tick - 1;
            lastYaw = player.prevBodyYaw;
        }
        // At low frame rates the last two entity headings are still available.
        // Fill earlier skipped ticks using the shortest arc from the last observed heading.
        if (tick - lastTick > 1) {
            float step = MathHelper.wrapDegrees(player.prevBodyYaw - lastYaw) / (tick - lastTick - 1);
            while (lastTick < tick - 1) record(step, player.isOnGround());
            lastYaw = player.prevBodyYaw;
        }
        record(MathHelper.wrapDegrees(player.bodyYaw - lastYaw), player.isOnGround());
        lastYaw = player.bodyYaw;
    }

    private void record(float step, boolean grounded) {
        float previous = yawChanges[lastTick & (HISTORY - 1)];
        // Normal walking turns match the familiar's curve. Sharp ground turns have
        // more room to bend before reaching the limit used to keep the chain from folding.
        float limit = grounded ? 18f : 9f;
        float turn = MathHelper.lerp(.50f, previous, MathHelper.clamp(step, -limit, limit));
        lastTick++;
        yawChanges[lastTick & (HISTORY - 1)] = Math.abs(turn) < .01f ? 0f : turn;
    }

    float jointDegrees(int joint, float delta) {
        int tick = lastTick - joint;
        float change = MathHelper.lerp(delta, yawChanges[(tick - 1) & (HISTORY - 1)], yawChanges[tick & (HISTORY - 1)]);
        return change * (.85f + .10f * joint);
    }
}
