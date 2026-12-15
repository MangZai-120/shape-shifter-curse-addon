package net.jackcooper.shapeShifterCurseAddon.client.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.jackcooper.shapeShifterCurseAddon.client.hud.HudScaleGeometry.Box;

/** Slot coordinates are relative to the anchor of the first large skill icon. */
public final class SkillHudLayout {
    public static final int MAIN_WIDTH = 33, MAIN_HEIGHT = 68, MAIN_STEP = 34;
    public static final int EXTRA_SIZE = 18, EXTRA_ICON_SIZE = 14, PADDING = 8;
    public static final int LOWER_X = 4, UPPER_X = 3, LOWER_Y = 63, UPPER_Y = -13;
    public enum Slot { PRIMARY, SECONDARY, LOWER, UPPER;
        public boolean extra() { return this == LOWER || this == UPPER; }
    }
    public record Entry<T>(T skill, Slot slot) {}
    public record Origin(int x, int y) {}

    public enum Panel {
        SINGLE(1, 0, "skill_cd_panel_1"),
        SINGLE_LOWER(1, 1, "skill_cd_panel_1_1"),
        SINGLE_BOTH(1, 2, "skill_cd_panel_1_2"),
        SMALL(0, 1, "skill_cd_panel_aux_1"),
        SMALL_PAIR(0, 2, "skill_cd_panel_aux_2"),
        PAIR(2, 0, "skill_cd_panel_2"),
        PAIR_LOWER(2, 1, "skill_cd_panel_3"),
        PAIR_BOTH(2, 2, "skill_cd_panel_4");

        public final int mainSlots, extras;
        public final String texture;
        public final Box bounds;
        /** Texture top relative to the original two-main-slot anchor. */
        public final int topFromAnchor;

        Panel(int mainSlots, int extras, String texture) {
            this.mainSlots = mainSlots;
            this.extras = extras;
            this.texture = texture;
            int top = mainSlots > 0 && extras == 2 ? -16 : 0;
            int height = mainSlots == 0 ? 24 + (extras - 1) * 20 : 12 + mainSlots * 28 + extras * 16;
            bounds = new Box(0, top, mainSlots > 0 ? MAIN_WIDTH : 22, height);
            int coreHeight = mainSlots == 0 ? height : 12 + mainSlots * 28;
            topFromAnchor = (MAIN_HEIGHT - coreHeight) / 2 + top;
        }

        public int extraX(Slot slot, boolean right) {
            if (!slot.extra()) throw new IllegalArgumentException("Expected an extra-skill slot");
            // The original four-slot artwork has its upper frame one pixel farther left.
            int x = this == PAIR_BOTH && slot == Slot.UPPER ? UPPER_X : LOWER_X;
            return right ? bounds.width() - x - EXTRA_SIZE : x;
        }

        public int extraY(Slot slot) {
            if (!slot.extra()) throw new IllegalArgumentException("Expected an extra-skill slot");
            if (mainSlots == 0) return slot == Slot.LOWER && extras == 2 ? 23 : 3;
            return slot == Slot.UPPER ? UPPER_Y : LOWER_Y - (2 - mainSlots) * 28;
        }
    }

    public static Panel panelFor(List<? extends Entry<?>> entries) {
        int small = extraCount(entries);
        return switch (entries.size() - small) {
            case 0 -> small == 0 ? Panel.PAIR : small == 1 ? Panel.SMALL : Panel.SMALL_PAIR;
            case 1 -> small == 0 ? Panel.SINGLE : small == 1 ? Panel.SINGLE_LOWER : Panel.SINGLE_BOTH;
            default -> pair(small);
        };
    }

    static Panel pair(int extras) {
        return extras <= 0 ? Panel.PAIR : extras == 1 ? Panel.PAIR_LOWER : Panel.PAIR_BOTH;
    }

    private SkillHudLayout() {}

