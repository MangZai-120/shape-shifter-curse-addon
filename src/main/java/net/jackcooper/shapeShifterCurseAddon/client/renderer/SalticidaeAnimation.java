package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.network.StompSync.Phase;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.DefaultModelAnimationSystem;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormModel;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;

/** 叠在 SSC 跳跃/下落动作上的短促蹬伸、收腿和独立的主手投掷。 */
final class SalticidaeAnimation extends DefaultModelAnimationSystem {
    static final float EXTEND_TICKS = 1.3f;

    @Override
    public void processAnimation(FormRenderer form, FormModel model, PlayerEntityRenderer renderer,
            PlayerEntity player, float limbAngle, float limbDistance, float delta, float animationProgress,
            float headYaw, float headPitch) {
        super.processAnimation(form, model, renderer, player, limbAngle, limbDistance, delta,
                animationProgress, headYaw, headPitch);
        var motion = StompVisuals.motion(player);
        if (motion == null) return;
        float elapsed = player.age - motion.started + delta;
        float push = motion.phase == Phase.LEAP ? ease(elapsed / EXTEND_TICKS) * (1 - ease((elapsed - 2) / 4)) : 0;
        float tuck = motion.tuck(elapsed);
        if (push + tuck > 0) {
            legs(model, RM_RightLegGeoBoneID, "bipedRightHindLeg", -1, push, tuck);
            legs(model, RM_LeftLegGeoBoneID, "bipedLeftHindLeg", 1, push, tuck);
            var head = model.getCachedGeoBone(RM_HeadGeoBoneID);
            if (head != null) head.setRotX(head.getRotX() + .12f * tuck - .07f * push);
        }
        float age = player.age - motion.fangTick + delta;
        if (age >= 5) return;
        boolean right = player.getMainArm() == Arm.RIGHT;
        var arm = model.getCachedGeoBone(right ? RM_RightArmGeoBoneID : RM_LeftArmGeoBoneID);
        if (arm == null) return;
        float weight = 1 - ease((age - 2) / 3);
        float sweep = sweep(motion.fangIndex, age);
        float yaw = -MathHelper.clamp(headYaw, -65, 65) * MathHelper.RADIANS_PER_DEGREE - sweep;
        float pitch = -1.66f + MathHelper.clamp(headPitch, -76, 76) * MathHelper.RADIANS_PER_DEGREE;
        arm.setRotX(MathHelper.lerp(weight, arm.getRotX(), pitch - .4f * recoil(age)));
        arm.setRotY(MathHelper.lerp(weight, arm.getRotY(), yaw));
        arm.setRotZ(MathHelper.lerp(weight, arm.getRotZ(), right ? -.13f : .13f));
        var body = model.getCachedGeoBone(RM_BodyGeoBoneID);
        if (body != null) body.setRotY(body.getRotY() - sweep * weight * .23f);
    }

    private static void legs(FormModel model, String front, String hind, int side, float push, float tuck) {
        // 前腿向胸前、后腿向腹后折起。蹬伸时将两对腿拉回足底正上方。
        float base = 1 - push - tuck;
        var fore = model.getCachedGeoBone(front);
        if (fore != null) {
            fore.setRotX(base * fore.getRotX() + .09f * push - .94f * tuck);
            fore.setRotZ(base * fore.getRotZ() + side * (.06f * push + .21f * tuck));
        }
        var rear = model.getCachedGeoBone(hind);
        if (rear != null) {
            rear.setRotX(base * rear.getRotX() - .32f * push + .57f * tuck);
            rear.setRotZ(base * rear.getRotZ() + side * (.08f * push + .32f * tuck));
        }
    }

    @Override
    public @Nullable GeoBone processAnimationFirstPerson(@Nullable GeoBone bone, FormRenderer form, FormModel model,
            PlayerEntityRenderer renderer, PlayerEntity player, ModelPart arm, ModelPart sleeve) {
        var hand = super.processAnimationFirstPerson(bone, form, model, renderer, player, arm, sleeve);
        var motion = StompVisuals.motion(player);
        if (motion == null || hand == null || (arm == renderer.getModel().rightArm) != (player.getMainArm() == Arm.RIGHT))
            return hand;
        float age = player.age - motion.fangTick + MinecraftClient.getInstance().getTickDelta();
        if (age < 5) {
            float weight = 1 - ease((age - 2) / 3);
            hand.setRotX(hand.getRotX() - weight * (.13f + .11f * recoil(age)));
            hand.setRotY(hand.getRotY() - weight * .35f * sweep(motion.fangIndex, age));
        }
        return hand;
    }

    private static float recoil(float age) {
        return age >= 2 ? 0 : MathHelper.sin(age * MathHelper.HALF_PI);
    }

    private static float sweep(int index, float age) {
        return (Math.min(4, index + ease(age / 2)) - 2) * 10 * MathHelper.RADIANS_PER_DEGREE;
    }

    static float ease(float value) {
        float t = MathHelper.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
