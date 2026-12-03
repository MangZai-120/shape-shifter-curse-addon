package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.client.model.WitchFamiliarModel;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.layer.WitchFamiliarEyesLayer;
import net.jackcooper.shapeShifterCurseAddon.entity.WitchFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Posture;
import net.jackcooper.shapeShifterCurseAddon.util.WeakEntityStateMap;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.renderer.DynamicGeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import software.bernie.geckolib.util.RenderUtils;

public class WitchFamiliarRenderer extends DynamicGeoEntityRenderer<WitchFamiliarEntity> {
	private static final Identifier RED_COLLAR = new Identifier("ssc_addon", "textures/entity/familiar_collar_red.png");
	private static final Identifier PURPLE_COLLAR = new Identifier("ssc_addon", "textures/entity/familiar_collar_purple.png");
	private static final float MODEL_SCALE = 0.55f;
	private static final String[][] TAILS = {
			{"tail_r_0", "tail_r_1", "tail_r_2", "tail_r_3", "tail_r_4"},
			{"tail_l_0", "tail_l_1", "tail_l_2", "tail_l_3", "tail_l_4"}
	};
	private static final String[] EARS = {"ear_a_0", "ear_b_0"};
	private final WeakEntityStateMap<WitchFamiliarEntity, FormTailDrag> tailStates = new WeakEntityStateMap<>();
	private final Vector3f renderedKnot = new Vector3f();
	private WitchFamiliarEntity knotOwner;

