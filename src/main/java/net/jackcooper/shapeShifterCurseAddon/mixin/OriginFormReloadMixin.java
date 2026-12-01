package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.jackcooper.shapeShifterCurseAddon.compat.OriginPowerReloadGuard;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.minecraft.entity.player.PlayerEntity;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import org.spongepowered.asm.mixin.Mixin;
import net.jackcooper.shapeShifterCurseAddon.event.LoginResourceRestoreHandler;
import net.minecraft.server.network.ServerPlayerEntity;

@Mixin(value = FormUtils.class, remap = false)
public abstract class OriginFormReloadMixin {
    @WrapMethod(method = "_loadForm")
    private static void ssca$preserveDeclaredPowerInstances(PlayerEntity player, IForm form, boolean forced,
                                                           Operation<Void> original) {
        // A data-pack reload resolves the registered tree by ID. Keep this player's current posture.
        IForm target = form instanceof BoughForm && FormUtils.getPlayerForm(player) instanceof BoughForm current
                ? current : form;
        OriginPowerReloadGuard.duringReload(player, target, forced, () -> original.call(player, target, forced));
        if (player instanceof ServerPlayerEntity serverPlayer)
            LoginResourceRestoreHandler.restore(serverPlayer);
    }
}
