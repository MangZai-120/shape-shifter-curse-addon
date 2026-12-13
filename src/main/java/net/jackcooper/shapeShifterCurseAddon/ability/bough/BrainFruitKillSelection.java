package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import java.util.function.Supplier;

/** Only the vanilla kill command treats a negative player filter as covering brain fruits. */
public final class BrainFruitKillSelection {
    private static final ThreadLocal<Boolean> SELECTING = new ThreadLocal<>();

    private BrainFruitKillSelection() {}

    public static boolean active() {
        return SELECTING.get() == Boolean.TRUE;
    }

    public static <T> T select(Supplier<T> targets) {
        if (active()) return targets.get();
        SELECTING.set(true);
        try {
            return targets.get();
        } finally {
            SELECTING.remove();
        }
    }
}
