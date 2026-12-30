package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.client.FrozenAnimationDrivers;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.DefaultModelAnimationSystem;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormModel;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;

/** Keep SSC's poses, blinking, head/tail inertia and wing pitch. Only the wing clock runs at 120%. */
final class DreamSpiritAnimation extends DefaultModelAnimationSystem {
    @Override
    public void processAnimation(FormRenderer form, FormModel model, PlayerEntityRenderer renderer,
            PlayerEntity player, float limbAngle, float limbDistance, float delta, float animationProgress,
            float headYaw, float headPitch) {
        super.processAnimation(form, model, renderer, player, limbAngle, limbDistance, delta,
                animationProgress, headYaw, headPitch);
        float age = FrozenAnimationDrivers.vanillaTime(player, player.age + delta);
        float yaw = wingYaw(age, limbAngle, limbDistance);
        var left = model.getCachedGeoBone("wing_l_0");
        var right = model.getCachedGeoBone("wing_r_0");
        if (left != null) left.setRotY(yaw);
        if (right != null) right.setRotY(-yaw);
        var star = model.getCachedGeoBone("dream_star");
        if (star != null) star.setHidden(DreamSpiritVisuals.starCooling(player));
    }

    private static float wingYaw(float age, float limbAngle, float limbDistance) {
        return -MathHelper.PI / 4 + MathHelper.cos((age % 15) * 24 * MathHelper.RADIANS_PER_DEGREE + limbAngle)
                * MathHelper.PI * .15f + limbDistance;
    }
}
