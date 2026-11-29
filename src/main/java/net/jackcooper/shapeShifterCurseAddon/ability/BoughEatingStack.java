package net.jackcooper.shapeShifterCurseAddon.ability;

/** Transient use action for this particular stack while a Bough is eating it. */
public interface BoughEatingStack {
    int ssca$eatingTicks();
    void ssca$setEatingTicks(int ticks);
}
