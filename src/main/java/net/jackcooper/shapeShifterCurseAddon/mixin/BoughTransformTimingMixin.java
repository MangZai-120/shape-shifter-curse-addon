package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BoughTransformation;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.onixary.shapeShifterCurseFabric.data.StaticParams;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.effect.PlayerTransformEffectManager;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager.PlayerTransformData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TransformManager.class, remap = false)
public abstract class BoughTransformTimingMixin {
    // SSC dispatches form events only after this per-player timer has reached the model switch.
    @ModifyConstant(method = "serverTick", constant = {
            @Constant(intValue = StaticParams.TRANSFORM_FX_DURATION_IN),
            @Constant(intValue = StaticParams.TRANSFORM_FX_DURATION_IN + StaticParams.TRANSFORM_FX_DURATION_OUT)
    }, require = 2)
    private static int ssca$delayBoughBirth(int tick, @Local(name = "data") PlayerTransformData data) {
        if (!BoughTransformation.active(data)) return tick;
        return tick == StaticParams.TRANSFORM_FX_DURATION_IN ? BoughTransformation.DRAG_TICKS
                : BoughTransformation.DRAG_TICKS + BrainFruitOccupant.SPROUT + StaticParams.TRANSFORM_FX_DURATION_OUT;
    }

    // The camera handles the fade. Keep SSC's movement restrictions without blindness or nausea.
    @WrapOperation(method = {"startPlayerTransform", "middlePlayerTransform"}, at = {
            @At(value = "INVOKE", desc = @Desc(owner = PlayerTransformEffectManager.class, value = "applyStartTransformEffect",
                    args = {ServerPlayerEntity.class, int.class})),
            @At(value = "INVOKE", desc = @Desc(owner = PlayerTransformEffectManager.class, value = "applyEndTransformEffect",
                    args = {ServerPlayerEntity.class, int.class}))
    }, require = 2)
    private static void ssca$boughEffects(ServerPlayerEntity player, int duration, Operation<Void> original) {
        if (!BoughTransformation.applyControls(player, duration)) original.call(player, duration);
    }

    @Inject(method = "immediatelyTransform", at = @At(value = "INVOKE",
            desc = @Desc(owner = TransformManager.class, value = "getPlayerData",
                    args = PlayerEntity.class, ret = PlayerTransformData.class)))
    private static void ssca$interruptBough(PlayerEntity player, IForm form, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayerEntity owner) BoughTransformation.interrupt(owner);
    }
}
