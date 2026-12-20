package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.OcelotTrailPower;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** 归林印锚在落脚点，挥爪使用原版横扫粒子的动画和资源包贴图。 */
public final class OcelotTrailRenderer {
    private static final Identifier SIGIL = new Identifier("ssc_addon", "textures/effect/ocelot_return.png");
    private static final Map<UUID, Mark> MARKS = new HashMap<>();
    private static ClientWorld current;

    private OcelotTrailRenderer() {}

    private record Mark(int id, Vec3d pos, float yaw, long received, long expires) {
        boolean expired(UUID owner, long now) {
            if (now >= expires) return true;
            var entity = current.getEntityById(id);
            // 旁观者开始追踪时，落印包可能先于实体生成包到达。
            if (entity == null) return now - received > 5;
            return !owner.equals(entity.getUuid()) || !entity.isAlive() || entity.isSpectator();
        }
    }

    private static void switchWorld(ClientWorld next) {
        if (next == current) return;
        current = next;
        MARKS.clear();
    }

    private static Vec3d point(PacketByteBuf buf) {
        return new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(OcelotTrailPower.VISUAL, (client, handler, buf, sender) -> {
            var dimension = buf.readIdentifier();
            UUID owner = buf.readUuid();
            int id = buf.readVarInt();
            int kind = buf.readByte();
            if (kind != OcelotTrailPower.CLEAR && kind != OcelotTrailPower.PLACE && kind != OcelotTrailPower.SLASH) return;
            Vec3d pos = kind == OcelotTrailPower.CLEAR ? null : point(buf);
            int ticks = kind == OcelotTrailPower.PLACE ? buf.readVarInt() : 0;
            float yaw = kind == OcelotTrailPower.CLEAR ? 0 : buf.readFloat();
            float pitch = kind == OcelotTrailPower.SLASH ? buf.readFloat() : 0;
            Vec3d from = kind == OcelotTrailPower.SLASH && buf.readBoolean() ? point(buf) : null;
            if (buf.isReadable() || !Float.isFinite(yaw) || !Float.isFinite(pitch)
                    || pos != null && !Double.isFinite(pos.lengthSquared())
                    || from != null && !Double.isFinite(from.lengthSquared())
                    || kind == OcelotTrailPower.PLACE && (ticks <= 0 || ticks > OcelotTrailPower.DURATION)) return;
            AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
                switchWorld(client.world);
                if (kind == OcelotTrailPower.CLEAR) {
                    Mark mark = MARKS.get(owner);
                    if (mark != null && mark.id == id) MARKS.remove(owner);
                    return;
                }
                var actor = current.getEntityById(id);
                if (actor != null && !owner.equals(actor.getUuid())) return;
                if (kind == OcelotTrailPower.PLACE) {
                    long now = current.getTime();
                    MARKS.put(owner, new Mark(id, pos, yaw, now, now + ticks));
                } else {
                    sweep(client, pos, yaw, pitch, from);
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> switchWorld(null));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (world != current || !(entity instanceof PlayerEntity)) return;
            Mark mark = MARKS.get(entity.getUuid());
            if (mark != null && mark.id == entity.getId()) MARKS.remove(entity.getUuid());
        });
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            switchWorld(world);
            if (!MARKS.isEmpty()) MARKS.entrySet().removeIf(e -> e.getValue().expired(e.getKey(), world.getTime()));
        });
        WorldRenderEvents.AFTER_ENTITIES.register(OcelotTrailRenderer::render);
    }

    private static void sweep(MinecraftClient client, Vec3d origin, float yaw, float pitch, Vec3d from) {
        Vec3d ahead = origin.add(Vec3d.fromPolar(pitch, yaw).multiply(1.35));
        var arc = client.particleManager.addParticle(ParticleTypes.SWEEP_ATTACK, ahead.x, ahead.y, ahead.z, 0, 0, 0);
        if (arc != null) {
            arc.scale(1.12f);
            arc.setColor(1f, .95f, .79f);
        }
        if (from == null) return;
        // 只在印记联动时用稀疏的原版暴击粒子标出命中路径。
        int steps = MathHelper.clamp(MathHelper.ceil(from.distanceTo(origin)), 2, 32);
        for (int i = 1; i < steps; i++) {
            Vec3d at = origin.lerp(from, (double) i / steps);
            current.addParticle(ParticleTypes.CRIT, at.x, at.y, at.z, 0, .045, 0);
        }
    }

    private static void render(WorldRenderContext context) {
        if (current != context.world() || MARKS.isEmpty() || context.consumers() == null) return;
        MatrixStack matrices = context.matrixStack();
        if (matrices == null) return;
        Vec3d eye = context.camera().getPos();
        for (var entry : MARKS.entrySet()) {
            Mark mark = entry.getValue();
            if (eye.y <= mark.pos.y + .03 || eye.squaredDistanceTo(mark.pos) > 64 * 64) continue;
            var actor = current.getEntityById(mark.id);
            if (!(actor instanceof PlayerEntity) || !entry.getKey().equals(actor.getUuid()) || !actor.isAlive()) continue;
            if (context.frustum() != null && !context.frustum().isVisible(Box.of(mark.pos, 2.4, .2, 2.4))) continue;
            float left = mark.expires - current.getTime() - context.tickDelta();
            if (left <= 0) continue;
            float age = OcelotTrailPower.DURATION - left;
            float fade = Math.min(1, Math.min((age + 1) / 4, left / 8));
            int alpha = (int) ((213 + 25 * MathHelper.sin(age * .15f)) * fade);
            VertexConsumer out = context.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissive(SIGIL));
            matrices.push();
            matrices.translate(mark.pos.x - eye.x, mark.pos.y + .018 - eye.y, mark.pos.z - eye.z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-mark.yaw));
            // 32 个像素正好覆盖两格，朝向由留印时的脚步决定。
            var pose = matrices.peek();
            corner(pose, out, -1, 1, alpha);
            corner(pose, out, 1, 1, alpha);
            corner(pose, out, 1, -1, alpha);
            corner(pose, out, -1, -1, alpha);
            matrices.pop();
        }
    }

    private static void corner(MatrixStack.Entry pose, VertexConsumer out, int x, int z, int alpha) {
        out.vertex(pose.getPositionMatrix(), x, 0, z).color(255, 255, 255, alpha)
                .texture((x + 1) * .5f, (1 - z) * .5f).overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(pose.getNormalMatrix(), 0, 1, 0).next();
    }
}
