package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.jackcooper.shapeShifterCurseAddon.entity.TidalOrbEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 荧光幼灵「潮汐束缚（拴人）」双层光束渲染器（纯客户端）。
 *
 * <p>服务端在列表变化、开始追踪和每 40 tick 校准时，通过 {@code PACKET_TIDAL_TETHER} 把「水球 entityId + 被拴目标 entityId 列表」
 * 同步过来，存进 {@link #ACTIVE}；这里在 {@code WorldRenderEvents.AFTER_ENTITIES} 逐帧从水球向每个
 * 被拴目标画一条青紫色光束。条目在超过 expireTime 未刷新（或水球消失）后自动清除。
 */
@Environment(EnvType.CLIENT)
public final class TidalTetherBeamRenderer {

    /** key = 水球 entityId，value = 被拴目标列表 + 过期时刻。 */
    private static final Map<Integer, Entry> ACTIVE = new ConcurrentHashMap<>();
    private static World activeWorld;

    private TidalTetherBeamRenderer() {
    }

    private static final class Entry {
        final int[] targetIds;
        final long expireTime;
        final TidalOrbEntity source;

        Entry(int[] targetIds, long expireTime, TidalOrbEntity source) {
            this.targetIds = targetIds;
            this.expireTime = expireTime;
            this.source = source;
        }
    }

    /** 收到服务端同步：更新某水球的被拴目标列表与过期时刻。 */
    public static void update(int orbId, int[] targetIds, long expireTime) {
        World world = MinecraftClient.getInstance().world;
        if (world != activeWorld) {clear();activeWorld=world;}
        if (world == null) return;
        if (targetIds.length == 0) {ACTIVE.remove(orbId);return;}
        // The server sends this after the spawn bundle. Bind object identity so reused IDs cannot inherit beams.
        Entity source = world.getEntityById(orbId);
        if (!(source instanceof TidalOrbEntity orb)) return;
        ACTIVE.put(orbId, new Entry(targetIds, expireTime, orb));
    }

    /** 断线 / 切世界时清空，避免残留。 */
    public static void clear() {
        ACTIVE.clear();
        activeWorld = null;
    }

    /** {@code WorldRenderEvents.AFTER_ENTITIES} 回调：逐帧画所有活跃的拴人光束。 */
    public static void render(WorldRenderContext ctx) {
        World world = MinecraftClient.getInstance().world;
        if (world != activeWorld) {clear();activeWorld=world;}
        if (ACTIVE.isEmpty()) return;
        VertexConsumerProvider vcp = ctx.consumers();
        if (vcp == null) return;
        if (world == null) return;

        long now = world.getTime();
        float tickDelta = ctx.tickDelta();
        Camera cam = ctx.camera();
        Vec3d camPos = cam.getPos();
        MatrixStack ms = ctx.matrixStack();
        VertexConsumer vc = SpellBeam.vertices(vcp);
        float age = now % 160 + tickDelta;

        Iterator<Map.Entry<Integer, Entry>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Entry> me = it.next();
            Entry en = me.getValue();
            if (now > en.expireTime) {
                it.remove();   // 过期未刷新 → 清除
                continue;
            }
            Entity orb = world.getEntityById(me.getKey());
            if (orb != en.source || orb.isRemoved()) {
                it.remove(); continue;
            }
            // An immediate target change can precede the same tick's tracked ACTIVE flag by one packet.
            if (!en.source.isTetherActive()) continue;
            Vec3d op = orb.getLerpedPos(tickDelta).add(0.0, orb.getHeight() * 0.5, 0.0);
            for (int tid : en.targetIds) {
                Entity tgt = world.getEntityById(tid);
                if (tgt == null || !tgt.isAlive()) continue;
                Vec3d tp = tgt.getLerpedPos(tickDelta).add(0.0, tgt.getHeight() * 0.5, 0.0);
                ms.push();
                ms.translate(op.x - camPos.x, op.y - camPos.y, op.z - camPos.z);
                drawBeam(ms, vc, tp.x - op.x, tp.y - op.y, tp.z - op.z, age);
                ms.pop();
            }
        }
    }

    private static void drawBeam(MatrixStack ms, VertexConsumer vc, double x, double y, double z, float age) {
        double horizontal = Math.hypot(x, z);
        float length = (float)Math.hypot(horizontal, y);
        if (length < .001f) return;
        ms.multiply(RotationAxis.POSITIVE_Y.rotation((float)Math.atan2(x, z)));
        ms.multiply(RotationAxis.POSITIVE_X.rotation((float)Math.atan2(-y, horizontal)));
        int red = (int)(166 + 51 * MathHelper.sin(age * .35f));
        SpellBeam.laser(vc, ms, .14f, length, age, red << 16 | 0xBFFF, false);
    }
}
