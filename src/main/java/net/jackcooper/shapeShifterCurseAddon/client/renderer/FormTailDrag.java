package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

/** Per-entity tail motion sampled before rendering and advanced after the model has used it. */
final class FormTailDrag {
	private float horizontal;
	private float previousHorizontal;
	private float previousVertical;
	float vertical;
	float smoothedHorizontal;
	float smoothedVertical;
	private int lastSampleAge = Integer.MIN_VALUE;

	/** Advance from one entity tick per sample. Extra render passes read the same turn impulse. */
	void sampleTick(LivingEntity entity, float partialTick) {
		if (entity.age != lastSampleAge) {
			if (lastSampleAge != entity.age - 1) {
				horizontal = 0;
				vertical = 0;
			}
			advance(entity, MathHelper.wrapDegrees(entity.bodyYaw - entity.prevBodyYaw));
			lastSampleAge = entity.age;
		}
		smoothedHorizontal = MathHelper.lerp(partialTick, previousHorizontal, horizontal);
		smoothedVertical = MathHelper.lerp(partialTick, previousVertical, vertical);
	}

	void interpolate(float partialTick) {
		float targetHorizontal = MathHelper.lerp(partialTick, previousHorizontal, horizontal);
		smoothedHorizontal = MathHelper.lerp(0.04f, smoothedHorizontal, targetHorizontal);
		float targetVertical = MathHelper.lerp(partialTick, previousVertical, vertical);
		smoothedVertical = MathHelper.lerp(0.04f, smoothedVertical, targetVertical);
	}

	void advance(LivingEntity entity) {
		advance(entity, entity.bodyYaw - entity.prevBodyYaw);
	}

	private void advance(LivingEntity entity, float yawChange) {
		previousHorizontal = horizontal;
		horizontal *= 0.75f;
		horizontal -= (float) (Math.toRadians(yawChange) * 0.55f);
		horizontal = MathHelper.clamp(horizontal, -1.6f, 1.6f);

		float targetVertical = MathHelper.clamp((float) entity.getVelocity().y * 1.5f, -1.6f, 1.6f);
		previousVertical = vertical;
		vertical *= 0.8f;
		vertical += targetVertical * 0.15f;
		vertical = MathHelper.clamp(vertical, -1.6f, 1.6f);
	}
}
