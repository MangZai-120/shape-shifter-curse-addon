package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughParryStroke;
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
    final int direction;
    final float start;
    final Vec3d anchor;
    private final double yawSin, yawCos;
    private final Vec3d edge;
    private final double serverStart;
    private final float windup;
    private BoughParryImpact impact;
    final Matrix4f root = new Matrix4f();
    private final Matrix4f inverse = new Matrix4f();
    private float stamp = Float.NaN;
    float sampledPhase = Float.NaN, sampledTime = Float.NaN;

    private BoughParryVisual(int direction, float start, float yaw, Vec3d anchor, double serverStart, double announced) {
        this.direction = direction;
        this.start = start;
        yawSin = Math.sin(Math.toRadians(yaw));
        yawCos = Math.cos(Math.toRadians(yaw));
        this.anchor = anchor;
        this.serverStart = serverStart;
        windup = (float)Math.max(.5, serverStart + 3.5 - announced);
        edge = worldOffset(BoughParryStroke.bladeBaseLocal(direction, anchor, 3.5).subtract(anchor));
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
            client.execute(() -> {
                if (client.world == null || !(client.world.getEntityById(id) instanceof PlayerEntity p)) return;
                BoughAction action = BoughAction.byId(direction);
                if (action == null || !action.isBlock()) return;
                float start = p.age + (float) (serverStart - client.world.getTime());
                var stroke = new BoughParryVisual(direction, start, yaw, anchor, serverStart, announced);
                if (projectileId >= 0) stroke.impact = new BoughParryImpact(client.world, projectileId);
                var previous = ACTIVE.put(p, stroke);
                if (previous != null && previous.impact != null) previous.impact.finish(client.world, p.age);
                BoughAnimation.parry(p, action, stroke);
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
                stroke.impact.confirm(client.world, point, velocity, stroke.keyframe((float)(serverHit - stroke.serverStart)),
                        now, stroke.keyframe(now - stroke.start));
            });
        });
        WorldRenderEvents.AFTER_ENTITIES.register(BoughParryVisual::render);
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
        // Begin on warning-zone entry and reach the cutting keyframe at the agreed tick.
        return elapsed < 3.5f ? 3.5f + (elapsed - 3.5f) * (3.5f / windup) : elapsed;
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
        if (stamp == p.age + dt) return;
        BoughAnimation.modelRoot(root, p, dt);
        root.invertAffine(inverse);
    }

    private Vec3d worldOffset(Vec3d local) {
        return new Vec3d(-yawCos * local.x - yawSin * local.z, local.y, -yawSin * local.x + yawCos * local.z);
    }

    void targets(float ticks, Vector3f tip, Vector3f inner) {
        Vec3d v = worldOffset(BoughParryStroke.tipLocal(direction, anchor, ticks));
        tip.set((float)v.x, (float)v.y, (float)v.z);
        inner.set(tip).add((float)edge.x, (float)edge.y, (float)edge.z);
        inverse.transformPosition(tip);
        inverse.transformPosition(inner);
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
            if (p == client.player && ctx.camera().getFocusedEntity() == p && !ctx.camera().isThirdPerson()
                    && !p.isInvisible())
                BoughAnimation.drawParryTail(ctx, client.player, stroke);
            stroke.draw(ctx, p, ticks);
            if (stroke.impact != null) stroke.impact.render(ctx, now);
        }
    }

    private void draw(WorldRenderContext ctx, PlayerEntity p, float ticks) {
        float end = Math.min(4.45f, ticks), begin = Math.max(2.8f, ticks - 1.75f);
        if (begin >= end) return;
        Vec3d origin = p.getLerpedPos(ctx.tickDelta()).subtract(ctx.camera().getPos());
        var entry = ctx.matrixStack().peek();
        var out = ctx.consumers().getBuffer(RIBBON);
        float alpha = MathHelper.clamp((6.15f - ticks) / 1.55f, 0, 1);
        Vec3d a = null, ai = null;
        for (int i = 0; i <= 10; i++) {
            float f = i / 10f, sample = MathHelper.lerp(f, begin, end);
            Vec3d b = origin.add(worldOffset(BoughParryStroke.tipLocal(direction, anchor, sample)));
            Vec3d bi = b.add(edge.multiply(Math.min(1f, 3 * f)));
            if (i > 0) {
                float u0 = .85f * (f - .10f), u = .85f * f;
                vertex(out, entry, a, u0, .30f, alpha);
                vertex(out, entry, b, u, .30f, alpha);
                vertex(out, entry, bi, u, 1, alpha);
                vertex(out, entry, ai, u0, 1, alpha);
            }
            a = b;
            ai = bi;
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
