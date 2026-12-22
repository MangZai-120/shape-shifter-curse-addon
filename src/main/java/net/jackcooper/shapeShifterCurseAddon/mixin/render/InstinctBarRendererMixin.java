package net.jackcooper.shapeShifterCurseAddon.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.util.InstinctAnchors;
import net.minecraft.entity.player.PlayerEntity;
import net.onixary.shapeShifterCurseFabric.player_form.utils.InstinctBarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = InstinctBarRenderer.class, remap = false)
public abstract class InstinctBarRendererMixin {
    // SSC 1.10.3 changed the render arguments. Both versions check LockInstinct here
    // and then draw their own overlay for a locked form or a cursed moon.
    @ModifyExpressionValue(method = "renderInstinctBar", at = @At(value = "INVOKE",
            target = "Lnet/onixary/shapeShifterCurseFabric/player_form/utils/FormUtils$FlagData;hasFlag(Lnet/onixary/shapeShifterCurseFabric/player_form/IForm;)Z"),
            require = 1, allow = 1)
    private boolean ssca$showAnchorLock(boolean locked, @Local(argsOnly = true) PlayerEntity player) {
        return locked || InstinctAnchors.locked(player);
    }
}
