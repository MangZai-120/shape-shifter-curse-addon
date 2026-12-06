package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.util.math.MathHelper;

/** One player's locomotion clock, shared by the body and its tail trail. */
final class BoughGait {
    private static final float BRAKE_TICKS = 5f;
    String name;
    float changedAt;
    private float started, stopPhase;
    private String stoppedStride;

    void select(String next, float now, float clock, float clipAge) {
        if (!next.equals(name)) {
            String stride = switch (next) {
                case "sneak_idle" -> "sneak";
                case "sneak_2_idle" -> "sneak_2";
                default -> null;
            };
            float resumePhase = next.equals(stoppedStride) ? brakingPhase(clock) : 0f;
            stoppedStride = stride != null && stride.equals(name) ? stride : null;
            stopPhase = Math.max(0f, clock - started);
            started = clock - resumePhase;
            changedAt = now;
            name = next;
        }
        if (clipAge >= 0f) started = clock - clipAge;
    }

    BoughClips.Clip stoppedStride() {
        return stoppedStride == null ? null : BoughClips.INSTANCE.get(stoppedStride);
    }

    private float brakingPhase(float clock) {
        // Integrate a playback rate that falls from one to zero over five ticks.
        float t = MathHelper.clamp((clock - started) / BRAKE_TICKS, 0f, 1f);
        return stopPhase + BRAKE_TICKS * t * (1f - .5f * t);
    }

    void sample(float clock, float[] pose, int offset, int channels) {
        sample(clock, pose, offset, channels, 1f);
    }

    void sample(float clock, float[] pose, int offset, int channels, float rate) {
        var clip = BoughClips.INSTANCE.get(name);
        float seconds = Math.max(0f, clock - started) * rate / 20f;
        var stride = stoppedStride();
        if (stride != null) stride.sample(brakingPhase(clock) * rate / 20f, pose, offset, channels, false);
        clip.sample(name.equals("walk_ctrl") ? seconds * 1.2f : seconds, pose, offset, channels, stride != null);
    }
}
