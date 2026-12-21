package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisPlacement;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.forms.FormEyeHeights;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.onixary.shapeShifterCurseFabric.features.ExtraItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import virtuoel.pehkui.api.ScaleTypes;

@Mixin(value = ExtraItemFeatureRenderer.class, remap = false)
abstract class BoughFeralViewMixin {
    @Shadow private static boolean IS_FIRST_PERSON_MOD_NEW_VERSION;
    @Unique private static final float FAMILIAR_SCALE = 0.55f;
    @Unique private static final float PLAYER_RENDER_SCALE = 15f / 16f;

    @Inject(method = "render", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/util/math/MatrixStack;push()V"), cancellable = true)
    private void ssca$hideMountedSword(MatrixStack matrices, VertexConsumerProvider buffers, int light,
                                       LivingEntity entity, float limb, float speed, float delta, float age,
                                       float yaw, float pitch, CallbackInfo ci) {
        if (entity instanceof PlayerEntity player
                && (BoughWeapons.mainHandOnTail(player) || BoughAnimation.carriesBlockItem(player))) ci.cancel();
    }

    @Inject(method = "render", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/util/math/MatrixStack;push()V", shift = At.Shift.AFTER))
    private void ssca$alignFamiliarGrip(MatrixStack matrices, VertexConsumerProvider buffers, int light,
                                        LivingEntity entity, float limb, float speed, float delta, float age,
                                        float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity player) || !BoughForm.isProne(player)) return;

        // SSC draws the first-person feral item from the player model's feet. Its familiar's body
        // animation lowers that origin by 13 pixels and moves it back by 6 before vanilla scales it.
        float modelHeight = ScaleTypes.MODEL_HEIGHT.getScaleData(player).getScale(delta);
        float eye = player.getStandingEyeHeight() / modelHeight;
        float eyeRatio = FormEyeHeights.correct(player, player.getPose(), 1f);
        float eyeDifference = eye * (1f - FAMILIAR_SCALE / eyeRatio);
        float down = 1.501f * (1f - FAMILIAR_SCALE)
                + (13f / 16f * FAMILIAR_SCALE - eyeDifference) / PLAYER_RENDER_SCALE;
        // Legacy FPM also adds the animated body's six-pixel displacement in world space.
        float back = -6f / 16f * FAMILIAR_SCALE;
        if (!IS_FIRST_PERSON_MOD_NEW_VERSION) {
            back += (6f / 16f) / ScaleTypes.MODEL_WIDTH.getScaleData(player).getScale(delta);
        }
        matrices.translate(0, down, back / PLAYER_RENDER_SCALE);
        matrices.scale(FAMILIAR_SCALE, FAMILIAR_SCALE, FAMILIAR_SCALE);
    }

    // SSC has pushed the first-person item stack and translated to the mouth pivot.
    // Anchor only that pivot in view space, clear of the crosshair at both eye heights.
    @Inject(method = "render", at = @At(value = "INVOKE", remap = true, ordinal = 0,
            target = "Lnet/minecraft/client/util/math/MatrixStack;translate(DDD)V", shift = At.Shift.AFTER))
    private void ssca$orcafisGrip(MatrixStack matrices, VertexConsumerProvider buffers, int light,
                                    LivingEntity entity, float limb, float speed, float delta, float age,
                                    float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity player) || !OrcafisBabyForm.is(player)) return;
        float height = ScaleTypes.MODEL_HEIGHT.getScaleData(player).getScale(delta);
        float width = ScaleTypes.MODEL_WIDTH.getScaleData(player).getScale(delta);
        OrcafisPlacement place = OrcafisBabyAnimation.firstPersonPlacement(player, Hand.MAIN_HAND, delta);
        float reach = place == null ? 0 : place.extension();
        float size = FAMILIAR_SCALE * (place == null ? 1 : Math.max(.01f, place.itemScale()));
        matrices.peek().getPositionMatrix().setTranslation(0, -(.09375f + reach * .045f) * height,
                -(.03125f + reach * .25f) * width);
        matrices.scale(size, size, size);
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;getHandSwingProgress(F)F"))
    private float ssca$placementSwing(float swing, @Local(argsOnly = true) LivingEntity entity) {
        return entity instanceof PlayerEntity player && OrcafisBabyAnimation.placement(player, Hand.MAIN_HAND) != null
                ? 0 : swing;
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;getMainHandStack()Lnet/minecraft/item/ItemStack;"))
    private ItemStack ssca$placementBlock(ItemStack held, @Local(argsOnly = true) LivingEntity entity) {
        if (!(entity instanceof PlayerEntity player)) return held;
        OrcafisPlacement place = OrcafisBabyAnimation.placement(player, Hand.MAIN_HAND);
        return place == null ? held : place.display(held);
    }
}
