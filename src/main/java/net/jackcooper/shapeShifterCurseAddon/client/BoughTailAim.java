package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

final class BoughTailAim {
    private final GeoBone[] chain;
    private final String[] trackNames;
    private final int[] offsets;
    private final int tailStart;
    private final float[] jointAngles;
    private final Quaternionf parent = new Quaternionf(), local = new Quaternionf(), steered = new Quaternionf();
    private final Matrix3f rotation = new Matrix3f();
    private final Vector3f axis = new Vector3f(), angles = new Vector3f();
    private final Vector3f bladeRoot = new Vector3f(), bladeTip = new Vector3f();
    private final Quaternionf parryBladeRoll = new Quaternionf();
    private final Matrix4f boneMatrix = new Matrix4f();
    private final Matrix3f boneNormal = new Matrix3f();
    private final MatrixStack renderedBones = new MatrixStack();
    private final float[] trailPose;
    private final BoughJumpPose jumpPose;
    private final BoughParryRig parry;

    BoughTailAim(GeoBone tip, String[] names) {
        trackNames = names;
        var ancestors = new ArrayList<GeoBone>();
        for (GeoBone b = tip; b != null; b = b.getParent()) ancestors.add(b);
        Collections.reverse(ancestors);
        chain = ancestors.toArray(GeoBone[]::new);
        offsets = new int[chain.length];
        var tracks = Arrays.asList(names);
        int root = chain.length;
        for (int i = 0; i < chain.length; i++) {
            chain[i].saveInitialSnapshot();
            offsets[i] = tracks.indexOf(chain[i].getName()) * BoughClips.STRIDE;
            if (chain[i].getName().equals("tail_1")) root = i;
        }
        tailStart = root;
        jointAngles = new float[chain.length - tailStart];
        trailPose = new float[names.length * BoughClips.STRIDE];
        jumpPose = new BoughJumpPose(names);
        if (tip != null) {
            bladeRoot.set(tip.getPivotX(), tip.getPivotY(), tip.getPivotZ()).div(16f);
            bladeTip.set(bladeRoot);
            // The distal corner belongs to a rotated flat cube, well beyond the final joint's pivot.
            MatrixStack stack = new MatrixStack();
            Vector3f v = new Vector3f();
            for (var cube : tip.getCubes()) {
                stack.push();
                RenderUtils.translateToPivotPoint(stack, cube);
                RenderUtils.rotateMatrixAroundCube(stack, cube);
                RenderUtils.translateAwayFromPivotPoint(stack, cube);
                for (var quad : cube.quads()) {
                    if (quad == null) continue;
                    for (var vertex : quad.vertices()) {
                        stack.peek().getPositionMatrix().transformPosition(v.set(vertex.position()));
                        if (v.distanceSquared(bladeRoot) > bladeTip.distanceSquared(bladeRoot)) bladeTip.set(v);
                    }
                }
                stack.pop();
            }
        }
        if (bladeTip.distanceSquared(bladeRoot) > 1e-8f) {
            // Present the flat cutting face to the owner. Rotating along the blade fixes both its socket and contact tip.
            parryBladeRoll.rotationAxis(55f * MathHelper.RADIANS_PER_DEGREE, axis.set(bladeTip).sub(bladeRoot).normalize());
        }
        parry = new BoughParryRig(chain, offsets, tailStart, bladeTip);
    }

    void fitParry(float[] pose, BoughClips.Clip clip, BoughParryVisual stroke, float ticks) {
        parry.fit(pose, trailPose, clip, stroke, ticks);
    }

    boolean canTrace(String[] names) {
        return trackNames == names && bladeTip.distanceSquared(bladeRoot) > 1e-8f;
    }

    void renderedBlade(Matrix4f root, Vector3f tip, Vector3f base) {
        renderedBones.push();
        renderedBones.peek().getPositionMatrix().set(root);
        for (GeoBone bone : chain) RenderUtils.prepMatrixForBone(renderedBones, bone);
        var transform = renderedBones.peek().getPositionMatrix();
        transform.transformPosition(bladeTip, tip);
        transform.transformPosition(bladeRoot, base);
        renderedBones.pop();
    }