	public WitchFamiliarRenderer(EntityRendererFactory.Context ctx) {
		super(ctx, new WitchFamiliarModel());
		this.shadowRadius = 0.2f;
		// 蜘蛛式发光眼睛渲染层
		addRenderLayer(new WitchFamiliarEyesLayer(this));
		addRenderLayer(new BlockAndItemGeoLayer<WitchFamiliarEntity>(this,
				(bone, fox) -> bone.getName().equals("mouth") && !fox.mouth().isEmpty() ? fox.mouth() : null,
				(bone, fox) -> null) {
			@Override
			protected ModelTransformationMode getTransformTypeForStack(GeoBone bone, ItemStack stack, WitchFamiliarEntity fox) {
				return ModelTransformationMode.GROUND;
			}
			@Override
			protected void renderStackForBone(MatrixStack pose, GeoBone bone, ItemStack stack, WitchFamiliarEntity fox,
			                                  VertexConsumerProvider buffers, float tick, int light, int overlay) {
				pose.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(50));
				pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-24));
				pose.scale(0.78f, 0.78f, 0.78f);
				super.renderStackForBone(pose, bone, stack, fox, buffers, tick, light, overlay);
			}
		});
	}

	@Override
	protected Identifier getTextureOverrideForBone(GeoBone bone, WitchFamiliarEntity fox, float partialTick) {
		if (!bone.getName().equals("collar")) return null;
		return fox.isPlayerOwned() ? RED_COLLAR : PURPLE_COLLAR;
	}

	@Override
	protected void applyRotations(WitchFamiliarEntity animatable, MatrixStack poseStack,
	                              float ageInTicks, float rotationYaw, float partialTick) {
		super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick);
		// 基岩版模型面朝+Z，追加Ry(180°)修正朝向
		poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f));
	}

	@Override
	public boolean isShaking(WitchFamiliarEntity fox) {
		return super.isShaking(fox) || fox.isConverting();
	}

	@Override
	public void preRender(MatrixStack poseStack, WitchFamiliarEntity animatable, BakedGeoModel model,
	                      VertexConsumerProvider bufferSource, VertexConsumer buffer,
	                      boolean isReRender, float partialTick, int packedLight,
	                      int packedOverlay, float red, float green, float blue, float alpha) {
		// reRender（发光眼睛层等overlay）会再次调用preRender(isReRender=true)，
		// 此时poseStack已携带首次渲染的缩放和骨骼变换，不能重复应用
		if (!isReRender) {
			knotOwner = null;
			poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
		}
		super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick,
				packedLight, packedOverlay, red, green, blue, alpha);
	}

	@Override
	public void renderRecursively(MatrixStack pose, WitchFamiliarEntity fox, GeoBone bone, RenderLayer layer,
	                              VertexConsumerProvider buffers, VertexConsumer buffer, boolean reRender,
	                              float partialTick, int light, int overlay, float r, float g, float b, float a) {
		// GeckoLib applies animations after preRender. Pose the active baked model before its root is drawn.
		String name = bone.getName();
		if (name.equals("body") && !reRender) applyLookAndTailMotion(fox, partialTick);
		if (name.equals("leash_knot") && !reRender && fox.getHoldingEntity() != null) {
			pose.push();
			RenderUtils.translateMatrixToBone(pose, bone);
			RenderUtils.translateToPivotPoint(pose, bone);
			pose.peek().getPositionMatrix().getTranslation(renderedKnot);
			pose.pop();
			knotOwner = fox;
		}
		if ((name.equals("eyeRoot") && !fox.isPlayerOwned()) || (name.equals("collar") && reRender)) return;
		super.renderRecursively(pose, fox, bone, layer, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
	}

	@Override
	public <E extends Entity, M extends MobEntity> void renderLeash(M mob, float tickDelta, MatrixStack pose,
	                                                              VertexConsumerProvider buffers, E holder) {
		if (!(mob instanceof WitchFamiliarEntity fox) || knotOwner != fox) {
			super.renderLeash(mob, tickDelta, pose, buffers, holder);
			return;
		}
		// Gecko's leash consumes a body-relative offset. Undo its yaw once, using the same interpolation.
		Vector3f offset = new Matrix4f(pose.peek().getPositionMatrix()).invert().transformPosition(renderedKnot);
		float yaw = MathHelper.lerp(tickDelta, fox.prevBodyYaw, fox.bodyYaw) * MathHelper.RADIANS_PER_DEGREE;
		fox.setRenderedLeashOffset(new Vec3d(offset.x, offset.y, offset.z).rotateY(yaw));
		try {
			super.renderLeash(mob, tickDelta, pose, buffers, holder);
		} finally {
			fox.setRenderedLeashOffset(null);
			knotOwner = null;
		}
	}

	/** SSC's feral player clips already pose the trunk and four legs. The gaze pivot shares
	 * the head socket and stays level when the separate torso bone leans forward. */
	private void applyLookAndTailMotion(WitchFamiliarEntity fox, float tickDelta) {
		float head = MathHelper.lerpAngleDegrees(tickDelta, fox.prevHeadYaw, fox.headYaw);
		float body = MathHelper.lerpAngleDegrees(tickDelta, fox.prevBodyYaw, fox.bodyYaw);
		float relativeYaw = MathHelper.wrapDegrees(head - body);
		float pitch = MathHelper.lerp(tickDelta, fox.prevPitch, fox.getPitch());
		boolean asleep = fox.posture() == Posture.SLEEPING;
		CoreGeoBone look = getGeoModel().getAnimationProcessor().getBone("headLook");
		if (look != null) {
			look.updateRotation(asleep ? 0 : pitch * MathHelper.RADIANS_PER_DEGREE,
					asleep ? 0 : -relativeYaw * MathHelper.RADIANS_PER_DEGREE, 0);
		}

		float age = fox.age + tickDelta;
		if (fox.isPlayerOwned()) {
			float phase = (age + Math.floorMod(fox.getId() * 17, 73)) % 86f;
			float aperture = asleep ? 0.01f : MathHelper.clamp(Math.abs(phase - 2f) * 0.5f, 0.01f, 1f);
			getGeoModel().getBone("eyeRoot").ifPresent(eye -> eye.setScaleY(aperture));
		}

		FormTailDrag drag = tailStates.computeIfAbsent(fox, unused -> new FormTailDrag());
		drag.sampleTick(fox, tickDelta);
		float stride = MathHelper.clamp(fox.limbAnimator.getSpeed(tickDelta), 0, 1);
		float balance = MathHelper.cos(fox.limbAnimator.getPos(tickDelta) * 0.6662f) * 0.325f * stride;
		for (int side = 0; side < TAILS.length; side++) {
			float curl = asleep ? (side == 0 ? 0.36f : -0.33f) : 0f;
			for (int i = 0; i < TAILS[side].length; i++) {
				CoreGeoBone tail = getGeoModel().getAnimationProcessor().getBone(TAILS[side][i]);
				if (tail == null) continue;
				float phase = i == 0 ? MathHelper.PI / 4f : -(i - 1) * MathHelper.PI / 4f;
				float sway = 0.05f * MathHelper.cos(age / 6f + phase);
				// In the player's horizontal torso rig, local Z swings the tail sideways.
				tail.setRotZ(curl + MathHelper.lerp(stride, sway, i == 0 ? balance : 0) + drag.smoothedHorizontal * 0.75f);
				tail.setRotX(-drag.smoothedVertical * 0.75f * (i == 0 ? 1f : i * 0.75f));
			}
		}
		float idleEar = 0.05f * MathHelper.cos(age / 6f + MathHelper.PI / 4f);
		float earYaw = -MathHelper.lerp(0.1f, idleEar, MathHelper.cos(relativeYaw * 0.6662f) * 0.0325f)
				- drag.smoothedHorizontal * 0.75f;
		for (String name : EARS) {
			CoreGeoBone ear = getGeoModel().getAnimationProcessor().getBone(name);
			if (ear != null) ear.updateRotation(-drag.smoothedVertical * 0.75f, earYaw, 0);
		}
	}
}
