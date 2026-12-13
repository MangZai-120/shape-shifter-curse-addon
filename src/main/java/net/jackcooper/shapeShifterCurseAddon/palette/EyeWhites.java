package net.jackcooper.shapeShifterCurseAddon.palette;

/** ARGB, in the wearer's left/right order. Alpha zero keeps the original pixels. */
public record EyeWhites(int left, int right) {
    public static final EyeWhites ORIGINAL = new EyeWhites(0x00ffffff, 0x00ffffff);

    public boolean enabled() {
        return (left | right) >>> 24 != 0;
    }
}
