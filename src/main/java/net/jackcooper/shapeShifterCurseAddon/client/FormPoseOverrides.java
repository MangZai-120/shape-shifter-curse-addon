package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.DeerSkills;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.client.CastingVisualState;
import net.jackcooper.shapeShifterCurseAddon.client.UpgradeAxolotlSpearRenderState;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.player_form.PlayerFormBodyType;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormModel;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowFoxMotion;

/** Form-specific overlays applied after the SSC movement pose. */
public final class FormPoseOverrides {
    private FormPoseOverrides() {}

    public static void deer(FormModel model, PlayerEntity player, float delta) {
        if (player == null) return;
        var form = FormUtils.getCurrentFormId(player);
        if (FormIdentifiers.CROWNWOOD.equals(form)) {
            int stage = PowerUtils.getClientResourceValue(player, DeerSkills.GROWTH);
            var leaf = model.getCachedGeoBone("crownLeaf");
            var flower = model.getCachedGeoBone("crownBloom");
            float sway = 0.022f * MathHelper.sin((player.age + delta) * 0.12f);
            if (leaf != null) {
                leaf.setHidden(stage < 1);
                leaf.setRotZ(sway);
            }
            if (flower != null) {
                flower.setHidden(stage < 2);
                flower.setRotZ(sway);
            }
            var amber = model.getCachedGeoBone("crownAmber");
            if (amber != null) {
                float stride = player.limbAnimator.getSpeed(delta);
                float swing = MathHelper.sin(player.limbAnimator.getPos(delta) * .67f) * stride * .18f;
                amber.setRotX(swing + .035f * MathHelper.sin((player.age + delta) * .15f));
            }
        } else if (FormIdentifiers.MISTVEIL.equals(form)) {
            boolean alert = PowerUtils.getClientResourceValue(player, DeerSkills.ALERT) > 0;
            var mark = model.getCachedGeoBone("mistWarning");
            if (mark != null) mark.setHidden(!alert);
            var left = model.getCachedGeoBone("ear_a_0");
            var right = model.getCachedGeoBone("ear_b_0");
            float lift = alert ? -0.35f : 0.0f;
            if (left != null) left.setRotZ(lift);
            if (right != null) right.setRotZ(-lift);
        }
    }

    public static void snowFox(FormModel model, PlayerEntity player, float delta) {
        if (player == null) return;
        var state = SnowFoxMotion.STATE.get(player);
        float age = state.age(delta);
        float tuck;
        float pitch;
        switch (state.phase()) {
            case CHARGE -> { tuck = MathHelper.clamp(age / 6, 0, 1); pitch = -.15f * tuck; }
            case DIVE -> { tuck = 1 - MathHelper.clamp(age / 2, 0, 1); pitch = -.7f; }
            case SHELL -> { tuck = MathHelper.clamp(age / 5, 0, 1); pitch = .22f * tuck; }
            case RECOVERY -> { tuck = 1 - MathHelper.clamp(age / 6, 0, 1); pitch = .22f * tuck; }
            default -> { return; }
        }
        pitch(model, "bipedBody", pitch);
        pitch(model, "bipedLeftArm", -.8f * tuck);
        pitch(model, "bipedRightArm", -.8f * tuck);
        pitch(model, "bipedLeftLeg", .92f * tuck);
        pitch(model, "bipedRightLeg", .92f * tuck);
        var tail = model.getCachedGeoBone("tail_0");
        if (tail != null) tail.setRotY(tail.getRotY() + tuck * 1.15f);
    }

    private static void pitch(FormModel model, String name, float offset) {
        var bone = model.getCachedGeoBone(name);
        if (bone != null) bone.setRotX(bone.getRotX() + offset);
    }

    private static final float THROW_SPEAR_RIGHT_PITCH = -(float) Math.PI;
    private static final float THROW_SPEAR_RIGHT_YAW = 0.0F;

    private static final float LEFT_ARM_FORWARD_PITCH = -1.4F;   // 手臂近乎水平指向前方
    private static final float LEFT_ARM_FORWARD_YAW = -0.3F;     // 略内收

