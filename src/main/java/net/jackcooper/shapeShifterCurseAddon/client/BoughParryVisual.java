package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughParryStroke;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughParryRibbon;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.WeakHashMap;

final class BoughParryVisual {
    private static final WeakHashMap<PlayerEntity, BoughParryVisual> ACTIVE = new WeakHashMap<>();
    private static final RenderLayer RIBBON =
            RenderLayer.getEntityTranslucentEmissive(new Identifier("ssc_addon", "textures/particle/bough_blade.png"));
    BoughParryStroke path;
    private BoughParryRibbon ribbon;
    float start;
    private Vec3d contactOffset;
    BoughParryRig referenceRig;
    BoughClips.Clip referenceClip;
    final Vector3f referenceTip = new Vector3f();
    private final Vector3f referenceTarget = new Vector3f();
    float referencePhase;
    private Vec3d confirmedPoint;
    private Vec3d worldTarget, previousTarget;
    private Vec3d trailOrigin;
    Vec3d sampledFeet;
    private float blendStart, blendDuration, initialPhase, plannedPhase;
    float[] previousTail;
    private static final int SAMPLES = 32;
    private final float[] phases = new float[SAMPLES];
    private final Vector3f[] tips = new Vector3f[SAMPLES], edges = new Vector3f[SAMPLES];
    private int firstSample, count;
    private double serverStart;
    private float windup;
    private BoughParryImpact impact;
    final Matrix4f root = new Matrix4f();
    private final Matrix4f inverse = new Matrix4f();
    private float stamp = Float.NaN;
    private boolean firstPerson;
    float sampledPhase = Float.NaN, sampledTime = Float.NaN;