    /** Keep the existing first primary/secondary pair; append extras below, then above. */
    public static <T> List<Entry<T>> select(List<T> skills, Predicate<T> primary) {
        return select(skills, primary, ignored -> true, List.of());
    }

    public static <T> List<Entry<T>> select(List<T> skills, Predicate<T> primary,
                                           Predicate<T> extraEligible, List<T> learnedExtras) {
        T first = skills.stream().filter(primary).findFirst().orElse(null);
        T second = skills.stream().filter(primary.negate()).findFirst().orElse(null);
        var result = new ArrayList<Entry<T>>(4);
        if (first != null) result.add(new Entry<>(first, Slot.PRIMARY));
        if (second != null) result.add(new Entry<>(second, Slot.SECONDARY));
        int extras = 0;
        var candidates = new ArrayList<T>();
        skills.stream().filter(extraEligible).forEach(candidates::add);
        candidates.addAll(learnedExtras);
        for (T skill : candidates) {
            if (skill.equals(first) || skill.equals(second)) continue;
            if (extras == 2) break;
            result.add(new Entry<>(skill, extras++ == 0 ? Slot.LOWER : Slot.UPPER));
        }
        return List.copyOf(result);
    }

    public static int extraCount(List<? extends Entry<?>> entries) {
        int extras = 0;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).slot().extra()) extras++;
        }
        return extras;
    }

    public static Box bounds(int extras, boolean right) {
        return pair(extras).bounds;
    }

    public static Box backgroundBounds(int extras, boolean right) {
        var extent = pair(extras).bounds;
        return new Box(right ? MAIN_WIDTH - 14 : 0, extent.y(), 14, extent.height());
    }

    public static int extraX(Slot slot, boolean right) {
        return Panel.PAIR_BOTH.extraX(slot, right);
    }

    public static int extraY(Slot slot) {
        return Panel.PAIR_BOTH.extraY(slot);
    }

    /** Growing above the pair must not change its scale pivot when a Perk is learned. */
    public static HudScaleGeometry.View scaledView(Box source, int percent, int width, int height, boolean right, int extras) {
        return scaledView(source, percent, width, height, right, pair(extras));
    }

    public static HudScaleGeometry.View scaledView(Box source, int percent, int width, int height, boolean right, Panel panel) {
        int x = right ? width - source.x() - source.width() : source.x();
        return scaledView(source, percent, width, height, right, panel, x, source.y() - panel.topFromAnchor);
    }

    static HudScaleGeometry.View scaledView(Box source, int percent, int width, int height, boolean right,
                                            Panel panel, int anchorX, int anchorY) {
        var fitted = HudScaleGeometry.place(source, percent, width, height, right);
        float scale = fitted.scale();
        int x = right ? width - anchorX - fitted.bounds().width() : anchorX;
        int y = anchorY + (int) Math.floor(panel.topFromAnchor * scale);
        x = Math.max(0, Math.min(Math.max(0, width - fitted.bounds().width()), x));
        y = Math.max(0, Math.min(Math.max(0, height - fitted.bounds().height()), y));
        return new HudScaleGeometry.View(source, new Box(x, y, fitted.bounds().width(), fitted.bounds().height()), scale);
    }

    /** Clamp the complete panel while preserving the old main-panel anchor and mirroring rule. */
    public static Origin place(int x, int y, boolean right, int width, int height, int extras) {
        return place(x, y, right, width, height, pair(extras));
    }

    public static Origin place(int x, int y, boolean right, int width, int height, Panel panel) {
        Box b = panel.bounds;
        x = Math.max(0, Math.min(Math.max(0, width - b.width()), x));
        if (right) x = Math.max(0, width - x - b.width());
        int left = Math.max(0, Math.min(Math.max(0, width - b.width()), x + b.x()));
        int top = Math.max(0, Math.min(Math.max(0, height - b.height()), y + panel.topFromAnchor));
        return new Origin(left - b.x(), top - b.y());
    }
}
