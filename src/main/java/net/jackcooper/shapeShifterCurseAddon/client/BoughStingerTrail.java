package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import virtuoel.pehkui.util.ScaleUtils;

/** A ribbon swept out by the terminal blade during the forward stroke of its authored clip. */
final class BoughStingerTrail {
    private static final Identifier MODEL = new Identifier("ssc_addon", "geo/form_bough.geo.json");
    private static final float STEP = 1f / 160f;
    private static final float AFTERIMAGE = .15f;
    private static final Matrix4f VIEW_INVERSE = new Matrix4f();
    private static boolean viewInverted;
    private static boolean inWorld;
    private static BakedGeoModel fallbackModel;
    private static String[] fallbackNames;
    private static BoughTailAim fallbackRig;

    final BoughAction action;
    private final float start, pitch, from;
    private float until;
    private final Edge[] samples;
    private int count;
    private Edge endpoint, renderedHead;
    private float headStamp = Float.NaN;
    private BoughTailAim rig;
    private BoughClips.Clip gait;
    private float gaitStart, gaitRate, rootStamp = Float.NaN;
    private final Matrix4f root = new Matrix4f();
    private final Vector3f tip = new Vector3f(), base = new Vector3f();

    private record Edge(Vec3d tip, Vec3d base) {}

    static void register() {
        WorldRenderEvents.BEFORE_ENTITIES.register(ctx -> {
            VIEW_INVERSE.set(ctx.matrixStack().peek().getPositionMatrix());
            viewInverted = false;
            inWorld = true;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> inWorld = false);
    }

    BoughStingerTrail(BoughAction action, float start, float pitch) {
        this.action = action;
        this.start = start;
        this.pitch = pitch;
        boolean thrust = action == BoughAction.THRUST;
        from = thrust ? .225f : .36f;
        until = thrust ? .335f : .477f;
        samples = new Edge[(int)Math.ceil((until - from) / STEP) + 1];
    }

    void setPose(BoughTailAim renderedRig, BoughClips.Clip gait, boolean fullBody, float gaitStart, float gaitRate) {
        if (renderedRig != null) rig = renderedRig;
        this.gait = fullBody ? null : gait;
        this.gaitStart = gaitStart;
        this.gaitRate = gaitRate;
    }

    void captureRoot(MatrixStack matrices, PlayerEntity player, float delta) {
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        if (!inWorld || camera.getFocusedEntity() == player && !camera.isThirdPerson()) return;
        if (!viewInverted) {
            VIEW_INVERSE.invertAffine();
            viewInverted = true;
        }
        // Remove the world view transform, retain the actual rendered entity rotation and scale.
        Vec3d offset = camera.getPos().subtract(player.getLerpedPos(delta));
        root.set(VIEW_INVERSE).mul(matrices.peek().getPositionMatrix()).translate(.5f, .51f, .5f);
        root.setTranslation((float)(root.m30() + offset.x), (float)(root.m31() + offset.y), (float)(root.m32() + offset.z));
        rootStamp = player.age + delta;
    }

    void stop(float now) {
        until = Math.min(until, (now - start) / 20f);
    }

    void captureBlade(BoughTailAim currentRig, PlayerEntity player, float delta) {
        float now = player.age + delta;
        float seconds = (now - start) / 20f;
        if (!inWorld || rootStamp != now || seconds < from || seconds > until) return;
        currentRig.renderedBlade(root, tip, base);
        renderedHead = worldEdge(player, delta);
        headStamp = now;
    }

    boolean finished(float now) {
        return (now - start) / 20f >= until + AFTERIMAGE;
    }

    private static BoughTailAim unrenderedRig() {
        var model = GeckoLibCache.getBakedModels().get(MODEL);
        var names = BoughClips.INSTANCE.bones;
        if (model != fallbackModel || names != fallbackNames) {
            fallbackModel = model;
            fallbackNames = names;
            fallbackRig = model == null ? null : model.getBone("tail_6").map(b -> new BoughTailAim(b, names)).orElse(null);
        }
        return fallbackRig;
    }

    private Edge sample(PlayerEntity p, BoughClips.Clip strike, float seconds, float delta) {
        float gaitSeconds = Math.max(0, (start - gaitStart) / 20f + seconds) * gaitRate;
        rig.sampleBlade(p, delta, seconds, action, pitch, strike, gait, gaitSeconds, root, tip, base);
        return worldEdge(p, delta);
    }

    private Edge worldEdge(PlayerEntity p, float delta) {
        Vec3d pos = p.getLerpedPos(delta);
        Vec3d eye = pos.add(0, p.getEyeHeight(p.getPose()), 0);
        return new Edge(clip(p, eye, pos.add(tip.x, tip.y, tip.z)), clip(p, eye, pos.add(base.x, base.y, base.z)));
    }

    private static Vec3d clip(PlayerEntity p, Vec3d eye, Vec3d point) {
        var hit = p.getWorld().raycast(new RaycastContext(eye, point, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? point : eye.lerp(hit.getPos(), .995);
    }

    void draw(BoughBladeParticle particle, VertexConsumer out, Camera camera, PlayerEntity player, float delta) {
        float now = player.age + delta;
        float seconds = (now - start) / 20f;
        if (seconds <= from || until <= from || finished(now)) return;
        if (rootStamp != now) {
            // Vanilla first person can omit the entity render entirely. Use its third-person body frame.
            BoughAnimation.prepareUnrenderedTrail(player, this, delta);
            if (until <= from || finished(now)) return;
            float yaw = MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw);
            float width = .9375f * ScaleUtils.getModelWidthScale(player, delta);
            float height = .9375f * ScaleUtils.getModelHeightScale(player, delta);
            root.rotationY(-yaw * MathHelper.RADIANS_PER_DEGREE).scale(width, height, width).translate(0, .001f, 0);
        }
        String[] tracks = BoughClips.INSTANCE.bones;
        if (rig == null || !rig.canTrace(tracks)) rig = unrenderedRig();
        var strike = BoughClips.INSTANCE.get(action.clip);
        if (rig == null || !rig.canTrace(tracks) || strike == null) return;
        float end = Math.min(until, seconds);
        while (count < samples.length && from + count * STEP <= end) {
            float time = from + count * STEP;
            samples[count++] = sample(player, strike, time, MathHelper.clamp(delta - (seconds - time) * 20f, 0, 1));
        }
        if (count == 0) return;
        // Freeze the endpoint during the fade, including when the actor starts moving away.
        if (end == until && endpoint == null) {
            endpoint = sample(player, strike, until, MathHelper.clamp(delta - (seconds - until) * 20f, 0, 1));
        }
        Edge head = end == until ? endpoint : headStamp == now ? renderedHead : sample(player, strike, end, delta);
        float tail = Math.max(from, seconds - AFTERIMAGE);
        float fade = MathHelper.clamp(1f - (seconds - end) / AFTERIMAGE, 0f, 1f);
        particle.opacity(fade);
        int first = MathHelper.clamp((int)((tail - from) / STEP), 0, count - 1);
        Edge a = samples[first];
        float previous = 0;
        for (int i = first + 1; i <= count; i++) {
            Edge b = i == count ? head : samples[i];
            float u = i == count ? 1f : MathHelper.clamp((from + i * STEP - tail) / Math.max(STEP, end - tail), 0, 1);
            if (a != b && a.tip.squaredDistanceTo(b.tip) > 1e-10) {
                Vec3d ato = a.tip.subtract(camera.getPos()), bto = b.tip.subtract(camera.getPos());
                if (action == BoughAction.THRUST) {
                    Vec3d across = b.tip.subtract(a.tip).crossProduct(bto).normalize();
                    if (across.lengthSquared() < .5) across = new Vec3d(new Vector3f(1, 0, 0).rotate(camera.getRotation()));
                    Vec3d wa = across.multiply(.095 * Math.sin(Math.PI * previous));
                    Vec3d wb = across.multiply(.095 * Math.sin(Math.PI * u));
                    particle.quad(out, ato.add(wa), bto.add(wb), bto.subtract(wb), ato.subtract(wa), previous, u);
                } else {
                    // Keep a lit edge on the blade itself. Taper only the trailing end of the ribbon.
                    Vec3d ai = a.tip.lerp(a.base, .48 * Math.min(1f, previous * 3f)).subtract(camera.getPos());
                    Vec3d bi = b.tip.lerp(b.base, .48 * Math.min(1f, u * 3f)).subtract(camera.getPos());
                    particle.quad(out, ato, bto, bi, ai, previous, u);
                }
            }
            a = b;
            previous = u;
        }
    }
}
