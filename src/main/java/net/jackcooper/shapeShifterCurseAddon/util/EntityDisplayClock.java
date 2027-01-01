package net.jackcooper.shapeShifterCurseAddon.util;

/** Pure display arithmetic; entities retain their authoritative server counters and transitions. */
public final class EntityDisplayClock {
    public static final long UNSET = Long.MIN_VALUE;
    private EntityDisplayClock() {}

    public static int elapsed(long now, long start) {
        if (start == UNSET || now <= start) return 0;
        long delta = now - start;
        return delta < 0 || delta > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) delta;
    }

    public static int remaining(long now, long end) {
        if (end == UNSET || now >= end) return 0;
        long delta = end - now;
        return delta < 0 || delta > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) delta;
    }
}
