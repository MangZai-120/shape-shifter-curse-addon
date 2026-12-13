package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughEffectInstanceAccessor;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;

/** While Bough stores a potion, ability effects of the same type run ahead of it. */
public final class BoughEffectLayers {
    public interface Origin {
        boolean ssca$isAbilityEffect();
        void ssca$setAbilityEffect(boolean ability);
        boolean ssca$usesBoughPriority();
        void ssca$setBoughPriority(boolean priority);
    }

    private BoughEffectLayers() {}

    public static StatusEffectInstance fromAbility(StatusEffectInstance effect) {
        // 树妖只储存负面药水，噬光也需要区分同名的形态增益和限时药水。
        if (effect.getEffectType().getCategory() != StatusEffectCategory.NEUTRAL)
            ((Origin)effect).ssca$setAbilityEffect(true);
        return effect;
    }

    public static boolean isAbility(StatusEffectInstance effect) {
        return effect != null && ((Origin)effect).ssca$isAbilityEffect();
    }

    public static StatusEffectInstance firstStored(StatusEffectInstance effect) {
        while (effect != null && (isAbility(effect) || effect.isDurationBelow(0))) effect = next(effect);
        return effect;
    }

    /** The head is an ability. Keep its other ability layers and replace the stored potion chain. */
    public static void replaceStored(StatusEffectInstance head, StatusEffectInstance replacement) {
        StatusEffectInstance tail = head;
        while (isAbility(next(tail))) tail = next(tail);
        link(tail, replacement);
        ((Origin)head).ssca$setBoughPriority(replacement != null);
    }

    /** Called in place of vanilla's upgrade only for a type Bough currently stores. */
    public static boolean upgrade(StatusEffectInstance head, StatusEffectInstance incoming) {
        boolean changed = reconcile(head, true);
        if (head == incoming) return changed;
        for (StatusEffectInstance node = incoming; node != null; node = next(node)) {
            if (!node.isDurationBelow(0)) changed |= upgradeLayer(head, node);
        }
        return changed;
    }

    private static boolean upgradeLayer(StatusEffectInstance head, StatusEffectInstance incoming) {
        if (!isAbility(head)) {
            if (!isAbility(incoming)) return head.upgrade(incoming);
            StatusEffectInstance stored = copyWithHidden(head);
            access(head).ssca$copyFrom(incoming);
            link(head, stored);
            ((Origin)head).ssca$setBoughPriority(true);
            return true;
        }

        StatusEffectInstance lastAbility = head;
        while (isAbility(next(lastAbility))) lastAbility = next(lastAbility);
        StatusEffectInstance stored = firstStored(next(lastAbility));
        if (!isAbility(incoming)) {
            if (stored == null) stored = new StatusEffectInstance(incoming);
            else stored.upgrade(incoming);
            link(lastAbility, stored);
            ((Origin)head).ssca$setBoughPriority(true);
            return false;
        }
        if (stored == null) {
            link(lastAbility, null);
            return head.upgrade(incoming);
        }
        // Vanilla may insert a lower-amplifier ability at any depth of the ability chain.
        link(lastAbility, null);
        boolean upgraded = head.upgrade(incoming);
        replaceStored(head, stored);
        return upgraded;
    }

    /** Change a live chain's ordering when switching form or reloading immunity powers. */
    public static boolean reconcile(StatusEffectInstance head, boolean boughPriority) {
        Origin origin = (Origin)head;
        if (next(head) == null) {
            origin.ssca$setBoughPriority(false);
            return false;
        }
        if (!boughPriority) {
            if (!origin.ssca$usesBoughPriority()) return false;
            origin.ssca$setBoughPriority(false);
            StatusEffectInstance stored = firstStored(head);
            if (!isAbility(head) || stored == null) return false;
            replaceStored(head, null);
            boolean changed = false;
            while (stored != null) {
                if (!stored.isDurationBelow(0)) changed |= head.upgrade(stored);
                stored = next(stored);
            }
            return changed;
        }
        if (origin.ssca$usesBoughPriority()) return false;

        // A player can enter Bough with a vanilla hidden chain from their previous form.
        boolean sawStored = false;
        boolean sawAbility = false;
        boolean needsReorder = false;
        for (StatusEffectInstance node = head; node != null; node = next(node)) {
            if (isAbility(node)) {
                sawAbility = true;
                if (sawStored) needsReorder = true;
            } else {
                sawStored = true;
            }
        }
        if (!sawStored || !sawAbility) return false;
        origin.ssca$setBoughPriority(true);
        if (!needsReorder) return false;

        StatusEffectInstance abilities = null, lastAbility = null;
        StatusEffectInstance stored = null, lastStored = null;
        StatusEffectInstance node = copyWithHidden(head);
        while (node != null) {
            StatusEffectInstance following = next(node);
            link(node, null);
            if (!node.isDurationBelow(0)) {
                if (isAbility(node)) {
                    if (lastAbility == null) abilities = node;
                    else link(lastAbility, node);
                    lastAbility = node;
                } else {
                    if (lastStored == null) stored = node;
                    else link(lastStored, node);
                    lastStored = node;
                }
            }
            node = following;
        }
        if (abilities == null) {
            origin.ssca$setBoughPriority(false);
            if (stored != null) {
                access(head).ssca$copyFrom(stored);
                link(head, next(stored));
            }
            return false;
        }
        link(lastAbility, stored);
        boolean changed = !isAbility(head) || head.getAmplifier() != abilities.getAmplifier()
                || head.getDuration() != abilities.getDuration();
        access(head).ssca$copyFrom(abilities);
        link(head, next(abilities));
        return changed;
    }

    private static StatusEffectInstance copyWithHidden(StatusEffectInstance effect) {
        StatusEffectInstance copy = new StatusEffectInstance(effect);
        link(copy, next(effect));
        return copy;
    }

    private static StatusEffectInstance next(StatusEffectInstance effect) {
        return access(effect).ssca$hiddenEffect();
    }

    private static void link(StatusEffectInstance effect, StatusEffectInstance next) {
        access(effect).ssca$setHiddenEffect(next);
    }

    private static BoughEffectInstanceAccessor access(StatusEffectInstance effect) {
        return (BoughEffectInstanceAccessor)(Object)effect;
    }
}
