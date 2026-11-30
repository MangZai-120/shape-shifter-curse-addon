package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

/** The stride clock and short-jump envelope of one visible player. */
final class BoughJumpMotion {
    private final BoughJumpTail tail = new BoughJumpTail();
    private int tick = Integer.MIN_VALUE;
    private int sampleTicks = 1;
    private boolean airborne, feral, longFall, longRise, descending;
    private String stride;
    private double launchY, highestY, lastY;
    private float vertical, lastVertical, weight, lastWeight, delay, lastDelay;
    private float clearance, lastClearance;

    String select(PlayerEntity player, String ground, boolean low) {
        if (tick != player.age) {
            int elapsed = player.age - tick;
            double y = player.getY(), dy = y - player.prevY;
            boolean tracked = elapsed >= 1 && elapsed <= 20 && Math.abs(y - lastY) <= 5.0 * elapsed + 1;
            if (!tracked) leave();
            lastWeight = weight;
            lastVertical = vertical;
            lastDelay = delay;
            lastClearance = clearance;
            // Remote onGround arrives with the destination, before the rendered body gets there.
            boolean settling = airborne && player.isOnGround() && !player.isMainPlayer() && dy < -.025;
            boolean air = !player.isOnGround() || settling;
            if (air) {
                // On a held-jump key the observer may see the next ascent before its
                // interpolated body has settled on the floor, or miss a ground packet altogether.
                boolean rebound = descending && dy > .04 && highestY - player.prevY > .35;
                if (!airborne || rebound) {
                    launchY = !airborne && tracked ? lastY : player.prevY;
                    highestY = launchY;
                    longFall = !tracked && dy < -.55;
                    longRise = false;
                    descending = false;
                }
                highestY = Math.max(highestY, y);
                if (dy < -.025) descending = true;
                // A boosted jump returning to its own platform is still a jump. The deep fall
                // pose belongs to prolonged descent, or to dropping below the takeoff ledge.
                double drop = highestY - y;
                if (drop > 2 && (launchY - y > .8 || drop > 4.5)) longFall = true;
                if (y - launchY > 4.5 && dy > .22) longRise = true;
                if (longRise && dy < -.08) longFall = true;
                float measured = MathHelper.clamp((float)dy / .38f, -1f, 1f);
                // Network easing at the floor must not tuck the legs a second time.
                vertical = settling ? Math.min(vertical, measured) : measured;
                if (!airborne && lastWeight == 0) lastVertical = vertical;
                // A remote body's vertical speed also passes through zero at the *bottom*
                // of successive hops. Only fold the knees after clearing the takeoff surface.
                double height = (y - launchY) / .75;
                double remaining = 1 - drop / Math.max(.6, .8 * (highestY - launchY));
                float h = MathHelper.clamp((float)Math.min(height, remaining), 0f, 1f);
                clearance = h * h * (3f - 2f * h);
            } else {
                longFall = longRise = descending = false;
                clearance = 0f;
            }
            boolean shortJump = air && !longFall && !longRise && !(settling && dy > -.12);
            sampleTicks = tracked ? elapsed : 1;
            tail.sample(dy, air && !longFall && !longRise, sampleTicks);
            weight = shortJump ? Math.min(1f, weight + sampleTicks / 3f) : Math.max(0f, weight - sampleTicks / 4f);
            // Ease the current step towards a suspended stride, and resume it on touchdown.
            delay += .65f * sampleTicks * (weight + lastWeight) * .5f;
            airborne = air;
            lastY = y;
            tick = player.age;
        }
        if (!airborne || stride == null || low != feral) stride = ground;
        feral = low;
        return longFall ? "jump_fall" : longRise ? "jump_up" : stride;
    }

    void leave() {
        tail.reset();
        airborne = longFall = longRise = descending = false;
        stride = null;
        lastWeight = weight = 0;
        lastVertical = vertical = 0;
        lastClearance = clearance = 0;
        lastDelay = delay;
        sampleTicks = 1;
        tick = Integer.MIN_VALUE;
    }

    boolean airborne() {
        return airborne;
    }

    float clock(float now) {
        return now - MathHelper.lerp(fraction(now), lastDelay, delay);
    }

    void overlay(BoughJumpPose joints, float[] pose, float now, boolean bodyOnly) {
        if (!bodyOnly && tail.moving()) joints.dragTail(pose, tail, MathHelper.clamp(now - tick, 0f, 1f));
        if (weight == 0 && lastWeight == 0 || longFall || longRise) return;
        float t = fraction(now);
        float v = MathHelper.lerp(t, lastVertical, vertical);
        float w = MathHelper.lerp(t, lastWeight, weight);
        float tuck = (1f - v * v) * w * MathHelper.lerp(t, lastClearance, clearance);
        if (bodyOnly) joints.applyBody(pose, v * w, tuck, feral);
        else joints.apply(pose, v * w, tuck, feral);
    }

    private float fraction(float now) {
        // At low FPS a sample spans several ticks. Spending that whole stride delay in
        // the last tick would briefly run the animation clock backwards.
        return MathHelper.clamp((now - tick + sampleTicks - 1f) / sampleTicks, 0f, 1f);
    }
}