    public static void spear(FormRenderer formRenderer, FormModel model,
            PlayerEntityRenderer renderer, PlayerEntity player, float limbAngle, float limbDistance,
            float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (player == null || !UpgradeAxolotlSpearRenderState.isCharging(player.getUuid())) {
            return;
        }
        boolean rightHanded = player.getMainArm() == Arm.RIGHT;
        float rightPitch = rightHanded ? THROW_SPEAR_RIGHT_PITCH : LEFT_ARM_FORWARD_PITCH;
        float rightYaw = rightHanded ? THROW_SPEAR_RIGHT_YAW : -LEFT_ARM_FORWARD_YAW;
        float leftPitch = rightHanded ? LEFT_ARM_FORWARD_PITCH : THROW_SPEAR_RIGHT_PITCH;
        float leftYaw = rightHanded ? LEFT_ARM_FORWARD_YAW : -THROW_SPEAR_RIGHT_YAW;

        var vanillaModel = renderer.getModel();
        vanillaModel.rightArm.pitch = rightPitch;
        vanillaModel.rightArm.yaw = rightYaw;
        vanillaModel.rightArm.roll = 0.0F;
        vanillaModel.leftArm.pitch = leftPitch;
        vanillaModel.leftArm.yaw = leftYaw;
        vanillaModel.leftArm.roll = 0.0F;

        var rightArm = model.getCachedGeoBone("bipedRightArm");
        if (rightArm != null) {
            rightArm.setRotX(rightPitch);
            rightArm.setRotY(rightYaw);
            rightArm.setRotZ(0.0F);
        }
        var leftArm = model.getCachedGeoBone("bipedLeftArm");
        if (leftArm != null) {
            leftArm.setRotX(leftPitch);
            leftArm.setRotY(leftYaw);
            leftArm.setRotZ(0.0F);
        }
    }

	
	private static final float CAST_ARM_PITCH = -2.6F;

	public static void casting(FormRenderer formRenderer, FormModel model,
			PlayerEntityRenderer renderer, PlayerEntity player, float limbAngle, float limbDistance,
			float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (player == null || player.getWorld() == null || !player.getWorld().isClient) return;
		if (!CastingVisualState.isCasting(player.getUuid())) return;

		PlayerFormComponent component;
		try {
			component = RegPlayerFormComponent.PLAYER_FORM.get(player);
		} catch (Exception exception) {
			return;
		}
		if (component == null || component.nowForm == null
				|| component.nowForm.getBodyType() != PlayerFormBodyType.NORMAL) return;
		float progress = CastingVisualState.raiseProgress(player.getUuid());
		if (progress <= 0.0F) return;

		var rightArm = model.getCachedGeoBone("bipedRightArm");
		if (rightArm != null) {
			rightArm.setRotX(MathHelper.lerp(progress, rightArm.getRotX(),
					CAST_ARM_PITCH + CastingVisualState.armSway(player.age + tickDelta, true) * 0.12F));
			rightArm.setRotY(MathHelper.lerp(progress, rightArm.getRotY(), 0.0F));
		}
		var leftArm = model.getCachedGeoBone("bipedLeftArm");
		if (leftArm != null) {
			leftArm.setRotX(MathHelper.lerp(progress, leftArm.getRotX(),
					CAST_ARM_PITCH + CastingVisualState.armSway(player.age + tickDelta, false) * 0.12F));
			leftArm.setRotY(MathHelper.lerp(progress, leftArm.getRotY(), 0.0F));
		}




		var vanillaModel = renderer.getModel();
		float swayR = CastingVisualState.armSway(player.age + tickDelta, true) * 0.12F;
		float swayL = CastingVisualState.armSway(player.age + tickDelta, false) * 0.12F;
		vanillaModel.rightArm.pitch = MathHelper.lerp(progress, vanillaModel.rightArm.pitch, CAST_ARM_PITCH + swayR);
		vanillaModel.rightArm.yaw = MathHelper.lerp(progress, vanillaModel.rightArm.yaw, 0.0F);
		vanillaModel.leftArm.pitch = MathHelper.lerp(progress, vanillaModel.leftArm.pitch, CAST_ARM_PITCH + swayL);
		vanillaModel.leftArm.yaw = MathHelper.lerp(progress, vanillaModel.leftArm.yaw, 0.0F);
	}
}
