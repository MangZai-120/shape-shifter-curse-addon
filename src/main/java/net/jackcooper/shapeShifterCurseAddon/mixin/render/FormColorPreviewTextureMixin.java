package net.jackcooper.shapeShifterCurseAddon.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.client.colorpicker.ColorPreviewTextures;
import net.jackcooper.shapeShifterCurseAddon.client.colorpicker.EyeWhiteTextures;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormModel;
import net.onixary.shapeShifterCurseFabric.util.FormSkinSystem.FormSkin;
import net.onixary.shapeShifterCurseFabric.util.FormTextureUtils;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;

/** Supply SSC's local-player preview processor without locking its global editor state. */
@Mixin(value = FormModel.class, remap = false)
public class FormColorPreviewTextureMixin {
    @ModifyExpressionValue(method = "getTextureResource", at = @At(value = "INVOKE",
            desc = @Desc(owner = FormSkin.class, value = "getSkinTexture", args = boolean.class, ret = Identifier.class)))
    private Identifier ssca$skinEyeShadow(Identifier skin) {
        return skin == null ? null : EyeWhiteTextures.shadowOnSkin((FormModel) (Object) this, skin);
    }

    // SSC's cache key contains only the five built-in colors. Avoid cross-player reuse for eye whites.
    @Inject(method = "readCacheOrBake", at = @At("HEAD"), cancellable = true)
    private void ssca$eyeWhites(HashMap<FormTextureUtils.ColorSetting, Identifier> cache, Identifier source,
                               Identifier mask, FormTextureUtils.ColorSetting colors, CallbackInfoReturnable<Identifier> cir) {
        var id = EyeWhiteTextures.texture((FormModel) (Object) this, source, mask, colors);
        if (id != null) cir.setReturnValue(id);
    }

    @ModifyExpressionValue(method = {"getTextureResource", "getOverlayTextureResource", "getEmissiveTextureResource", "getFullBrightTextureResource"},
            at = @At(value = "FIELD", target = "Lnet/onixary/shapeShifterCurseFabric/util/FormTextureUtils;useTempFormTexture:Z", opcode = Opcodes.GETSTATIC))
    private boolean ssca$previewEnabled(boolean original) {
        return original || ColorPreviewTextures.active() != null;
    }

    @ModifyExpressionValue(method = {"getTextureResource", "getOverlayTextureResource", "getEmissiveTextureResource", "getFullBrightTextureResource"},
            at = @At(value = "FIELD", target = "Lnet/onixary/shapeShifterCurseFabric/util/FormTextureUtils;tempFormTextureProcessor:Lnet/onixary/shapeShifterCurseFabric/util/FormTextureUtils$TempFormTextureProcessor;", opcode = Opcodes.GETSTATIC))
    private FormTextureUtils.TempFormTextureProcessor ssca$previewProcessor(FormTextureUtils.TempFormTextureProcessor original) {
        var session = ColorPreviewTextures.active();
        return session != null && !FormTextureUtils.useTempFormTexture ? session : original;
    }
}
