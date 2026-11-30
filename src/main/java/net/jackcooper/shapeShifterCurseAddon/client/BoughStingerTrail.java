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
    private static final Matrix4f MODEL_SPACE = new Matrix4f();
    private static boolean viewInverted;
    private static boolean inWorld;
    private static BakedGeoModel fallbackModel;
    private static String[] fallbackNames;
    private static BoughTailAim fallbackRig;

    final BoughAction action;
    BoughBladeParticle localBlade;
    private final float start, pitch, from;
    private float until;
    private final Edge[] samples;
    private int count;
    private Edge endpoint, renderedHead;
    private boolean firstPerson;
    private float headStamp = Float.NaN;
    private BoughTailAim rig;
    private BoughClips.Clip gait;
    private BoughJumpMotion jump;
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
        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            inWorld = false;
            BoughAnimation.drawLocalTail(ctx);
        });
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

    void setPose(BoughTailAim renderedRig, BoughClips.Clip gait, boolean fullBody, float gaitStart, float gaitRate, BoughJumpMotion jump) {
        if (renderedRig != null) rig = renderedRig;
        this.gait = fullBody ? null : gait;
        this.gaitStart = gaitStart;
        this.gaitRate = gaitRate;
        this.jump = jump;
    }

    void captureRoot(MatrixStack matrices, PlayerEntity player, float delta) {
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        if (camera.getFocusedEntity() == player && !camera.isThirdPerson()) return;
        if (modelRoot(root, matrices, player, delta)) rootStamp = player.age + delta;
    }

    static boolean modelRoot(Matrix4f result, MatrixStack matrices, PlayerEntity player, float delta) {
        if (!inWorld) return false;
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        if (!viewInverted) {
            VIEW_INVERSE.invertAffine();
            viewInverted = true;
        }
        // Remove the world view transform, retain the actual rendered entity rotation and scale.
        Vec3d offset = camera.getPos().subtract(player.getLerpedPos(delta));
        result.set(VIEW_INVERSE).mul(matrices.peek().getPositionMatrix()).translate(.5f, .51f, .5f);
        result.setTranslation((float)(result.m30() + offset.x), (float)(result.m31() + offset.y), (float)(result.m32() + offset.z));
        return true;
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

    static BoughTailAim unrenderedRig() {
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
        if (firstPerson) {
            // Preserve the blade's path relative to the wielder as the camera advances or turns.
            rig.sampleFirstPersonBlade(strike, seconds, MODEL_SPACE, tip, base);
            return new Edge(new Vec3d(tip.x, tip.y, tip.z), new Vec3d(base.x, base.y, base.z));
        }
        float sampleTime = start + seconds * 20f;
        float gaitClock = jump == null ? sampleTime : jump.clock(sampleTime);
        float gaitSeconds = Math.max(0, gaitClock - gaitStart) * gaitRate / 20f;
        rig.sampleBlade(p, delta, seconds, action, pitch, strike, gait, gaitSeconds, jump, sampleTime, root, tip, base);
        return worldEdge(p, delta);
    }

    private Vec3d cameraRelative(Vec3d point, Vec3d cameraPos) {
        if (!firstPerson) return point.subtract(cameraPos);
        root.transformPosition((float)point.x, (float)point.y, (float)point.z, tip);
        return new Vec3d(tip.x, tip.y, tip.z);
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
        boolean ownView = !camera.isThirdPerson() && camera.getFocusedEntity() == player
                && player == MinecraftClient.getInstance().player;
        if (ownView != firstPerson) {
            firstPerson = ownView;
            count = 0;
            endpoint = null;
        }
        if (firstPerson) {
            BoughFirstPersonTail.root(root, player, camera, delta, action, pitch);
            Vec3d offset = player.getLerpedPos(delta).subtract(camera.getPos());
            root.setTranslation((float)(root.m30() + offset.x), (float)(root.m31() + offset.y), (float)(root.m32() + offset.z));
        } else if (rootStamp != now) {
            BoughAnimation.prepareUnrenderedTrail(player, this, delta);
            if (until <= from || finished(now)) return;
            BoughAnimation.modelRoot(root, player, delta);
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
        Edge head = end == until ? endpoint : !firstPerson && headStamp == now ? renderedHead : sample(player, strike, end, delta);
        float tail = Math.max(from, seconds - AFTERIMAGE);
        float fade = MathHelper.clamp(1f - (seconds - end) / AFTERIMAGE, 0f, 1f);
        particle.opacity(fade);
        int first = MathHelper.clamp((int)((tail - from) / STEP), 0, count - 1);
        Edge a = samples[first];
        Vec3d ato = cameraRelative(a.tip, camera.getPos());
        double halfWidth = firstPerson ? .095 * BoughFirstPersonTail.VIEW_SCALE * ScaleUtils.getModelWidthScale(player, delta) : .095;
        Vec3d previousAcross = null;
        float previous = 0;
        for (int i = first + 1; i <= count; i++) {
            Edge b = i == count ? head : samples[i];
            Vec3d bto = cameraRelative(b.tip, camera.getPos());
            float u = i == count ? 1f : MathHelper.clamp((from + i * STEP - tail) / Math.max(STEP, end - tail), 0, 1);
            if (a != b && a.tip.squaredDistanceTo(b.tip) > 1e-10) {
                if (action == BoughAction.THRUST) {
                    Vec3d across = bto.subtract(ato).crossProduct(bto).normalize();
                    if (across.lengthSquared() < .5) across = new Vec3d(new Vector3f(1, 0, 0).rotate(camera.getRotation()));
                    // Consecutive quads share an edge through the tight turn at the thrust's tip.
                    Vec3d startAcross = previousAcross == null ? across : previousAcross;
                    if (firstPerson) {
                        if (startAcross.dotProduct(across) < 0) across = across.negate();
                        previousAcross = across;
                    }
                    Vec3d wa = startAcross.multiply(halfWidth * Math.sin(Math.PI * previous));
                    Vec3d wb = across.multiply(halfWidth * Math.sin(Math.PI * u));
                    particle.quad(out, ato.add(wa), bto.add(wb), bto.subtract(wb), ato.subtract(wa), previous, u);
                } else {
                    // Keep a lit edge on the blade itself. Taper only the trailing end of the ribbon.
                    Vec3d ai = cameraRelative(a.tip.lerp(a.base, .48 * Math.min(1f, previous * 3f)), camera.getPos());
                    Vec3d bi = cameraRelative(b.tip.lerp(b.base, .48 * Math.min(1f, u * 3f)), camera.getPos());
                    particle.quad(out, ato, bto, bi, ai, previous, u);
                }
            }
            a = b;
            ato = bto;
            previous = u;
        }
    }
}
