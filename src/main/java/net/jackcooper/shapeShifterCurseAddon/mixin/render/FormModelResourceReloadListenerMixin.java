package net.jackcooper.shapeShifterCurseAddon.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.client.FormModelLookup;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormModelResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Only the power-engine loader rejects four-part filenames and otherwise registers them under a null key. */
@Mixin(value = FormModelResourceReloadListener.class, remap = false)
public abstract class FormModelResourceReloadListenerMixin {
    @ModifyExpressionValue(method = {"reload", "method_14491"}, remap = false,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/resource/ResourceManager;findResources(Ljava/lang/String;Ljava/util/function/Predicate;)Ljava/util/Map;"),
            require = 1)
    private Map<Identifier, Resource> ssca$mapFormModels(Map<Identifier, Resource> models) {
        return FormModelLookup.forPowerEngine(models);
    }
}