    void sampleBlade(PlayerEntity player, float delta, float seconds, BoughAction action, float pitch,
                     BoughClips.Clip strike, BoughClips.Clip gait, float gaitSeconds,
                     BoughJumpMotion jump, float sampleTime, Matrix4f root, Vector3f tip, Vector3f base) {
        sampleTracks(strike, seconds, gait, gaitSeconds);
        if (gait != null) jump.overlay(jumpPose, trailPose, sampleTime, true);
        apply(player, delta, seconds, action, pitch, trailPose, trailPose);
        sampleBlade(root, tip, base);
    }

    void sampleFirstPersonBlade(BoughClips.Clip strike, float seconds, Matrix4f root, Vector3f tip, Vector3f base) {
        sampleTracks(strike, seconds, null, 0);
        sampleBlade(root, tip, base);
    }

    private void sampleTracks(BoughClips.Clip strike, float seconds, BoughClips.Clip gait, float gaitSeconds) {
        for (int i = 0; i < chain.length; i++) {
            if (offsets[i] < 0) continue;
            if (i < tailStart && gait != null) gait.sampleBone(offsets[i], gaitSeconds, trailPose);
            else strike.sampleBone(offsets[i], seconds, trailPose);
        }
    }

    private void sampleBlade(Matrix4f root, Vector3f tip, Vector3f base) {
        boneMatrix.set(root);
        for (int i = 0; i < chain.length; i++) transformBone(i, trailPose);
        boneMatrix.transformPosition(bladeTip, tip);
        boneMatrix.transformPosition(bladeRoot, base);
    }

    void drawFirstPerson(BoughClips.Clip strike, float seconds, Matrix4f root, FormRenderer renderer,
                         MatrixStack matrices, VertexConsumer buffer, int light, int overlay) {
        sampleTracks(strike, seconds, null, 0);
        drawTail(trailPose, root, renderer, matrices, buffer, light, overlay, false);
    }

    void drawTail(float[] pose, Matrix4f root, FormRenderer renderer, MatrixStack matrices, VertexConsumer buffer,
                  int light, int overlay, boolean parrying) {
        boneMatrix.set(root);
        for (int i = 0; i < chain.length; i++) {
            transformBone(i, pose);
            if (i < tailStart) continue;
            if (parrying && i == chain.length - 1) {
                boneMatrix.translate(bladeRoot).rotate(parryBladeRoll).translate(-bladeRoot.x, -bladeRoot.y, -bladeRoot.z);
            }
            matrices.push();
            matrices.multiplyPositionMatrix(boneMatrix);
            matrices.peek().getNormalMatrix().mul(boneMatrix.normal(boneNormal));
            renderer.renderCubesOfBone(matrices, chain[i], buffer, light, overlay, 1f, 1f, 1f, 1f);
            matrices.pop();
        }
    }

    private void transformBone(int i, float[] pose) {
        GeoBone b = chain[i];
        var bind = b.getInitialSnapshot();
        int o = offsets[i];
        float x = bind.getRotX(), y = bind.getRotY(), z = bind.getRotZ();
        if (o >= 0) {
            x -= pose[o] * MathHelper.RADIANS_PER_DEGREE;
            y -= pose[o + 1] * MathHelper.RADIANS_PER_DEGREE;
            z += pose[o + 2] * MathHelper.RADIANS_PER_DEGREE;
            boneMatrix.translate(-pose[o + 3] / 16, pose[o + 4] / 16, pose[o + 5] / 16);
        }
        float px = b.getPivotX() / 16, py = b.getPivotY() / 16, pz = b.getPivotZ() / 16;
        boneMatrix.translate(px, py, pz).rotateZYX(z, y, x);
        if (o >= 0) boneMatrix.scale(pose[o + 6], pose[o + 7], pose[o + 8]);
        boneMatrix.translate(-px, -py, -pz);
    }

