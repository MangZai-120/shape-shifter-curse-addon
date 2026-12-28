package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** A local rear view for the swim home. The player remains the camera entity and keeps mouse control. */
public final class OrcafisHomeCamera {
    private static final int PULL_BACK = 20, RETURN = 14;
    private static final double DISTANCE = 13;
    private static OrcafisHomeCamera active;

    private final ClientPlayerEntity player;
    private final OrcafisEntity mother;
    private final Perspective previous;
    private final float heading, initialBodyYaw;
    private Vec3d eye, lastOffset, offset;
    private float pitchOffset, requestedTurn, appliedTurn, arc;
    private boolean aligned, facingHome, returning;
    private double transitionStart;
    private int duration;
    private View from;

    private OrcafisHomeCamera(MinecraftClient client, OrcafisEntity mother, BlockPos home) {
        player = client.player;
        this.mother = mother;
        previous = client.options.getPerspective();
        initialBodyYaw = player.bodyYaw;
        Vec3d direction = Vec3d.ofBottomCenter(home).subtract(mother.getPos());
        heading = direction.horizontalLengthSquared() < 1 ? player.getYaw()
                : (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        lastOffset = offset = framing();
        begin(client, false);
    }

    public static void start(MinecraftClient client, OrcafisEntity mother, BlockPos home) {
        if (client.player == null || client.getCameraEntity() != client.player || mother.getWorld() != client.world) return;
        if (active != null && !active.returning && active.player == client.player && active.mother == mother) return;
        clear(client);
        active = new OrcafisHomeCamera(client, mother, home);
    }

    public static void stop(MinecraftClient client) {
        if (active != null && !active.returning) active.begin(client, true);
    }

    private void begin(MinecraftClient client, boolean exit) {
        float delta = client.getTickDelta();
        eye = player.getCameraPosVec(delta);
        // Save the actual view before switching modes. Shoulder offsets, front view and
        // a partly completed pan all have different positions relative to the same eye.
        from = View.read(client.gameRenderer.getCamera(), eye);
        returning = exit;
        duration = exit ? (previous == Perspective.THIRD_PERSON_FRONT ? PULL_BACK : RETURN) : PULL_BACK;
        transitionStart = player.age + (double)delta;
        arc = exit ? 0 : MathHelper.wrapDegrees(heading - from.yaw);
        client.options.setPerspective(exit ? previous : Perspective.THIRD_PERSON_BACK);
    }

    public static void clear(MinecraftClient client) {
        if (active == null) return;
        client.options.setPerspective(active.previous);
        active = null;
    }

    public static void tick(MinecraftClient client) {
        OrcafisHomeCamera view = active;
        if (view == null) return;
        if (view.player != client.player || client.world != view.mother.getWorld()
                || client.getCameraEntity() != view.player || !view.player.isAlive() || view.player.isSpectator()
                || !OrcafisBabyForm.is(view.player) || view.returning && view.progress(0) >= 1) {
            clear(client);
            return;
        }
        if (!view.mother.isAlive() || view.mother.isDowned()) stop(client);
        if (view.returning) return;
        if (client.options.getPerspective() != Perspective.THIRD_PERSON_BACK)
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        view.lastOffset = view.offset;
        view.offset = view.offset.lerp(view.framing(), .24);
        view.faceHome();
    }

    private void faceHome() {
        if (!aligned || facingHome) return;
        // Use the same turn as mouse-look. An independent third-person camera can consume
        // this itself. The player remains free to look around during and after the pan.
        float t = progress(0);
        float next = requestedTurn * t;
        if (next != appliedTurn) player.changeLookDirection((next - appliedTurn) / .15, 0);
        // With a front-facing camera the body can initially face the viewer. Turn it
        // towards the return route independently of where the mouse is pointing.
        player.setBodyYaw(MathHelper.lerpAngleDegrees(t, initialBodyYaw, heading));
        facingHome = t >= 1;
        appliedTurn = next;
    }

    private Vec3d framing() {
        Vec3d delta = mother.getPos().add(0, 2.7, 0).subtract(player.getEyePos());
        double share = 2.25 / Math.max(5, delta.horizontalLength());
        return new Vec3d(delta.x * share, MathHelper.clamp(delta.y * .45, -.6, 1.2), delta.z * share);
    }

    private float progress(float delta) {
        return BoughTransformView.ease((float)(player.age + (double)delta - transitionStart), 0, duration);
    }

    public static boolean watching(Entity focus) {
        return active != null && active.player == focus;
    }

    public static void captureEye(Vec3d position) {
        active.eye = position;
    }

    // Decompose the camera offset along its view axis so a turn travels around the calf.
    private record View(float yaw, float pitch, Vec3d centre, double distance) {
        static View read(Camera camera, Vec3d eye) {
            Vec3d offset = camera.getPos().subtract(eye);
            Vec3d look = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());
            double distance = -offset.dotProduct(look);
            return new View(camera.getYaw(), camera.getPitch(), offset.add(look.multiply(distance)), distance);
        }
    }

    public record Shot(Vec3d eye, Vec3d offset, float yaw, float pitch, boolean fromFirstPerson) {}

    public static Shot camera(Camera camera, float delta) {
        return active.frame(camera, delta);
    }

    private Shot frame(Camera camera, float delta) {
        float t = progress(delta);
        if (!aligned && !returning) {
            requestedTurn = MathHelper.wrapDegrees(heading - camera.getYaw());
            pitchOffset = 15 - camera.getPitch();
            aligned = true;
        }
        // On exit the original camera is already live. Blend to its real position, including
        // any zoom and collision correction, so removing our overlay cannot snap the view.
        View target = returning ? View.read(camera, eye)
                : new View(camera.getYaw() + requestedTurn - appliedTurn,
                        MathHelper.clamp(camera.getPitch() + pitchOffset, -89, 89), lastOffset.lerp(offset, delta), DISTANCE);
        arc += MathHelper.wrapDegrees(target.yaw - from.yaw - arc);
        float yaw = from.yaw + t * arc;
        float pitch = MathHelper.lerp(t, from.pitch, target.pitch);
        Vec3d centre = from.centre.lerp(target.centre, t);
        Vec3d ray = centre.subtract(Vec3d.fromPolar(pitch, yaw).multiply(MathHelper.lerp(t, from.distance, target.distance)));
        return new Shot(eye, ray, yaw, pitch, previous == Perspective.FIRST_PERSON);
    }
}
