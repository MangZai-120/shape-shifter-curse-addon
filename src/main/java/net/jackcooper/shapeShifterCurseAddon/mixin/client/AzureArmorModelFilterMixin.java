package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * AzureLib Armor 2.0.6 scans every geo folder and rejects newer GeckoLib geometry.
 * Filter its resource predicate only. The actual renderer still receives the original models.
 */
@Pseudo
@Mixin(targets = "mod.azure.azurelibarmor.cache.AzureLibCache", remap = false)
abstract class AzureArmorModelFilterMixin {
    @ModifyReturnValue(method = "lambda$loadResources$3", at = @At("RETURN"), remap = false)
    private static boolean ssca$skipGeckoModels(boolean accepted, Identifier id) {
        if (!accepted || !id.getPath().startsWith("geo/")) return accepted;
        String namespace = id.getNamespace();
        return !namespace.equals("shape-shifter-curse") && !namespace.equals("ssc_addon");
    }
}