    void apply(PlayerEntity player, float delta, float seconds, BoughAction action, float sweepPitch, float[] body, float[] tail) {
        if (tailStart == chain.length) return;
        boolean thrust = action == BoughAction.THRUST;
        float strength = smooth(seconds / .22f) * (1f - smooth((seconds - (thrust ? .36f : .50f)) / .27f));
        if (strength <= 0) return;
        float angle;
        if (thrust) {
            float bodyYaw = MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw);
            float lookYaw = player == MinecraftClient.getInstance().player ? player.getYaw()
                    : MathHelper.lerpAngleDegrees(delta, player.prevHeadYaw, player.headYaw);
            float pitch = player == MinecraftClient.getInstance().player ? player.getPitch() : player.getPitch(delta);
            var aim = BoughTailStrike.direction(0, lookYaw - bodyYaw, pitch);
            angle = (float) Math.acos(MathHelper.clamp(aim.z, -1, 1)) * strength;
            axis.set((float) -aim.y, (float) aim.x, 0);
        } else {
            angle = sweepPitch * MathHelper.RADIANS_PER_DEGREE * strength;
            axis.set(1, 0, 0);
        }
        if (Math.abs(angle) < 1e-5f) return;
        axis.normalize();
        int count = jointAngles.length;
        float weightSum = count * (count + 1) / 2f;
        // Pitch the authored sweep as one piece at the tail root. The thrust steers along the chain.
        int active = thrust ? count : 1;
        for (int j = 0; j < active; j++) jointAngles[j] = thrust ? angle * ((j + 1) / weightSum) : angle;
        rotateTail(body, tail, active);
    }

    void followTurn(BoughTailTurn turn, float delta, float[] pose) {
        boolean turning = false;
        for (int j = 0; j < jointAngles.length; j++) {
            jointAngles[j] = turn.jointDegrees(j, delta) * MathHelper.RADIANS_PER_DEGREE;
            turning |= jointAngles[j] != 0f;
        }
        if (!turning) return;
        // Minecraft's body yaw rotates clockwise about model-up. Counter-rotate
        // the segments in that plane, including when their authored local axes are tilted.
        axis.set(0, 1, 0);
        rotateTail(pose, pose, jointAngles.length);
    }

    private void rotateTail(float[] body, float[] tail, int active) {
        parent.identity();
        for (int i = 0; i < tailStart + active; i++) {
            int offset = offsets[i];
            float[] pose = i < tailStart ? body : tail;
            var bind = chain[i].getInitialSnapshot();
            float x = bind.getRotX(), y = bind.getRotY(), z = bind.getRotZ();
            if (offset >= 0) {
                x -= pose[offset] * MathHelper.RADIANS_PER_DEGREE;
                y -= pose[offset + 1] * MathHelper.RADIANS_PER_DEGREE;
                z += pose[offset + 2] * MathHelper.RADIANS_PER_DEGREE;
            }
            local.rotationZYX(z, y, x);
            if (i >= tailStart && offset >= 0 && jointAngles[i - tailStart] != 0f) {
                // Express this segment's share of the model-space turn in its authored parent frame.
                parent.conjugate(steered).rotateAxis(jointAngles[i - tailStart], axis).mul(parent).mul(local).normalize().get(rotation);
                angles.set((float) Math.atan2(rotation.m12(), rotation.m22()),
                        (float) Math.atan2(-rotation.m02(), Math.hypot(rotation.m00(), rotation.m01())),
                        (float) Math.atan2(rotation.m01(), rotation.m00()));
                // Choose the equivalent Euler representation nearest the keyframe at gimbal crossings.
                if (distance(angles.x, x) + distance(angles.y, y) + distance(angles.z, z)
                        > distance(angles.x + MathHelper.PI, x) + distance(MathHelper.PI - angles.y, y) + distance(angles.z + MathHelper.PI, z)) {
                    angles.set(angles.x + MathHelper.PI, MathHelper.PI - angles.y, angles.z + MathHelper.PI);
                }
                pose[offset] -= MathHelper.wrapDegrees((angles.x - x) * MathHelper.DEGREES_PER_RADIAN);
                pose[offset + 1] -= MathHelper.wrapDegrees((angles.y - y) * MathHelper.DEGREES_PER_RADIAN);
                pose[offset + 2] += MathHelper.wrapDegrees((angles.z - z) * MathHelper.DEGREES_PER_RADIAN);
            }
            parent.mul(local);
        }
    }

    private static float distance(float a, float b) {
        return Math.abs(MathHelper.wrapDegrees((a - b) * MathHelper.DEGREES_PER_RADIAN));
    }

    private static float smooth(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
