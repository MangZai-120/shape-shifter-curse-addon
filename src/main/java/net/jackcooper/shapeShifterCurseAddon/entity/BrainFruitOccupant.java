package net.jackcooper.shapeShifterCurseAddon.entity;

import net.minecraft.util.math.MathHelper;

/** Timings use the model's 2.4 s outer open, 2.48 s inner open, 1.4 s inner close and 3.2 s outer close. */
public enum BrainFruitOccupant {
    NONE, WAITING_TO_ENTER, ENTER_STANDING, ENTER_PRONE, RESTING, BIRTH_STANDING, BIRTH_PRONE, PROJECTING;

    public static final int SPROUT = 30;
    public static final int OUTER_OPEN = 48;
    public static final int OPEN = 98;
    public static final int LOWER = 24;
    public static final int INNER_CLOSE = 28;
    public static final int CLOSE = INNER_CLOSE + 64;
    // The tucked pose and resting size coincide just before the golden tips meet.
    private static final int TUCK = 11;
    public static final int UNFOLD = 28;
    // The golden petals spread between 0.40 and 0.95 s of open_2; its remaining keys settle the tips.
    private static final int GROWTH_BURST = OUTER_OPEN + 8;
    public static final int FULL_SIZE = OUTER_OPEN + 19;
    public static final int BIRTH = FULL_SIZE + UNFOLD;
    public static final float REST_SCALE = .44f;
    private static final BrainFruitOccupant[] VALUES = values();

    static BrainFruitOccupant fromId(int id) { return id >= 0 && id < VALUES.length ? VALUES[id] : NONE; }
    public boolean entering() { return this == ENTER_STANDING || this == ENTER_PRONE; }
    public boolean birthing() { return this == BIRTH_STANDING || this == BIRTH_PRONE; }
    public boolean locked() { return entering() || birthing(); }

    public float scale(float ticks) {
        if (entering()) {
            return MathHelper.lerp(ease((ticks - LOWER) / TUCK), 1, REST_SCALE);
        }
        if (birthing()) {
            if (ticks < GROWTH_BURST) return MathHelper.lerp(ease(ticks / GROWTH_BURST), REST_SCALE, .49f);
            return MathHelper.lerp(ease((ticks - GROWTH_BURST) / (FULL_SIZE - GROWTH_BURST)), .49f, 1);
        }
        return this == RESTING || this == PROJECTING ? REST_SCALE : 1;
    }

    public String clip(float ticks) {
        if (birthing() && ticks >= FULL_SIZE) return this == BIRTH_PRONE ? "fruit_return_prone" : "fruit_stand_up";
        if (entering()) {
            if (ticks < LOWER) return this == ENTER_STANDING ? "fruit_lie_down" : "fruit_lower_prone";
            if (ticks < LOWER + TUCK) return "fruit_fold";
        }
        return "fruit_curl";
    }

    public float clipTicks(float ticks) {
        if (birthing() && ticks >= FULL_SIZE) return ticks - FULL_SIZE;
        if (entering() && ticks >= LOWER + TUCK) return ticks - LOWER - TUCK;
        if (entering() && ticks >= LOWER) return ticks - LOWER;
        return ticks;
    }

    public static float unfoldProgress(float ticks) { return ease((ticks - FULL_SIZE) / UNFOLD); }

    private static float ease(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return t*t*(3 - 2*t);
    }
}
