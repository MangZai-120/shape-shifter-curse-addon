package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.client.model.GhostCatModel;
import net.jackcooper.shapeShifterCurseAddon.entity.GhostCatEntity;
import net.jackcooper.shapeShifterCurseAddon.util.WeakEntityStateMap;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GhostCatRenderer extends GeoEntityRenderer<GhostCatEntity> {
	private static final String[] TAIL = {"tail_0", "tail_1", "tail_2", "tail_3"};
	private static final String[] EARS = {"ear_a_0", "ear_b_0"};
	private final WeakEntityStateMap<GhostCatEntity, FormTailDrag> tailStates = new WeakEntityStateMap<>();

	public GhostCatRenderer(EntityRendererFactory.Context ctx) {
		super(ctx, new GhostCatModel());
		withScale(0.75f);
		shadowRadius = 0.3f;
	}

	@Override
	protected void applyRotations(GhostCatEntity cat, MatrixStack pose, float age, float yaw, float partialTick) {
		super.applyRotations(cat, pose, age, yaw, partialTick);
		pose.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
	}

	@Override
	public void renderRecursively(MatrixStack pose, GhostCatEntity cat, GeoBone bone, RenderLayer layer,
	                              VertexConsumerProvider buffers, VertexConsumer buffer, boolean reRender,
	                              float tickDelta, int light, int overlay, float r, float g, float b, float a) {
		// GeckoLib evaluates the clip after preRender. Add gaze and secondary motion once, at the root.
		if (!reRender && bone.getParent() == null) applyLookAndTailMotion(cat, tickDelta);
		super.renderRecursively(pose, cat, bone, layer, buffers, buffer, reRender, tickDelta, light, overlay, r, g, b, a);
	}

	private void applyLookAndTailMotion(GhostCatEntity cat, float tickDelta) {
		float head = MathHelper.lerpAngleDegrees(tickDelta, cat.prevHeadYaw, cat.headYaw);
		float body = MathHelper.lerpAngleDegrees(tickDelta, cat.prevBodyYaw, cat.bodyYaw);
		float yaw = MathHelper.wrapDegrees(head - body);
		float pitch = MathHelper.lerp(tickDelta, cat.prevPitch, cat.getPitch());
		var bones = getGeoModel().getAnimationProcessor();
		CoreGeoBone look = bones.getBone("headLook");
		if (look != null) {
			look.updateRotation(pitch * MathHelper.RADIANS_PER_DEGREE * 0.5f,
					-yaw * MathHelper.RADIANS_PER_DEGREE * 0.5f, 0);
		}

		FormTailDrag drag = tailStates.computeIfAbsent(cat, unused -> new FormTailDrag());
		drag.sampleTick(cat, tickDelta);
		float age = cat.age + tickDelta;
		float stride = MathHelper.clamp(cat.limbAnimator.getSpeed(tickDelta), 0, 1);
		float balance = MathHelper.cos(cat.limbAnimator.getPos(tickDelta) * 0.6662f) * 0.325f * stride;
		for (int i = 0; i < TAIL.length; i++) {
			CoreGeoBone tail = bones.getBone(TAIL[i]);
			if (tail == null) continue;
			float sway = 0.05f * MathHelper.cos(age / 6f - (i - 1) * MathHelper.PI / 4f);
			tail.setRotZ(MathHelper.lerp(stride, sway, i == 0 ? balance : 0) + drag.smoothedHorizontal * 0.75f);
			tail.setRotX(-drag.smoothedVertical * 0.75f * (i == 0 ? 1f : i * 0.75f));
		}
		float idleEar = 0.05f * MathHelper.cos(age / 6f + MathHelper.PI / 4f);
		float earYaw = -MathHelper.lerp(0.1f, idleEar, MathHelper.cos(yaw * 0.6662f) * 0.0325f)
				- drag.smoothedHorizontal * 0.75f;
		for (String name : EARS) {
			CoreGeoBone ear = bones.getBone(name);
			if (ear != null) ear.updateRotation(-drag.smoothedVertical * 0.75f, earYaw, 0);
		}
	}
}
