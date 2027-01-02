package net.jackcooper.shapeShifterCurseAddon.mixin.power;

import net.jackcooper.shapeShifterCurseAddon.util.LegacyOriginMigration;
import net.minecraft.nbt.NbtCompound;
import net.onixary.shapeShifterCurseFabric.integration.origins.component.PlayerOriginComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = PlayerOriginComponent.class, remap = false)
public abstract class SavedOriginNamespaceMixin {
    @ModifyVariable(method = "readFromNbt", at = @At("HEAD"), argsOnly = true)
    private NbtCompound ssc_addon$readPreviousNamespace(NbtCompound saved) {
        return LegacyOriginMigration.origins(saved);
    }
}
