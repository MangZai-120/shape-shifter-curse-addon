package net.jackcooper.shapeShifterCurseAddon.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandleProxies;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.ability.IModifyLayer;
import net.onixary.shapeShifterCurseFabric.player_form.ability.PlayerAbilityUtils;
import net.onixary.shapeShifterCurseFabric.player_form.ability.PowerSet;
import org.jetbrains.annotations.Nullable;

/** Only loaded on SSC's power engine. The shared 1.10.4 types exist before the engine is active. */
public final class PowerEngine {
    private static final MethodHandle REAPPLY;
    private static final MethodHandle GET_LAYER;

    static {
        try {
            var lookup = MethodHandles.publicLookup();
            Class<?> layers = Class.forName("net.onixary.shapeShifterCurseFabric.player_form.ability.RegModifyLayers");
            REAPPLY = lookup.findStatic(PlayerAbilityUtils.class, "reApplyPower",
                    MethodType.methodType(void.class, PlayerEntity.class));
            GET_LAYER = lookup.findStatic(layers, "get", MethodType.methodType(IModifyLayer.class, Identifier.class));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("[SSCA] Incompatible SSC power engine", e);
        }
    }

    private PowerEngine() {}

    public static void reapply(PlayerEntity player) {
        try {
            REAPPLY.invokeExact(player);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("[SSCA] Cannot reapply powers for " + player.getUuid(), e);
        }
    }

    public static @Nullable IModifyLayer layer(Identifier id) {
        // Look up the current data pack entry after each reload, never cache a resolved layer.
        try {
            return (IModifyLayer) GET_LAYER.invokeExact(id);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("[SSCA] Cannot resolve SSC modify layer " + id, e);
        }
    }

    @FunctionalInterface
    public interface PowerChanges {
        void apply(PowerSet now, PowerSet target, PowerSet add, PowerSet remove, PlayerEntity player);
    }

    @SuppressWarnings("unchecked")
    public static void registerPowerChanges(PowerChanges changes) {
        try {
            Class<?> listener = Class.forName(PlayerAbilityUtils.class.getName() + "$ModifyApplyPowerSet");
            var event = (Event<Object>) PlayerAbilityUtils.class.getField("MODIFY_APPLY_POWER_SET").get(null);
            var callback = MethodHandles.lookup().findVirtual(PowerChanges.class, "apply",
                    MethodType.methodType(void.class, PowerSet.class, PowerSet.class, PowerSet.class,
                            PowerSet.class, PlayerEntity.class));
            event.register(PlayerAbilityUtils.AFTER_PHASE, MethodHandleProxies.asInterfaceInstance(listener, callback.bindTo(changes)));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("[SSCA] Cannot register SSC power changes", e);
        }
    }
}
