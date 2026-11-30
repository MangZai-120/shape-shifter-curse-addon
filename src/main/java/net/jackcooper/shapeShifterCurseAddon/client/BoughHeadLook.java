package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

/** Adds eye direction to the authored neck and skull in the model's forward/up frame. */
final class BoughHeadLook {
    static final class State {
        private float yaw, pitch, lastTime = Float.NaN;
        private final Vector3f neckAngles = new Vector3f(), headAngles = new Vector3f(), neckPosition = new Vector3f();

        private void sample(PlayerEntity player, float delta, float pitchFraction) {
            float body = LongNeckRenderUtils.lerpAngle(delta, player.prevBodyYaw, player.bodyYaw);
            // A remote player's head is synchronized separately from its movement yaw.
            float eye = player.isMainPlayer() ? player.getYaw(delta)
                    : LongNeckRenderUtils.lerpAngle(delta, player.prevHeadYaw, player.headYaw);
            float targetYaw = MathHelper.wrapDegrees(eye - body);
            float targetPitch = player.getPitch(delta) * pitchFraction;
            float now = player.age + delta;
            float elapsed = now - lastTime;
            if (!Float.isFinite(elapsed) || elapsed < 0 || elapsed > 10f) {
                yaw = targetYaw;
                pitch = targetPitch;
            } else if (elapsed > 0) {
                float dt = Math.min(1f, elapsed);
                yaw = LongNeckRenderUtils.lerpAngleAwayFrom(.45f * dt, yaw, targetYaw, 180f);
                pitch = MathHelper.lerp(.35f * dt, pitch, targetPitch);
            }
            if (!Float.isFinite(yaw)) yaw = 0;
            if (!Float.isFinite(pitch)) pitch = 0;
            lastTime = now;
        }
    }

    private final GeoBone neck, head;
    private final GeoBone[] ancestors;
    private final Quaternionf parent = new Quaternionf(), neckFrame = new Quaternionf();
    private final Quaternionf neckTurn = new Quaternionf(), headTurn = new Quaternionf(), local = new Quaternionf();
    private final Matrix3f rotation = new Matrix3f();
    private final Vector3f collarOffset = new Vector3f();

    BoughHeadLook(GeoBone neck, GeoBone head) {
        this.neck = neck;
        this.head = head;
        int count = 0;
        for (GeoBone b = neck; b != null && b.getParent() != null; b = b.getParent()) count++;
        ancestors = new GeoBone[count];
        GeoBone b = neck;
        while (count > 0) ancestors[--count] = b = b.getParent();
    }

    void apply(State state, PlayerEntity player, float delta, String gait, boolean feral, float pitchFraction, float weight) {
        if (head == null || neck == null || head.getParent() != neck) return;
        state.sample(player, delta, pitchFraction);
        boolean falling = gait.equals("jump_fall");
        boolean climbing = gait.equals("climb") || gait.equals("climb_idle");
        boolean low = feral || falling || gait.equals("elytra_glide") || gait.equals("float") || gait.equals("swim");
        // The raised arms in the climbing clip and the steep fall pose leave less room for the head.
        if (climbing) weight *= .65f;
        if (falling) weight *= .30f;
        float maxYaw = low ? 21f : 30f;
        float maxPitch = state.pitch < 0f ? (low ? 11f : 14f) : (low ? 25f : 31f);
        float yaw = MathHelper.clamp(state.yaw, -maxYaw, maxYaw);
        float pitch = MathHelper.clamp(state.pitch, -maxPitch, maxPitch);
        // At diagonal extremes, leave clearance between the wide skull and the shoulder leaves.
        float radius2 = yaw * yaw / (maxYaw * maxYaw) + pitch * pitch / (maxPitch * maxPitch);
        float amount = radius2 > 1f ? weight / MathHelper.sqrt(radius2) : weight;
        yaw *= amount;
        pitch *= amount;
        state.neckPosition.set(neck.getPosX(), neck.getPosY(), neck.getPosZ());
        if (yaw == 0f && pitch == 0f) {
            state.neckAngles.set(neck.getRotX(), neck.getRotY(), neck.getRotZ());
            state.headAngles.set(head.getRotX(), head.getRotY(), head.getRotZ());
            return;
        }
        parent.identity();
        for (GeoBone b : ancestors) parent.rotateZYX(b.getRotZ(), b.getRotY(), b.getRotX());
        // The collar and leaf crown belong to the chest. Reach forward while turning away
        // from the collar, tapering the reach again when the muzzle points down.
        float side = yaw / maxYaw, up = Math.min(pitch, 0f) / maxPitch;
        float reach = MathHelper.sqrt(side * side + up * up) * (1f - .8f * Math.max(pitch, 0f) / maxPitch);
        if (falling) reach *= .5f;
        float lift = low ? .75f : .65f;
        collarOffset.set(0, (climbing ? 3f : lift) * reach, (climbing ? lift : 3f) * reach);
        parent.transformInverse(collarOffset);
        state.neckPosition.add(-collarOffset.x, collarOffset.y, collarOffset.z);
        yaw *= -MathHelper.RADIANS_PER_DEGREE;
        pitch *= MathHelper.RADIANS_PER_DEGREE;
        neckFrame.set(parent).rotateZYX(neck.getRotZ(), neck.getRotY(), neck.getRotX());
        neckTurn.rotationY(yaw * .42f).rotateX(pitch * .35f);
        headTurn.rotationY(yaw).rotateX(pitch);
        parent.conjugate(local).mul(neckTurn).mul(neckFrame);
        readJointAngles(state.neckAngles);
        // The child inherits the neck turn. Apply only the remainder, including at diagonal angles.
        neckTurn.mul(neckFrame, local).conjugate().mul(headTurn).mul(neckFrame)
                .rotateZYX(head.getRotZ(), head.getRotY(), head.getRotX());
        readJointAngles(state.headAngles);
        restore(state);
    }

    private void readJointAngles(Vector3f out) {
        // Matrix decomposition retains the inverted binding frames in the JOML shipped by 1.20.1.
        local.normalize().get(rotation);
        double horizontal = Math.hypot(rotation.m00(), rotation.m01());
        double cosZ = horizontal > 1e-6 ? rotation.m00() / horizontal : 1;
        double sinZ = horizontal > 1e-6 ? rotation.m01() / horizontal : 0;
        // Undo Z first so extracting X still has unit-length inputs when Y approaches +/-90°.
        out.set((float) Math.atan2(sinZ * rotation.m20() - cosZ * rotation.m21(),
                        cosZ * rotation.m11() - sinZ * rotation.m10()),
                (float) Math.atan2(-rotation.m02(), horizontal), (float) Math.atan2(sinZ, cosZ));
    }

    void restore(State state) {
        if (head == null || neck == null || head.getParent() != neck) return;
        neck.updatePosition(state.neckPosition.x, state.neckPosition.y, state.neckPosition.z);
        neck.updateRotation(state.neckAngles.x, state.neckAngles.y, state.neckAngles.z);
        head.updateRotation(state.headAngles.x, state.headAngles.y, state.headAngles.z);
    }
}