    private BoughParryVisual(int direction, float start, float yaw, Vec3d anchor, double serverStart, double announced) {
        path = new BoughParryStroke(anchor, direction);
        plannedPhase = referencePhase = path.contactPhase;
        this.start = start;
        double yawSin = Math.sin(Math.toRadians(yaw)), yawCos = Math.cos(Math.toRadians(yaw));
        contactOffset = new Vec3d(-yawCos * anchor.x - yawSin * anchor.z, anchor.y, -yawSin * anchor.x + yawCos * anchor.z);
        this.serverStart = serverStart;
        windup = (float)MathHelper.clamp(serverStart + BoughParryStroke.PACKET_CONTACT_OFFSET - announced, .01,
                path.contactPhase / BoughParryStroke.PLAYBACK_RATE);
    }

    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            for (var stroke : ACTIVE.values()) if (stroke.impact != null) stroke.impact.finish(null, stroke.start);
            ACTIVE.clear();
        });
        ClientPlayNetworking.registerGlobalReceiver(BoughStance.PARRY, (client, handler, buf, sender) -> {
            int id = buf.readVarInt(), direction = buf.readUnsignedByte();
            double serverStart = buf.readDouble();
            float yaw = buf.readFloat();
            Vec3d anchor = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            int projectileId = buf.isReadable() ? buf.readVarInt() : -1;
            double announced = buf.isReadable() ? buf.readDouble() : serverStart;
            Vec3d target = buf.readableBytes() >= 24 ? new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()) : null;
            boolean sharedRibbon = buf.isReadable();
            boolean redirect = sharedRibbon && buf.readBoolean();
            client.execute(() -> {
                if (client.world == null || !(client.world.getEntityById(id) instanceof PlayerEntity p)) return;
                BoughAction action = BoughAction.byId(direction);
                if (action == null || !action.isBlock()) return;
                float start = p.age + (float) (serverStart - client.world.getTime());
                var active = ACTIVE.get(p);
                if (target != null && (!sharedRibbon || redirect) && active != null && active.impact != null && active.impact.projectileId == projectileId
                        && active.confirmedPoint == null) {
                    float now = p.age + client.getTickDelta();
                    active.retarget(p, now, start, serverStart, new BoughParryStroke(anchor, direction), target);
                    if (sharedRibbon) active.ribbon = new BoughParryRibbon(active.path, anchor, yaw, target,
                            serverStart + BoughParryStroke.PACKET_CONTACT_OFFSET, announced, active.ribbon);
                    return;
                }
                var stroke = new BoughParryVisual(direction, start, yaw, anchor, serverStart, announced);
                stroke.worldTarget = target;
                if (sharedRibbon) stroke.ribbon = new BoughParryRibbon(stroke.path, anchor, yaw, target,
                        serverStart + BoughParryStroke.PACKET_CONTACT_OFFSET, announced, null);
                if (projectileId >= 0) stroke.impact = new BoughParryImpact(client.world, projectileId);
                var previous = ACTIVE.put(p, stroke);
                if (previous != null && previous.impact != null) previous.impact.finish(client.world, p.age);
                BoughAnimation.parry(p, BoughAction.forSector(stroke.path.sector), stroke);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(BoughStance.PARRY_HIT, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            Vec3d point = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            int projectileId = buf.isReadable() ? buf.readVarInt() : -1;
            double serverHit = buf.isReadable() ? buf.readDouble() : 0;
            Vec3d velocity =
                    buf.isReadable() ? new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()) : Vec3d.ZERO;
            client.execute(() -> {
                if (client.world == null) return;
                if (!(client.world.getEntityById(id) instanceof PlayerEntity player)) {
                    BoughParryImpact.feedback(client.world, point);
                    return;
                }
                var stroke = ACTIVE.get(player);
                if (stroke == null || stroke.impact == null || stroke.impact.projectileId != projectileId) {
                    BoughParryImpact.feedback(client.world, point);
                    return;
                }
                float now = player.age + client.getTickDelta();
                stroke.confirmedPoint = point;
                stroke.referencePhase = stroke.keyframe((float)(serverHit - stroke.serverStart));
                stroke.referenceRig = null;
                stroke.impact.confirm(client.world, point, velocity, stroke.referencePhase,
                        now, stroke.keyframe(now - stroke.start), serverHit, stroke.ribbonTime(now));
            });
        });
        WorldRenderEvents.AFTER_ENTITIES.register(BoughParryVisual::render);
    }

    static void end(PlayerEntity player) {
        var stroke = ACTIVE.remove(player);
        if (stroke != null && stroke.impact != null) stroke.impact.finish(MinecraftClient.getInstance().world, player.age);
    }

    static void legacy(PlayerEntity player, int id, BoughAction direction) {
        // The original packet confirms a block and gives only its side.
        Vec3d anchor = switch (direction) {
            case RIGHT -> new Vec3d(1.1, .6, 0);
            case LEFT -> new Vec3d(-1.1, .6, 0);
            case BACK -> new Vec3d(0, .6, -1.1);
            default -> new Vec3d(0, .6, 1.1);
        };
        var client = MinecraftClient.getInstance();
        var stroke = new BoughParryVisual(id, player.age + client.getTickDelta(), player.bodyYaw, anchor, 0, 0);
        ACTIVE.put(player, stroke);
        BoughAnimation.parry(player, direction, stroke);
        if (client.world != null) BoughAction.playBlockSound(client.world, player.getPos());
    }

    float phase(float now) {
        float frame = keyframe(now - start);
        return impact == null ? frame : impact.phase(now, frame);
    }

    private float keyframe(float elapsed) {
        float fromContact = elapsed - BoughParryStroke.PACKET_CONTACT_OFFSET;
        float rate = BoughParryStroke.PLAYBACK_RATE;
        if (fromContact >= 0) return plannedPhase + fromContact * rate;
        float beginCut = Math.max(initialPhase, BoughParryStroke.CUT_START);
        float available = windup - (plannedPhase - beginCut) / rate;
        if (initialPhase < beginCut && available > 0) {
            if (fromContact >= available - windup) return plannedPhase + fromContact * rate;
            return MathHelper.lerp((windup + fromContact) / available, initialPhase, beginCut);
        }
        return MathHelper.lerp((windup + fromContact) / windup, initialPhase, plannedPhase);
    }

    private void retarget(PlayerEntity player, float now, float nextStart, double serverTime, BoughParryStroke next, Vec3d target) {
        float phase = MathHelper.clamp(phase(now), 0, BoughParryStroke.CUT_END);
        previousTarget = targetAt(now);
        worldTarget = target;
        start = nextStart;
        serverStart = serverTime;
        windup = Math.max(.01f, start + BoughParryStroke.PACKET_CONTACT_OFFSET - now);
        initialPhase = phase;
        plannedPhase = referencePhase = Math.min(BoughParryStroke.CUT_END, Math.max(next.contactPhase, phase + .25f));
        blendStart = now;
        blendDuration = Math.min(2f / BoughParryStroke.PLAYBACK_RATE, windup);
        referenceRig = null;
        path = next;
        BoughAnimation.redirectParry(player, this, BoughAction.forSector(next.sector));
    }

    float redirectBlend(float now) {
        if (confirmedPoint != null || blendDuration <= 0) return 1;
        float t = MathHelper.clamp((now - blendStart) / blendDuration, 0f, 1f);
        return Math.max(t * t * (3 - 2 * t), ribbonWeight(ribbonTime(now)));
    }

    void blendFromTail(float[] pose, float now) {
        if (pose == null) return;
        previousTail = pose.clone();
        blendStart = Math.max(now, start + BoughParryStroke.PACKET_CONTACT_OFFSET - windup);
        blendDuration = MathHelper.clamp(start + BoughParryStroke.PACKET_CONTACT_OFFSET - blendStart,
                .01f, 2f / BoughParryStroke.PLAYBACK_RATE);
    }

    private Vec3d targetAt(float now) {
        return previousTarget == null ? worldTarget : previousTarget.lerp(worldTarget, redirectBlend(now));
    }

    void capture(PlayerEntity p, float dt, MatrixStack matrices) {
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        if (camera.getFocusedEntity() == p && !camera.isThirdPerson()) return;
        if (BoughStingerTrail.modelRoot(root, matrices, p, dt)) {
            stamp = p.age + dt;
            root.invertAffine(inverse);
        }
    }

    void prepare(PlayerEntity p, float dt) {
        sampledFeet = p.getLerpedPos(dt);
        Vec3d target = confirmedPoint != null ? confirmedPoint : targetAt(p.age + dt);
        if (target != null) contactOffset = target.subtract(sampledFeet);
        var client = MinecraftClient.getInstance();
        var camera = client.gameRenderer.getCamera();
        boolean ownView = p == client.player && camera.getFocusedEntity() == p && !camera.isThirdPerson();
        if (ownView != firstPerson) {
            count = 0;
            firstPerson = ownView;
        }
        if (ownView) {
            BoughFirstPersonTail.root(root, p, camera, dt, BoughAction.forSector(path.sector), camera.getPitch());
            stamp = Float.NaN;
        } else {
            if (stamp == p.age + dt) return;
            BoughAnimation.modelRoot(root, p, dt);
        }
        root.invertAffine(inverse);
    }

    void modelContact(Vector3f contact) {
        inverse.transformPosition(contact.set((float)contactOffset.x, (float)contactOffset.y, (float)contactOffset.z));
    }

    // The first-person mount and the third-person skeleton aim at the same physical tip during the cut.
    float followRibbon(Vector3f target) {
        double time = ribbonTime(sampledTime);
        float weight = ribbonWeight(time);
        if (weight == 0) return 0;
        Vec3d tip = ribbon.tipAt(time).subtract(sampledFeet);
        Vector3f point = inverse.transformPosition((float)tip.x, (float)tip.y, (float)tip.z, referenceTarget);
        target.lerp(point, weight);
        return weight;
    }

    private float ribbonWeight(double time) {
        if (ribbon == null) return 0;
        return (float)MathHelper.clamp(Math.min(time - ribbon.start(0) + 1,
                ribbon.start(BoughParryRibbon.SEGMENTS) + 1 - time), 0, 1);
    }

    private double ribbonTime(float now) {
        double time = serverStart + (now - start);
        return impact == null ? time : impact.ribbonTime(now, time);
    }

    void recordBlade(BoughTailAim tail, float phase) {
        if (ribbon != null) return;
        if (phase < BoughParryStroke.CUT_START - 1f || phase > BoughParryStroke.CUT_END + 2f) return;
        // Multiple feature passes can render the same frame. A late hit confirmation can also
        // move the visible contact frame back; discard any samples ahead of that frame.
        while (count > 0 && phases[(firstSample + count - 1) % SAMPLES] >= phase) count--;
        if (count > 0 && phase - phases[(firstSample + count - 1) % SAMPLES] < .08f) return;
        if (count == SAMPLES) {
            firstSample = (firstSample + 1) % SAMPLES;
            count--;
        }
        int i = (firstSample + count++) % SAMPLES;
        if (tips[i] == null) {
            tips[i] = new Vector3f();
            edges[i] = new Vector3f();
        }
        phases[i] = phase;
        tail.renderedBlade(root, tips[i], edges[i]);
        edges[i].sub(tips[i]);
        if (trailOrigin == null) trailOrigin = sampledFeet;
        tips[i].add((float)(sampledFeet.x - trailOrigin.x), (float)(sampledFeet.y - trailOrigin.y), (float)(sampledFeet.z - trailOrigin.z));
        if (edges[i].lengthSquared() > 1e-9f) edges[i].normalize((float) BoughParryStroke.EDGE_LENGTH);
    }

    private static void render(WorldRenderContext ctx) {
        if (ACTIVE.isEmpty() || ctx.consumers() == null) return;
        var client = MinecraftClient.getInstance();
        var it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            var row = it.next();
            PlayerEntity p = row.getKey();
            var stroke = row.getValue();
            float dt = ctx.tickDelta(), now = p.age + dt, ticks = stroke.phase(now);
            if (p.getWorld() != ctx.world() || ticks >= BoughParryStroke.END_TICK || !p.isAlive() || p.isSleeping()
                    || !BoughStance.isFeral(p)) {
                if (p.getWorld() == ctx.world() && stroke.impact != null) stroke.impact.finish(ctx.world(), now);
                it.remove();
                continue;
            }
            if (p == client.player && ctx.camera().getFocusedEntity() == p && !ctx.camera().isThirdPerson()) {
                var matrices = ctx.matrixStack();
                matrices.push();
                try {
                    float scale = BoughFirstPersonTail.VIEW_SCALE;
                    BoughFirstPersonTail.translateToViewCenter(matrices, 1f - scale);
                    matrices.scale(scale, scale, scale);
                    if (!p.isInvisible()) BoughAnimation.drawParryTail(ctx, client.player, stroke);
                    stroke.draw(ctx, ticks, now);
                } finally {
                    matrices.pop();
                }
            } else {
                stroke.draw(ctx, ticks, now);
            }
            if (stroke.impact != null) stroke.impact.render(ctx, now);
        }
    }

    private void draw(WorldRenderContext ctx, float ticks, float now) {
        if (ribbon != null) {
            drawRibbon(ctx, ribbonTime(now));
            return;
        }
        float end = Math.min(BoughParryStroke.CUT_END, ticks), begin = Math.max(BoughParryStroke.CUT_START, ticks - 1.75f);
        if (begin >= end || count < 2) return;
        Vec3d origin = trailOrigin.subtract(ctx.camera().getPos());
        var entry = ctx.matrixStack().peek();
        var out = ctx.consumers().getBuffer(RIBBON);
        float alpha = MathHelper.clamp((BoughParryStroke.CUT_END + 1.7f - ticks) / 1.55f, 0, 1);
        for (int i = 1; i < count; i++) {
            int a = (firstSample + i - 1) % SAMPLES, b = (a + 1) % SAMPLES;
            float lo = Math.max(begin, phases[a]), hi = Math.min(end, phases[b]);
            if (hi <= lo) continue;
            float f0 = (lo - phases[a]) / (phases[b] - phases[a]), f1 = (hi - phases[a]) / (phases[b] - phases[a]);
            float u0 = (lo - begin) / (end - begin), u1 = (hi - begin) / (end - begin);
            Vec3d t0 = new Vec3d(tips[a]).lerp(new Vec3d(tips[b]), f0).add(origin);
            Vec3d t1 = new Vec3d(tips[a]).lerp(new Vec3d(tips[b]), f1).add(origin);
            Vec3d e0 = new Vec3d(edges[a]), e1 = new Vec3d(edges[b]);
            vertex(out, entry, t0, .85f * u0, .30f, alpha);
            vertex(out, entry, t1, .85f * u1, .30f, alpha);
            vertex(out, entry, t1.add(e0.lerp(e1, f1).multiply(Math.min(1, 3 * u1))), .85f * u1, 1, alpha);
            vertex(out, entry, t0.add(e0.lerp(e1, f0).multiply(Math.min(1, 3 * u0))), .85f * u0, 1, alpha);
        }
    }

    private void drawRibbon(WorldRenderContext ctx, double time) {
        if (time <= ribbon.start(0) || time >= ribbon.end(BoughParryRibbon.SEGMENTS)) return;
        var entry = ctx.matrixStack().peek();
        var out = ctx.consumers().getBuffer(RIBBON);
        Vec3d camera = ctx.camera().getPos();
        for (int i = 0; i < BoughParryRibbon.SEGMENTS; i++) {
            double lo = BoughParryRibbon.fraction(time, ribbon.end(i), ribbon.end(i + 1));
            double hi = BoughParryRibbon.fraction(time, ribbon.start(i), ribbon.start(i + 1));
            if (lo >= hi) continue;
            Vec3d tip = ribbon.tip(i), nextTip = ribbon.tip(i + 1);
            Vec3d edge = ribbon.edge(i), nextEdge = ribbon.edge(i + 1);
            Vec3d t0 = tip.lerp(nextTip, lo).subtract(camera), t1 = tip.lerp(nextTip, hi).subtract(camera);
            Vec3d d0 = tip.lerp(nextEdge, lo).subtract(camera), d1 = tip.lerp(nextEdge, hi).subtract(camera);
            Vec3d e0 = edge.lerp(nextEdge, lo).subtract(camera), e1 = edge.lerp(nextEdge, hi).subtract(camera);
            double life = ribbon.end(i) - ribbon.start(i);
            float u0 = (float)MathHelper.clamp((MathHelper.lerp(lo, ribbon.end(i), ribbon.end(i + 1)) - time) / life, 0, 1);
            float u1 = (float)MathHelper.clamp((MathHelper.lerp(hi, ribbon.end(i), ribbon.end(i + 1)) - time) / life, 0, 1);
            float v0 = (float)MathHelper.lerp(lo, .30, 1), v1 = (float)MathHelper.lerp(hi, .30, 1);
            vertex(out, entry, t0, .85f * u0, .30f, u0);
            vertex(out, entry, t1, .85f * u1, .30f, u1);
            vertex(out, entry, d1, .85f * u1, v1, u1);
            vertex(out, entry, d0, .85f * u0, v0, u0);
            vertex(out, entry, d0, .85f * u0, v0, u0);
            vertex(out, entry, d1, .85f * u1, v1, u1);
            vertex(out, entry, e1, .85f * u1, 1, u1);
            vertex(out, entry, e0, .85f * u0, 1, u0);
        }
    }

    private static void vertex(VertexConsumer out, MatrixStack.Entry view, Vec3d point, float u, float v, float alpha) {
        out.vertex(view.getPositionMatrix(), (float) point.x, (float) point.y, (float) point.z)
                .color(.22f, .53f, 1f, alpha)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(0xF000F0)
                .normal(view.getNormalMatrix(), 0, 1, 0)
                .next();
    }
}
