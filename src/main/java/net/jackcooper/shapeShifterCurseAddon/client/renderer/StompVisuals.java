package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.StompLeap;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.jackcooper.shapeShifterCurseAddon.compat.SpiderJumpAnimController;
import net.jackcooper.shapeShifterCurseAddon.network.StompSync;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.network.StompSync.Phase;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.IrisShadowPassDetector;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import org.jetbrains.annotations.Nullable;

/** 动作按实体播放。落点只由本机施法者绘制，不向旁观者广播脚下的敌人。 */
public final class StompVisuals {
    private static final Map<PlayerEntity, Motion> MOTIONS = new IdentityHashMap<>();
    private static final Phase[] PHASES = Phase.values();
    private static final int RISE_TICKS = 12;
    private static final Identifier MARKER = new Identifier("ssc_addon", "textures/particle/stomp_marker.png");
    private static final Identifier WAVE = new Identifier("ssc_addon", "textures/particle/stomp_wave.png");

    static final class Motion {
        Phase phase = Phase.END;
        int started;
        int fangTick = -10;
        int fangIndex;
        float initialTuck;
        int target = -1;
        int side, forward;
        int groundTick = -1;
        @Nullable Vec3d ground;

        float tuck(float elapsed) {
            return switch (phase) {
                case BRAKE -> MathHelper.lerp(SalticidaeAnimation.ease(elapsed / StompLeap.BRAKE_TICKS), initialTuck, 1);
                case DROP -> 1;
                case END -> initialTuck * (1 - SalticidaeAnimation.ease(elapsed / 3));
                case LEAP -> initialTuck * (1 - SalticidaeAnimation.ease(elapsed / SalticidaeAnimation.EXTEND_TICKS));
            };
        }
    }

    private StompVisuals() {}

