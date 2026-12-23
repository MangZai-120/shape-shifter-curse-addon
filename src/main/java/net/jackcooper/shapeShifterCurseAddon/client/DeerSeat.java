package net.jackcooper.shapeShifterCurseAddon.client;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import virtuoel.pehkui.util.ScaleUtils;

/** Follow the permanent sika deer's animated back, independent of which player renders first. */
public final class DeerSeat {
    private DeerSeat() {}

    public static Vec3d riderOffset(PlayerEntity rider, AbstractClientPlayerEntity deer, float delta) {
        RiderPose pose = RiderPose.forRider(rider);
        // Distance behind the shoulders in torso pixels. Leave space for the deer's antlers.
        float back = switch (pose) {
            case BOUGH -> 8.4f;
            case BAT, PAWS, OCELOT, AXOLOTL -> 10.5f;
            case WOLF, SPIDER -> 11.5f;
            case DEER, SHEEP, COCOON -> 12.5f;
            default -> 9f;
        };
        // A narrow, nearly level back supports the hips rather than the lower legs.
        float height = switch (pose) {
            case BIPED, BOUGH -> .65f;
            case BAT -> .04f;
            case COCOON -> .11f;
            case AXOLOTL -> .43f;
            case ALLAY -> .48f;
            case OCELOT -> .21f;
            default -> pose.height;
        };
        Vector3f point = backPoint(deer, delta, back);
        // The seated Bough torso is 0.52 blocks behind its render origin. Center it between the leg roots.
        float forward = pose == RiderPose.BOUGH ? -.52f : pose.forward;
        point.z -= forward * ScaleUtils.getModelWidthScale(rider, delta);
        point.y -= height * ScaleUtils.getModelHeightScale(rider, delta);
        float yaw = MathHelper.lerpAngleDegrees(delta, deer.prevBodyYaw, deer.bodyYaw);
        point.rotateY(-yaw * MathHelper.RADIANS_PER_DEGREE);
        return deer.getLerpedPos(delta).subtract(rider.getLerpedPos(delta)).add(point.x, point.y, point.z);
    }

    private static Vector3f backPoint(AbstractClientPlayerEntity deer, float delta, float back) {
        var stack = PlayerAnimationAccess.getPlayerAnimLayer(deer);
        stack.setupAnim(delta);
        Vec3f root = stack.get3DTransform("body", TransformType.POSITION, delta, Vec3f.ZERO);
        Vec3f rotation = stack.get3DTransform("body", TransformType.ROTATION, delta, Vec3f.ZERO);
        Vec3f pivot = stack.get3DTransform("torso", TransformType.POSITION, delta, Vec3f.ZERO);
        Vec3f torso = stack.get3DTransform("torso", TransformType.ROTATION, delta, Vec3f.ZERO);
        // All four deer cancel vanilla player scaling. SSC maps torso to bipedBody, with the back at Z=-3.
        float pixel = 1f / 16;
        float width = ScaleUtils.getModelWidthScale(deer, delta);
        // PlayerAnimator rotates the whole player around Y=0.7 after the model-space torso transform.
        return new Vector3f(0, -back, -3)
                .rotateX(torso.getX()).rotateY(torso.getY()).rotateZ(torso.getZ())
                .add(pivot.getX(), -pivot.getY(), -pivot.getZ()).mul(-pixel, pixel, -pixel)
                .add(0, 1.501f - .7f, 0)
                .rotateX(rotation.getX()).rotateY(rotation.getY()).rotateZ(rotation.getZ())
                .add(root.getX(), root.getY() + .7f, root.getZ())
                .mul(-width, ScaleUtils.getModelHeightScale(deer, delta), -width);
    }
}
