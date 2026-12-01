package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.function.IntSupplier;
import net.minecraft.entity.effect.StatusEffectInstance;

/** The /effect command can run directly or through a power's execute_command action. */
public final class PowerEffectCommands {
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    private PowerEffectCommands() {}

    public static int execute(IntSupplier command) {
        if (ACTIVE.get() != null) return command.getAsInt();
        ACTIVE.set(true);
        try {
            return command.getAsInt();
        } finally {
            ACTIVE.remove();
        }
    }

    public static StatusEffectInstance markDose(StatusEffectInstance effect) {
        return ACTIVE.get() != null ? BoughEffectLayers.fromAbility(effect) : effect;
    }
}
