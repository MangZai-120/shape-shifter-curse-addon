package net.jackcooper.shapeShifterCurseAddon.mixin.compat;

import net.jackcooper.shapeShifterCurseAddon.compat.ForgeSavedRegistryMigration;
import net.jackcooper.shapeShifterCurseAddon.compat.StatusEffectIdMigration;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge reads these snapshots from level.dat before injecting them into the live registries. */
@Pseudo
@Mixin(targets = "net.minecraftforge.common.ForgeHooks", remap = false)
public abstract class ForgeSavedRegistryNamespaceMixin {
    @ModifyVariable(method = "readAdditionalLevelSaveData", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static NbtCompound ssc_addon$migrateSavedIds(NbtCompound root) {
        return ForgeSavedRegistryMigration.migrate(root);
    }

    @Inject(method = "loadMobEffect", at = @At("HEAD"), cancellable = true, require = 0)
    private static void ssc_addon$readOldEffect(NbtCompound tag, String key, StatusEffect fallback,
                                               CallbackInfoReturnable<StatusEffect> callback) {
        String value = tag.getString(key);
        if (!value.startsWith("ssca_neomagic:")) return;
        Identifier original = Identifier.tryParse(value);
        Identifier current = StatusEffectIdMigration.canonical(original);
        if (current != null && !current.equals(original)) {
            Registries.STATUS_EFFECT.getOrEmpty(current).ifPresent(callback::setReturnValue);
        }
    }
}
