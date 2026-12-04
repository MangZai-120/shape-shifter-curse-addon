package net.jackcooper.shapeShifterCurseAddon.spell.banishment;

import java.util.function.Predicate;
import java.util.function.Supplier;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/** Vanilla healing, block writes and area queries can omit the entity that caused them. */
public final class BanishmentInteractions {
    private static final ThreadLocal<Entity> ACTOR = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> PURIFYING = new ThreadLocal<>();

    private BanishmentInteractions() {}

    public static Entity actor() {
        Entity spellCaster = DomainManager.effectSource();
        return spellCaster != null ? spellCaster : ACTOR.get();
    }

    public static void withActor(Entity actor, Runnable action) {
        fromActor(actor, () -> { action.run(); return null; });
    }

    public static <T> T fromActor(Entity actor, Supplier<T> action) {
        Entity previous = ACTOR.get();
        ACTOR.set(actor);
        try {
            return action.get();
        } finally {
            if (previous == null) ACTOR.remove(); else ACTOR.set(previous);
        }
    }

    public static void purifyAcrossPhases(Runnable action) {
        Boolean previous = PURIFYING.get();
        PURIFYING.set(true);
        try {
            action.run();
        } finally {
            if (previous == null) PURIFYING.remove(); else PURIFYING.set(previous);
        }
    }

    public static <T extends Entity> Predicate<? super T> targets(World world, Entity source, Predicate<? super T> original) {
        if (!Banishment.active(world) || PURIFYING.get() != null) return original;
        Entity actor = source != null ? source : actor();
        if (actor == null) return original;
        return target -> !Banishment.separated(actor, target) && original.test(target);
    }
}