    public static void register() {
        FormRenderUtils.register_MAS(FormIdentifiers.SPIDER_SALTICIDAE, SalticidaeAnimation::new);
        ClientPlayNetworking.registerGlobalReceiver(StompSync.ID, (client, handler, buf, response) -> {
            var dimension = buf.readIdentifier();
            int id = buf.readVarInt();
            var uuid = buf.readUuid();
            int action = buf.readByte();
            int value = buf.readVarInt();
            boolean valid = switch (action) {
                case StompSync.FANG -> value >= 0 && value <= 4;
                case StompSync.TARGET -> value >= -1;
                default -> action >= 0 && action < PHASES.length && (value == 0 || value == 1);
            };
            if (!valid || buf.isReadable()) return;
            AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
                if (!(client.world.getEntityById(id) instanceof PlayerEntity player)
                        || !uuid.equals(player.getUuid()) || !player.isAlive()) return;
                if (action == StompSync.TARGET) {
                    var motion = motion(player);
                    if (player == client.player && motion != null && motion.phase == Phase.LEAP) motion.target = value;
                    return;
                }
                update(player, action, value);
            });
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> MOTIONS.remove(entity));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MOTIONS.clear());
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            if (MOTIONS.isEmpty()) return;
            MOTIONS.entrySet().removeIf(entry -> {
                var player = entry.getKey();
                var motion = entry.getValue();
                if (player.getWorld() != world || !player.isAlive() || player.isRemoved()) return true;
                int elapsed = player.age - motion.started;
                return switch (motion.phase) {
                    case END -> elapsed > 3 && player.age - motion.fangTick > 5;
                    case BRAKE -> elapsed > StompLeap.BRAKE_TICKS + 5;
                    case DROP -> elapsed > StompLeap.DROP_TICKS + 5;
                    case LEAP -> false;
                };
            });
        });
        WorldRenderEvents.AFTER_ENTITIES.register(StompVisuals::render);
    }

    private static void update(PlayerEntity player, int action, int value) {
        Motion motion = MOTIONS.computeIfAbsent(player, ignored -> new Motion());
        if (action == StompSync.FANG) {
            motion.fangIndex = value;
            motion.fangTick = player.age;
            return;
        }
        motion.initialTuck = motion.tuck(player.age - motion.started);
        motion.phase = PHASES[action];
        motion.started = player.age;
        motion.target = -1;
        motion.groundTick = -1;
        motion.side = motion.forward = 0;
        if (value == 1) {
            if (motion.phase == Phase.LEAP) motion.started -= RISE_TICKS;
            if (motion.phase == Phase.BRAKE) motion.initialTuck = 1;
        } else if (motion.phase == Phase.LEAP) {
            SpiderJumpAnimController.restartJump(player);
        }
    }

    static @Nullable Motion motion(PlayerEntity player) {
        return MOTIONS.get(player);
    }

    public static boolean locked(PlayerEntity player) {
        var motion = motion(player);
        return motion != null && (motion.phase == Phase.BRAKE || motion.phase == Phase.DROP);
    }

    /** 减速期间由服务端把微调叠加到惯性，直砸时停止横移。 */
    public static boolean movement(Input input) {
        var mc = MinecraftClient.getInstance();
        var motion = motion(mc.player);
        if (motion == null || motion.phase != Phase.BRAKE && motion.phase != Phase.DROP) return false;
        if (motion.phase == Phase.BRAKE) {
            boolean steer = mc.currentScreen == null && mc.isWindowFocused();
            int side = steer ? (int) Math.signum(input.movementSideways) : 0;
            int forward = steer ? (int) Math.signum(input.movementForward) : 0;
            if ((side != motion.side || forward != motion.forward)
                    && ClientPlayNetworking.canSend(SscAddonNetworking.SALTICIDAE_INPUT)) {
                var buf = PacketByteBufs.create();
                buf.writeByte(side);
                buf.writeByte(forward);
                ClientPlayNetworking.send(SscAddonNetworking.SALTICIDAE_INPUT, buf);
                motion.side = side;
                motion.forward = forward;
            }
        }
        input.jumping = input.sneaking = false;
        input.movementForward = input.movementSideways = 0;
        mc.player.setVelocity(Vec3d.ZERO);
        return true;
    }

    public static boolean rising(PlayerEntity player) {
        var motion = motion(player);
        return motion != null && motion.phase == Phase.LEAP && player.age - motion.started < RISE_TICKS
                && player.getVelocity().y > 0;
    }

    private static void render(WorldRenderContext context) {
        if (MOTIONS.isEmpty()) return;
        var player = MinecraftClient.getInstance().player;
        var motion = motion(player);
        if (motion == null || motion.phase == Phase.END || player.getWorld() != context.world()
                || context.consumers() == null || IrisShadowPassDetector.isRenderingShadowPass()) return;
        float delta = context.tickDelta();
        float elapsed = player.age - motion.started + delta;
        boolean leap = motion.phase == Phase.LEAP;
        if (motion.groundTick != player.age) {
            motion.groundTick = player.age;
            int remaining = StompLeap.DROP_TICKS - (motion.phase == Phase.DROP ? player.age - motion.started : 0);
            motion.ground = leap ? StompSync.ground(player) : StompSync.ground(player, remaining * StompLeap.DROP_SPEED);
        }
        Vec3d point = motion.ground;
        boolean lit = false;
        if (leap && motion.target >= 0 && context.world().getEntityById(motion.target) instanceof LivingEntity target
                && target.isAlive() && !target.isInvisibleTo(player)
                && (point == null || target.getBoundingBox().maxY >= point.y)) {
            point = target.getLerpedPos(delta).add(0, target.getHeight(), 0);
            lit = true;
        }
        if (point == null) return;
        if (!lit) point = player.getLerpedPos(delta).withAxis(Direction.Axis.Y, point.y);
        var camera = context.camera().getPos();
        var matrices = context.matrixStack();
        matrices.push();
        matrices.translate(point.x - camera.x, point.y + .028 - camera.y, point.z - camera.z);
        // 预览按实际判定半径铺满地面。只改变亮度，避免呼吸效果使边界偏移。
        var pose = matrices.peek();
        if (leap) {
            var vertices = context.consumers().getBuffer(RenderLayer.getEntityTranslucent(MARKER));
            float pulse = MathHelper.sin(elapsed * .48f);
            stamp(pose, vertices, lit ? .62f : .46f, lit ? 0xb9ff4a : 0x88f8de, lit ? .96f : .8f + .08f * pulse);
            if (lit) {
                stamp(pose, context.consumers().getBuffer(RenderLayer.getEntityTranslucent(WAVE)),
                        .82f, 0xdcff95, .48f + .19f * pulse);
            }
        } else {
            var vertices = context.consumers().getBuffer(RenderLayer.getEntityTranslucent(WAVE));
            float alpha = motion.phase == Phase.BRAKE ? .72f + .23f * Math.min(1, elapsed / StompLeap.BRAKE_TICKS) : .88f;
            stamp(pose, vertices, 4, 0x62f2cf, alpha);
            stamp(pose, vertices, 2, 0xffb23e, alpha);
        }
        matrices.pop();
    }

    private static void stamp(MatrixStack.Entry pose, VertexConsumer vertices, float radius, int tint, float alpha) {
        corner(pose, vertices, -radius, -radius, 0, 0, tint, alpha);
        corner(pose, vertices, -radius,  radius, 0, 1, tint, alpha);
        corner(pose, vertices,  radius,  radius, 1, 1, tint, alpha);
        corner(pose, vertices,  radius, -radius, 1, 0, tint, alpha);
    }

    private static void corner(MatrixStack.Entry pose, VertexConsumer vertices, float x, float z, float u, float v,
                               int tint, float alpha) {
        vertices.vertex(pose.getPositionMatrix(), x, 0, z)
                .color(tint >> 16, (tint >> 8) & 255, tint & 255, (int) (alpha * 255))
                .texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(pose.getNormalMatrix(), 0, 1, 0).next();
    }
}
