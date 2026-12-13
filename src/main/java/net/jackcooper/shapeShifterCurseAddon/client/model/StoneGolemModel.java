package net.jackcooper.shapeShifterCurseAddon.client.model;

import net.jackcooper.shapeShifterCurseAddon.entity.StoneGolemEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.util.math.MathHelper;

/** 直接使用原版铁傀儡模型层的独立实例，攻击进度由召唤物自己的状态包驱动。 */
public final class StoneGolemModel extends SinglePartEntityModel<StoneGolemEntity> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public StoneGolemModel(ModelPart root) {
        this.root = root;
        head = root.getChild(EntityModelPartNames.HEAD);
        leftArm = root.getChild(EntityModelPartNames.LEFT_ARM);
        rightArm = root.getChild(EntityModelPartNames.RIGHT_ARM);
        leftLeg = root.getChild(EntityModelPartNames.LEFT_LEG);
        rightLeg = root.getChild(EntityModelPartNames.RIGHT_LEG);
        leftArm.zScale = rightArm.zScale = 1.12f;
    }

    @Override
    public ModelPart getPart() {
        return root;
    }

    @Override
    public void setAngles(StoneGolemEntity golem, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        float step = MathHelper.wrap(limbAngle, 13f) * limbDistance;
        float time = animationProgress - golem.swingStart();
        float lift = smooth(time / 3.5f) * (1 - smooth((time - 5) / 9));
        head.yaw = MathHelper.clamp(headYaw * MathHelper.RADIANS_PER_DEGREE, -0.9f, 0.9f);
        head.pitch = MathHelper.clamp(headPitch * MathHelper.RADIANS_PER_DEGREE, -0.45f, 0.45f);
        leftLeg.pitch = step * 1.1f;
        rightLeg.pitch = -leftLeg.pitch;
        float swing = step * 0.85f * (1 - lift);
        leftArm.pitch = -swing - lift * 2.55f;
        rightArm.pitch = swing - lift * 2.55f;
    }

    private static float smooth(float value) {
        float t = MathHelper.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
